package io.github.poudigne.twinstall.install

import java.io.File
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** One requested download: everything the worker needs, so it never looks at the catalog. */
@Serializable
data class QueueItem(
    val appId: String,
    val appName: String,
    val packageName: String,
    val version: String,
    val apkUrl: String,
    val sizeBytes: Long? = null,
    val sha256: String? = null,
    /** Epoch milliseconds, when the source published the release. */
    val publishedAt: Long? = null,
    val channel: String = "stable",
    /** Wall-clock epoch milliseconds when it was handed to Android's installer (committed installs only). */
    val committedAt: Long? = null,
)

/**
 * The downloads waiting to run, in the order requested (app-install spec, "Queued background
 * downloads"). The head is the one downloading. Kept in [file] so the queue survives process
 * death and reboots; the download worker is re-enqueued on start when it isn't empty.
 */
class InstallQueue(private val file: File) {
    private val json = Json { ignoreUnknownKeys = true }
    private val _items = MutableStateFlow(load())

    val items: StateFlow<List<QueueItem>> = _items.asStateFlow()

    val head: QueueItem? get() = _items.value.firstOrNull()

    /** Appends [item], unless its app is already queued. Returns whether it was added. */
    fun add(item: QueueItem): Boolean = update { items ->
        if (items.any { it.appId == item.appId }) null else items + item
    }

    /** Removes [appId] from the queue: a cancel, or the end of its install step. */
    fun remove(appId: String): Boolean = update { items ->
        if (items.none { it.appId == appId }) null else items.filterNot { it.appId == appId }
    }

    operator fun contains(appId: String): Boolean = _items.value.any { it.appId == appId }

    /** Applies [change] (null = no change) and saves; returns whether anything changed. */
    @Synchronized
    private fun update(change: (List<QueueItem>) -> List<QueueItem>?): Boolean {
        val next = change(_items.value) ?: return false
        save(next)
        _items.value = next
        return true
    }

    private fun load(): List<QueueItem> = try {
        if (file.isFile) json.decodeFromString<List<QueueItem>>(file.readText()) else emptyList()
    } catch (e: IOException) {
        emptyList()
    } catch (e: SerializationException) {
        emptyList()
    } catch (e: IllegalArgumentException) {
        emptyList()
    }

    private fun save(items: List<QueueItem>) {
        try {
            file.parentFile?.mkdirs()
            val tmp = File(file.parentFile, "${file.name}.tmp")
            tmp.writeText(json.encodeToString(items))
            if (!tmp.renameTo(file)) {
                file.delete()
                tmp.renameTo(file)
            }
        } catch (e: IOException) {
            // The queue still works in memory; only surviving a restart is lost.
        }
    }
}
