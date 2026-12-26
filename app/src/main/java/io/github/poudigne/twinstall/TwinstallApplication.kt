package io.github.poudigne.twinstall

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import coil3.svg.SvgDecoder
import io.github.poudigne.twinstall.apps.InstalledApps
import io.github.poudigne.twinstall.catalog.CatalogRepository
import io.github.poudigne.twinstall.install.ApkDownloader
import io.github.poudigne.twinstall.install.DownloadWorker
import io.github.poudigne.twinstall.install.InstallManager
import io.github.poudigne.twinstall.install.InstallNotifications
import io.github.poudigne.twinstall.install.InstallQueue
import io.github.poudigne.twinstall.install.PackageInstallerApkInstaller
import io.github.poudigne.twinstall.install.QueueItem
import io.github.poudigne.twinstall.selfupdate.withSelf
import io.github.poudigne.twinstall.tracking.ApkHashes
import io.github.poudigne.twinstall.tracking.InstallRecognizer
import io.github.poudigne.twinstall.tracking.SkippedUpdates
import io.github.poudigne.twinstall.tracking.TrackedInstall
import io.github.poudigne.twinstall.tracking.TrackedInstalls
import io.github.poudigne.twinstall.tracking.TwinstallDatabase
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import io.github.poudigne.twinstall.release.GitHubResolver
import io.github.poudigne.twinstall.release.HtmlResolver
import io.github.poudigne.twinstall.release.ReleaseRepository
import io.github.poudigne.twinstall.settings.Settings
import io.github.poudigne.twinstall.updates.UpdateChecker
import io.github.poudigne.twinstall.updates.UpdateSchedule
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient

/** Holds the app-wide singletons. Plain construction: no DI framework yet. */
class TwinstallApplication : Application(), SingletonImageLoader.Factory {
    override fun onCreate() {
        super.onCreate()
        // Keep the periodic update check in line with Settings (update-checks spec). WorkManager is
        // set up by its startup provider before this runs; without it (unit tests), skip.
        try {
            UpdateSchedule.apply(this, settings.updateInterval.value)
        } catch (e: IllegalStateException) {
            android.util.Log.w("Twinstall", "WorkManager unavailable, update checks not scheduled", e)
        }
    }

    /** One background update check over the installed catalog apps (update-checks spec). */
    val updateChecker: UpdateChecker by lazy {
        UpdateChecker(
            loadCatalog = {
                catalogRepository.refresh()
                // Twinstall's own source is checked too, from its hard-coded source (self-update spec).
                catalogRepository.state.value.catalog?.withSelf(settings.updateChannel.value)
            },
            // The refresh's own result, not the shared map another refresh may have replaced.
            readInstalled = { packages -> installedApps.refresh(packages).installed },
            readTracked = { checked, installed ->
                trackedInstalls.prune(checked, installed)
                trackedInstalls.current()
            },
            resolve = { app -> releaseRepository.resolve(app) },
            readSkipped = { skippedUpdates.skipped.value },
            recognize = installRecognizer::recognize,
        )
    }

    /** Recognizes releases installed outside Twinstall by their APK's SHA-256 (app-tracking spec). */
    val installRecognizer: InstallRecognizer by lazy {
        InstallRecognizer(ApkHashes(File(filesDir, "apk-hashes.json")), trackedInstalls::record)
    }
    val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    val catalogRepository: CatalogRepository by lazy {
        CatalogRepository(
            url = BuildConfig.CATALOG_URL,
            client = httpClient,
            storeDir = File(filesDir, "catalog"),
            readBundled = {
                try {
                    assets.open(CatalogRepository.BUNDLED_ASSET).bufferedReader().use { it.readText() }
                } catch (e: IOException) {
                    null
                }
            },
        )
    }

    /** Latest releases of catalog apps; GitHub ETags and bodies are kept in filesDir/releases. */
    val releaseRepository: ReleaseRepository by lazy {
        ReleaseRepository(
            ReleaseRepository.router(
                GitHubResolver(
                    httpClient,
                    File(filesDir, "releases"),
                    token = { settings.githubToken.value },
                    onTokenRejected = settings::markTokenRejected,
                ),
                HtmlResolver(httpClient),
            ),
        )
    }

    val installedApps: InstalledApps by lazy { InstalledApps(packageManager) }

    /** Update interval and GitHub token (app-settings spec). */
    val settings: Settings by lazy { Settings(this) }

    private val database: TwinstallDatabase by lazy { TwinstallDatabase.create(this) }

    /** What Twinstall installed, per package (app-tracking spec). */
    val trackedInstalls: TrackedInstalls by lazy { TrackedInstalls(database.trackedInstalls(), appScope) }

    /** Releases the user chose to skip (app-tracking spec). */
    val skippedUpdates: SkippedUpdates by lazy { SkippedUpdates.create(this) }

    /** After a successful install: refresh the installed state and record what was installed. */
    private suspend fun recordInstall(item: QueueItem?) {
        installedApps.refresh()
        if (item == null) return
        // Looked up directly: in a fresh process the last refreshed list may not include it.
        val installed = installedApps.lookupNow(item.packageName) ?: return
        trackedInstalls.record(
            TrackedInstall(
                packageName = item.packageName,
                appId = item.appId,
                channel = item.channel,
                tag = item.version,
                assetUrl = item.apkUrl,
                sha256 = item.sha256,
                publishedAt = item.publishedAt,
                versionCode = installed.versionCode,
                installedAt = System.currentTimeMillis(),
            ),
        )
    }

    private val appScope = MainScope()

    /** Downloads and installs (app-install spec): queue in filesDir, APKs in cacheDir/downloads. */
    val installManager: InstallManager by lazy {
        val notifications = InstallNotifications(this).also { it.createChannels() }
        InstallManager(
            queue = InstallQueue(File(filesDir, "install-queue.json")),
            committedStore = InstallQueue(File(filesDir, "install-committed.json")),
            downloader = ApkDownloader(httpClient, File(cacheDir, "downloads")),
            installer = PackageInstallerApkInstaller(this),
            scheduleWorker = { DownloadWorker.schedule(this) },
            onInstalled = { item -> appScope.launch { recordInstall(item) } },
            notifyConfirmation = notifications::confirmation,
            uiStarted = { ProcessLifecycleOwner.get().lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED) },
        )
    }

    /** Icons: Coil shares our OkHttp client, decodes SVG icons, and caches on disk (works offline once loaded). */
    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components {
                add(OkHttpNetworkFetcherFactory(callFactory = { httpClient }))
                add(SvgDecoder.Factory())
            }
            .crossfade(true)
            .build()
}
