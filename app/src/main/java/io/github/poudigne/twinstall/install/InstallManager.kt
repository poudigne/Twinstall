package io.github.poudigne.twinstall.install

import android.content.Intent
import io.github.poudigne.twinstall.catalog.CatalogApp
import io.github.poudigne.twinstall.release.Resolution
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Hands a verified APK to Android's installer; the result comes back through [InstallManager.onInstallResult]. */
fun interface ApkInstaller {
    /** Starts installing [file] for [item]. Returns a failure when it couldn't even start. */
    suspend fun install(file: File, item: QueueItem): InstallFailure?
}

/** Shows (or updates) the foreground progress notification of the download worker. */
fun interface ForegroundProgress {
    suspend fun show(item: QueueItem, percent: Int?)
}

/** An install that waits for the user to confirm Android's prompt. */
data class PendingConfirmation(val appId: String, val appName: String, val intent: Intent)

/**
 * Downloads and installs catalog apps (app-install spec): the [queue] of requests, the per-app
 * [states] shown on cards and in the details, the download loop the worker runs, and the install
 * results from Android. [scheduleWorker] makes sure a download worker runs; [onInstalled] gets the
 * queue item of each successful install (to record it, and refresh the installed state); the
 * installed state refresh; [notifyConfirmation] tells the user about a confirmation while
 * Twinstall's UI isn't showing.
 */
class InstallManager(
    private val queue: InstallQueue,
    private val downloader: ApkDownloader,
    private val installer: ApkInstaller,
    private val scheduleWorker: () -> Unit,
    private val onInstalled: (QueueItem?) -> Unit = {},
    private val notifyConfirmation: (PendingConfirmation) -> Unit = {},
    private val uiStarted: () -> Boolean = { true },
    private val nowMs: () -> Long = { System.nanoTime() / 1_000_000 },
) {
    private val progress = MutableStateFlow<Map<String, Int?>>(emptyMap())

    /** Installs handed to Android and waiting for their result, by app id: what to record on success. */
    private val committed = java.util.concurrent.ConcurrentHashMap<String, QueueItem>()
    private val installing = MutableStateFlow<Set<String>>(emptySet())
    private val failures = MutableStateFlow<Map<String, InstallFailure>>(emptyMap())
    private val _confirmations = MutableStateFlow<List<PendingConfirmation>>(emptyList())
    private val _states = MutableStateFlow<Map<String, DownloadState>>(emptyMap())

    /** Per app id: queued, downloading, installing, or the last failure. */
    val states: StateFlow<Map<String, DownloadState>> = _states.asStateFlow()

    /** Install prompts waiting for Twinstall's UI to show them, oldest first. */
    val confirmations: StateFlow<List<PendingConfirmation>> = _confirmations.asStateFlow()

    /** Queues [app]'s [resolution] for download and install. */
    fun request(app: CatalogApp, resolution: Resolution) {
        failures.update { it - app.id }
        queue.add(
            QueueItem(
                appId = app.id,
                appName = app.name,
                packageName = app.packageName,
                version = resolution.version,
                apkUrl = resolution.apkUrl,
                sizeBytes = resolution.sizeBytes,
                sha256 = resolution.sha256,
                publishedAt = resolution.publishedAt?.toEpochMilli(),
            ),
        )
        publish()
        scheduleWorker()
    }

    /** Cancels a queued or running download (the worker notices between chunks). */
    fun cancel(appId: String) {
        queue.remove(appId)
        progress.update { it - appId }
        publish()
    }

    /** The app downloading now (the queue's head), for the worker's notification. */
    fun currentItem(): QueueItem? = queue.head

    /** After a restart: the queue survived, so a worker must run again. */
    fun resume() {
        publish()
        if (queue.head != null) scheduleWorker()
    }

    /**
     * The worker's loop: download, verify and start installing each queued app in order, until the
     * queue is empty. An app leaves the queue once its install step has started, or on failure.
     */
    suspend fun processQueue(foreground: ForegroundProgress) {
        while (true) {
            val item = queue.head ?: return
            setProgress(item.appId, null)
            foreground.show(item, null)
            var lastPercent: Int? = -1
            var lastNotified = nowMs()
            val result = downloader.download(
                item,
                onProgress = { done, total ->
                    val percent = total?.let { (done * 100 / it).toInt().coerceIn(0, 100) }
                    if (percent != lastPercent) {
                        lastPercent = percent
                        setProgress(item.appId, percent)
                        // Android drops notification updates beyond ~10 per second: keep well under.
                        if (nowMs() - lastNotified >= NOTIFICATION_INTERVAL_MS) {
                            lastNotified = nowMs()
                            foreground.show(item, percent)
                        }
                    }
                },
                isCancelled = { queue.head?.appId != item.appId },
            )
            progress.update { it - item.appId }
            when (result) {
                DownloadResult.Cancelled -> Unit // already removed from the queue
                is DownloadResult.Failed -> fail(item, result.reason)
                is DownloadResult.Done -> {
                    installing.update { it + item.appId }
                    committed[item.appId] = item
                    val failure = installer.install(result.file, item)
                    if (failure != null) {
                        installing.update { it - item.appId }
                        committed.remove(item.appId)
                        result.file.delete()
                        fail(item, failure)
                    } else {
                        queue.remove(item.appId)
                    }
                }
            }
            publish()
        }
    }

    /** A result from Android's installer (PackageInstaller status) for [appId]. */
    fun onInstallResult(appId: String, appName: String, status: InstallStatus, confirmation: Intent? = null) {
        when (status) {
            InstallStatus.PendingUserAction -> {
                if (confirmation == null) return
                val pending = PendingConfirmation(appId, appName, confirmation)
                _confirmations.update { list -> list.filterNot { it.appId == appId } + pending }
                if (!uiStarted()) notifyConfirmation(pending)
                return
            }
            InstallStatus.Success -> {
                failures.update { it - appId }
                onInstalled(committed[appId])
            }
            is InstallStatus.Failure -> failures.update { it + (appId to status.reason) }
        }
        installing.update { it - appId }
        committed.remove(appId)
        _confirmations.update { list -> list.filterNot { it.appId == appId } }
        downloader.fileFor(appId).delete()
        publish()
    }

    /** Twinstall's UI showed [confirmation]: don't show it again. */
    fun confirmationShown(confirmation: PendingConfirmation) {
        _confirmations.update { list -> list.filterNot { it === confirmation } }
    }

    private fun fail(item: QueueItem, reason: InstallFailure) {
        failures.update { it + (item.appId to reason) }
        queue.remove(item.appId)
    }

    private fun setProgress(appId: String, percent: Int?) {
        progress.update { it + (appId to percent) }
        publish()
    }

    @Synchronized
    private fun publish() {
        val items = queue.items.value
        val running = progress.value
        val states = mutableMapOf<String, DownloadState>()
        failures.value.forEach { (id, reason) -> states[id] = DownloadState.Failed(reason) }
        installing.value.forEach { states[it] = DownloadState.Installing }
        items.forEach { item ->
            states[item.appId] = if (item.appId in running) DownloadState.Downloading(running[item.appId]) else DownloadState.Queued
        }
        _states.value = states
    }
}

private const val NOTIFICATION_INTERVAL_MS = 500L

/** PackageInstaller's status, reduced to what Twinstall acts on. */
sealed interface InstallStatus {
    data object PendingUserAction : InstallStatus
    data object Success : InstallStatus
    data class Failure(val reason: InstallFailure) : InstallStatus
}
