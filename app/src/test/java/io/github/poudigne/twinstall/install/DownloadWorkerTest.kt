package io.github.poudigne.twinstall.install

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import io.github.poudigne.twinstall.catalog.Category
import io.github.poudigne.twinstall.release.Resolution
import io.github.poudigne.twinstall.ui.browse.TestApps
import java.io.File
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DownloadWorkerTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private val server = MockWebServer()

    @Before
    fun setUp() = server.start()

    @After
    fun tearDown() = server.close()

    @Test
    fun workerProcessesTheQueueInOrder() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val installed = mutableListOf<String>()
        val manager = InstallManager(
            queue = InstallQueue(File(tmp.root, "queue.json")),
            downloader = ApkDownloader(OkHttpClient(), File(tmp.root, "downloads")),
            installer = { _, item -> installed += item.appId; null },
            scheduleWorker = {},
        )
        repeat(2) { server.enqueue(MockResponse.Builder().code(200).body(Buffer().write(ByteArray(1000))).build()) }
        manager.request(TestApps.app("gbaduo", Category.EMULATOR), Resolution("v1", server.url("/a.apk").toString()))
        manager.request(TestApps.app("retrods", Category.EMULATOR), Resolution("v2", server.url("/b.apk").toString()))

        val worker = TestListenableWorkerBuilder<DownloadWorker>(context)
            .setWorkerFactory(
                object : WorkerFactory() {
                    override fun createWorker(appContext: Context, workerClassName: String, workerParameters: WorkerParameters): ListenableWorker =
                        DownloadWorker(appContext, workerParameters, manager, InstallNotifications(appContext))
                },
            )
            .build()
        val result = runBlocking { worker.doWork() }

        assertEquals(ListenableWorker.Result.success(), result)
        assertEquals(listOf("gbaduo", "retrods"), installed)
        assertEquals(listOf("/a.apk", "/b.apk"), listOf(server.takeRequest().target, server.takeRequest().target))
    }
}
