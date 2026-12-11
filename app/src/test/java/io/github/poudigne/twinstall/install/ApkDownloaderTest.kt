package io.github.poudigne.twinstall.install

import java.io.File
import java.security.MessageDigest
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ApkDownloaderTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private val server = MockWebServer()
    private lateinit var downloader: ApkDownloader
    private val dir get() = File(tmp.root, "downloads")

    private val apk = ByteArray(300_000) { (it % 251).toByte() }
    private val sha = MessageDigest.getInstance("SHA-256").digest(apk).joinToString("") { "%02x".format(it) }

    @Before
    fun setUp() {
        server.start()
        downloader = ApkDownloader(OkHttpClient(), dir)
    }

    @After
    fun tearDown() = server.close()

    private fun serve(bytes: ByteArray = apk) = server.enqueue(MockResponse.Builder().code(200).body(Buffer().write(bytes)).build())
    private fun item(size: Long? = apk.size.toLong(), digest: String? = sha) =
        QueueItem("gbaduo", "GBADuo", "io.github.khumam.gbaduo", "v1.0.6", server.url("/gbaduo.apk").toString(), size, digest)

    @Test
    fun downloadsWithProgressAndVerifies() = runTest {
        serve()
        val progress = mutableListOf<Pair<Long, Long?>>()
        val result = downloader.download(item(), onProgress = { done, total -> progress += done to total })

        val file = (result as DownloadResult.Done).file
        assertArrayEquals(apk, file.readBytes())
        assertEquals(0L to apk.size.toLong(), progress.first())
        assertEquals(apk.size.toLong() to apk.size.toLong(), progress.last())
        assertTrue(progress.zipWithNext().all { (a, b) -> b.first >= a.first })
        assertEquals(listOf("gbaduo.apk"), dir.list()!!.toList())
    }

    @Test
    fun unknownSizeUsesContentLengthAndSkipsMissingChecks() = runTest {
        serve()
        var lastTotal: Long? = -1
        val result = downloader.download(item(size = null, digest = null), onProgress = { _, total -> lastTotal = total })
        assertTrue(result is DownloadResult.Done)
        assertEquals(apk.size.toLong(), lastTotal)
    }

    @Test
    fun sizeMismatchFailsVerificationAndLeavesNothing() = runTest {
        serve(apk.copyOf(1000))
        assertEquals(DownloadResult.Failed(InstallFailure.VERIFICATION), downloader.download(item()))
        assertEquals(0, dir.list()!!.size)
    }

    @Test
    fun digestMismatchFailsVerification() = runTest {
        serve()
        assertEquals(DownloadResult.Failed(InstallFailure.VERIFICATION), downloader.download(item(digest = "00".repeat(32))))
        assertFalse(downloader.fileFor("gbaduo").exists())
    }

    @Test
    fun cancelStopsAndDeletesThePartialFile() = runTest {
        serve()
        var chunks = 0
        val result = downloader.download(item(), onProgress = { _, _ -> chunks++ }, isCancelled = { chunks >= 2 })
        assertEquals(DownloadResult.Cancelled, result)
        assertEquals(0, dir.list()!!.size)
    }

    @Test
    fun httpErrorIsADownloadFailure() = runTest {
        server.enqueue(MockResponse.Builder().code(404).build())
        assertEquals(DownloadResult.Failed(InstallFailure.DOWNLOAD), downloader.download(item()))
    }
}
