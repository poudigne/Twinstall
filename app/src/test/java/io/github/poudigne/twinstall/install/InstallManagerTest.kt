package io.github.poudigne.twinstall.install

import android.content.Intent
import io.github.poudigne.twinstall.catalog.Category
import io.github.poudigne.twinstall.release.Resolution
import io.github.poudigne.twinstall.ui.browse.TestApps
import java.io.File
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The download queue and install results (app-install spec), with a fake installer. */
@RunWith(RobolectricTestRunner::class)
class InstallManagerTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private val server = MockWebServer()
    private val installed = mutableListOf<String>()
    private var installFailure: InstallFailure? = null
    private var scheduled = 0
    private var refreshed = 0
    private val notified = mutableListOf<String>()
    private var uiStarted = true
    private lateinit var downloader: ApkDownloader
    private lateinit var manager: InstallManager

    private val apk = ByteArray(300_000) { 7 }
    private val gbaduo = TestApps.app("gbaduo", Category.EMULATOR)
    private val retrods = TestApps.app("retrods", Category.EMULATOR)

    @Before
    fun setUp() {
        server.start()
        downloader = ApkDownloader(OkHttpClient(), File(tmp.root, "downloads"))
        manager = InstallManager(
            queue = InstallQueue(File(tmp.root, "queue.json")),
            downloader = downloader,
            installer = { file, item ->
                assertTrue(file.isFile)
                installed += item.appId
                installFailure
            },
            scheduleWorker = { scheduled++ },
            onInstalled = { refreshed++ },
            notifyConfirmation = { notified += it.appId },
            uiStarted = { uiStarted },
        )
    }

    @After
    fun tearDown() = server.close()

    private fun resolution(id: String) = Resolution("v1", server.url("/$id.apk").toString(), sizeBytes = apk.size.toLong())
    private fun serve() = server.enqueue(MockResponse.Builder().code(200).body(Buffer().write(apk)).build())

    @Test
    fun twoQueuedAppsDownloadAndInstallInOrder() = runTest {
        manager.request(gbaduo, resolution("gbaduo"))
        manager.request(retrods, resolution("retrods"))
        assertEquals(2, scheduled)
        assertEquals(mapOf("gbaduo" to DownloadState.Queued, "retrods" to DownloadState.Queued), manager.states.value)

        serve(); serve()
        val seen = mutableListOf<Map<String, DownloadState>>()
        manager.processQueue { _, _ -> seen += manager.states.value }

        assertEquals(listOf("gbaduo", "retrods"), installed)
        // While GBADuo downloads, RetroDS waits.
        assertEquals(DownloadState.Downloading(null), seen.first()["gbaduo"])
        assertEquals(DownloadState.Queued, seen.first()["retrods"])
        assertTrue(seen.any { it["gbaduo"] == DownloadState.Downloading(100) })
        // Both wait for Android's install result; the queue is empty.
        assertEquals(mapOf("gbaduo" to DownloadState.Installing, "retrods" to DownloadState.Installing), manager.states.value)
        assertEquals(null, manager.currentItem())
    }

    @Test
    fun cancellingTheRunningDownloadMovesOnToTheNext() = runTest {
        manager.request(gbaduo, resolution("gbaduo"))
        manager.request(retrods, resolution("retrods"))
        serve(); serve()
        manager.processQueue { item, percent -> if (item.appId == "gbaduo" && (percent ?: 0) > 0) manager.cancel("gbaduo") }

        assertEquals(listOf("retrods"), installed)
        assertFalse("gbaduo" in manager.states.value)
        assertFalse(downloader.fileFor("gbaduo").exists())
    }

    @Test
    fun aFailedInstallStartIsReportedAndTheQueueContinues() = runTest {
        installFailure = InstallFailure.VERIFICATION
        manager.request(gbaduo, resolution("gbaduo"))
        serve()
        manager.processQueue { _, _ -> }
        assertEquals(DownloadState.Failed(InstallFailure.VERIFICATION), manager.states.value["gbaduo"])
        assertFalse(downloader.fileFor("gbaduo").exists())

        // Asking again clears the failure.
        manager.request(gbaduo, resolution("gbaduo"))
        assertEquals(DownloadState.Queued, manager.states.value["gbaduo"])
    }

    @Test
    fun installResults() = runTest {
        manager.request(gbaduo, resolution("gbaduo"))
        serve()
        manager.processQueue { _, _ -> }

        // The prompt is waiting; Twinstall is in the background, so a notification carries it.
        uiStarted = false
        val prompt = Intent("android.content.pm.action.CONFIRM_INSTALL")
        manager.onInstallResult("gbaduo", "Gbaduo", InstallStatus.PendingUserAction, prompt)
        assertEquals(listOf("gbaduo"), notified)
        assertEquals(listOf("gbaduo"), manager.confirmations.value.map { it.appId })
        assertEquals(DownloadState.Installing, manager.states.value["gbaduo"])

        manager.onInstallResult("gbaduo", "Gbaduo", InstallStatus.Success)
        assertEquals(1, refreshed)
        assertTrue(manager.states.value.isEmpty())
        assertTrue(manager.confirmations.value.isEmpty())
        assertFalse(downloader.fileFor("gbaduo").exists())

        manager.onInstallResult("retrods", "Retrods", InstallStatus.Failure(InstallFailure.CONFLICT))
        assertEquals(DownloadState.Failed(InstallFailure.CONFLICT), manager.states.value["retrods"])
    }

    @Test
    fun resumeSchedulesAWorkerOnlyWhenTheQueueSurvived() {
        manager.resume()
        assertEquals(0, scheduled)
        manager.request(gbaduo, resolution("gbaduo"))
        val restarted = InstallManager(InstallQueue(File(tmp.root, "queue.json")), downloader, { _, _ -> null }, scheduleWorker = { scheduled++ })
        restarted.resume()
        assertEquals(2, scheduled)
        assertEquals(DownloadState.Queued, restarted.states.value["gbaduo"])
    }
}
