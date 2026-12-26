package io.github.poudigne.twinstall.tracking

import io.github.poudigne.twinstall.apps.InstalledApp
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * SHA-256 of installed APKs, computed at most once per installed version (app-tracking spec,
 * "Installed APK hashed once per version") and kept in [store] across restarts.
 */
class ApkHashes(
    private val store: File,
    private val hashFile: (File) -> String? = ::sha256Of,
) {
    @Serializable
    private data class Entry(val versionCode: Long, val lastUpdateTime: Long, val sha256: String)

    private val mutex = Mutex()
    private var cache: MutableMap<String, Entry>? = null

    /** The installed APK's SHA-256 (lowercase hex), or null for split installs and unreadable files. */
    suspend fun sha256(installed: InstalledApp): String? = withContext(Dispatchers.IO) {
        val path = installed.apkPath ?: return@withContext null
        mutex.withLock {
            val entries = cache ?: load().also { cache = it }
            entries[installed.packageName]
                ?.takeIf { it.versionCode == installed.versionCode && it.lastUpdateTime == installed.lastUpdateTime }
                ?.let { return@withLock it.sha256 }
            val hash = hashFile(File(path)) ?: return@withLock null
            entries[installed.packageName] = Entry(installed.versionCode, installed.lastUpdateTime, hash)
            save(entries)
            hash
        }
    }

    private fun load(): MutableMap<String, Entry> = try {
        if (store.isFile) json.decodeFromString<Map<String, Entry>>(store.readText()).toMutableMap() else mutableMapOf()
    } catch (e: IOException) {
        mutableMapOf()
    } catch (e: SerializationException) {
        mutableMapOf()
    } catch (e: IllegalArgumentException) {
        mutableMapOf()
    }

    private fun save(entries: Map<String, Entry>) {
        try {
            store.parentFile?.mkdirs()
            val tmp = File(store.path + ".tmp")
            tmp.writeText(json.encodeToString(entries))
            if (!tmp.renameTo(store)) {
                store.delete()
                tmp.renameTo(store)
            }
        } catch (e: IOException) {
            // Only a cache: the next check hashes again.
        }
    }

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        /** SHA-256 of [file] as lowercase hex, or null when it can't be read. */
        fun sha256Of(file: File): String? = try {
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().buffered().use { input ->
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE * 8)
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    digest.update(buffer, 0, read)
                }
            }
            digest.digest().joinToString("") { "%02x".format(it) }
        } catch (e: IOException) {
            null
        } catch (e: SecurityException) {
            null
        }
    }
}
