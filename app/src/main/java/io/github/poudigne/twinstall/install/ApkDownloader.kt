package io.github.poudigne.twinstall.install

import java.io.File
import java.io.IOException
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

sealed interface DownloadResult {
    data class Done(val file: File) : DownloadResult
    data object Cancelled : DownloadResult
    data class Failed(val reason: InstallFailure) : DownloadResult
}

/**
 * Streams an APK to [dir] with progress, and checks it against what the source reported before
 * anyone installs it (app-install spec, "Verify before installing"): the size, when known, and the
 * SHA-256, when GitHub published one. The file only gets its final name once it passed; a failed
 * or cancelled download leaves nothing behind.
 */
class ApkDownloader(private val client: OkHttpClient, private val dir: File) {
    fun fileFor(appId: String) = File(dir, "$appId.apk")

    /**
     * Downloads [item]. [onProgress] gets (bytes so far, total or null). [isCancelled] is checked
     * between chunks, like coroutine cancellation.
     */
    suspend fun download(
        item: QueueItem,
        onProgress: suspend (downloaded: Long, total: Long?) -> Unit = { _, _ -> },
        isCancelled: () -> Boolean = { false },
    ): DownloadResult = withContext(Dispatchers.IO) {
        dir.mkdirs()
        val part = File(dir, "${item.appId}.apk.part")
        val target = fileFor(item.appId)
        target.delete()
        var finished = false
        try {
            val digest = MessageDigest.getInstance("SHA-256")
            client.newCall(Request.Builder().url(item.apkUrl).build()).execute().use { response ->
                if (!response.isSuccessful) return@withContext DownloadResult.Failed(InstallFailure.DOWNLOAD)
                val body = response.body
                val total = item.sizeBytes ?: body.contentLength().takeIf { it > 0 }
                var downloaded = 0L
                body.byteStream().use { input ->
                    part.outputStream().use { output ->
                        val buffer = ByteArray(CHUNK)
                        onProgress(0, total)
                        while (true) {
                            ensureActive()
                            if (isCancelled()) return@withContext DownloadResult.Cancelled
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            digest.update(buffer, 0, read)
                            downloaded += read
                            onProgress(downloaded, total)
                        }
                    }
                }
                if (item.sizeBytes != null && downloaded != item.sizeBytes) {
                    return@withContext DownloadResult.Failed(InstallFailure.VERIFICATION)
                }
                val sha256 = digest.digest().joinToString("") { "%02x".format(it) }
                if (item.sha256 != null && !sha256.equals(item.sha256, ignoreCase = true)) {
                    return@withContext DownloadResult.Failed(InstallFailure.VERIFICATION)
                }
            }
            if (!part.renameTo(target)) return@withContext DownloadResult.Failed(InstallFailure.STORAGE)
            finished = true
            DownloadResult.Done(target)
        } catch (e: IOException) {
            val noSpace = generateSequence<Throwable>(e) { it.cause }.any { it.message.orEmpty().contains("ENOSPC") }
            DownloadResult.Failed(if (noSpace) InstallFailure.STORAGE else InstallFailure.DOWNLOAD)
        } catch (e: IllegalArgumentException) {
            DownloadResult.Failed(InstallFailure.DOWNLOAD) // malformed URL
        } finally {
            part.delete()
            if (!finished) target.delete()
        }
    }

    private companion object {
        const val CHUNK = 64 * 1024
    }
}
