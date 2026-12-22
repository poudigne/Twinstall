package io.github.poudigne.twinstall.install

import android.content.Intent
import io.github.poudigne.twinstall.catalog.Category
import io.github.poudigne.twinstall.release.Resolution
import io.github.poudigne.twinstall.ui.browse.TestApps
import java.io.File
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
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
    private val recorded = mutableListOf<QueueItem?>()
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
            onInstalled = { refreshed++; recorded += it },
            notifyConfirmation = { notified += it.appId },
            uiStarted = { uiStarted },
            committedStore = InstallQueue(File(tmp.root, "committed.json")),
            wallClockMs = { wallClock },
        )
    }

    private var wallClock = 1_000_000_000L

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
        val notified = mutableListOf<Int?>()
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { manager.states.collect { seen += it } }
        manager.processQueue { _, percent -> notified += percent }
        collector.cancel()

        assertEquals(listOf("gbaduo", "retrods"), installed)
        // While GBADuo downloads, RetroDS waits.
        val gbaduoRunning = seen.filter { it["gbaduo"] is DownloadState.Downloading }
        assertTrue(gbaduoRunning.isNotEmpty())
        assertTrue(gbaduoRunning.all { it["retrods"] == DownloadState.Queued })
        assertTrue(seen.any { it["gbaduo"] == DownloadState.Downloading(100) })
        // The notification isn't updated on every percent (Android rate-limits notifications).
        assertTrue(notified.size < 10)
        // Both wait for Android's install result; the queue is empty.
        assertEquals(mapOf("gbaduo" to DownloadState.Installing, "retrods" to DownloadState.Installing), manager.states.value)
        assertEquals(null, manager.currentItem())
    }

    @Test
    fun cancellingTheRunningDownloadMovesOnToTheNext() = runTest {
        manager.request(gbaduo, resolution("gbaduo"))
        manager.request(retrods, resolution("retrods"))
        serve(); serve()
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            manager.states.collect { states ->
                val gba = states["gbaduo"]
                if (gba is DownloadState.Downloading && (gba.percent ?: 0) > 0) manager.cancel("gbaduo")
            }
        }
        manager.processQueue { _, _ -> }
        job.cancel()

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
        // The installed release is handed over to be recorded (app-tracking spec).
        assertEquals("gbaduo", recorded.single()?.appId)
        assertEquals(resolution("gbaduo").apkUrl, recorded.single()?.apkUrl)
        assertTrue(manager.states.value.isEmpty())
        assertTrue(manager.confirmations.value.isEmpty())
        assertFalse(downloader.fileFor("gbaduo").exists())

        manager.onInstallResult("retrods", "Retrods", InstallStatus.Failure(InstallFailure.CONFLICT))
        assertEquals(DownloadState.Failed(InstallFailure.CONFLICT), manager.states.value["retrods"])
        // Failures and aborts record nothing.
        manager.onInstallResult("gbaduo", "Gbaduo", InstallStatus.Failure(InstallFailure.ABORTED))
        assertEquals(1, recorded.size)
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

    private fun restartedManager() = InstallManager(
        InstallQueue(File(tmp.root, "queue.json")), downloader, { _, _ -> null },
        scheduleWorker = {}, onInstalled = { recorded += it },
        committedStore = InstallQueue(File(tmp.root, "committed.json")), wallClockMs = { wallClock },
    )

    @Test
    fun anInstallConfirmedAfterTheProcessEndedIsStillRecorded() = runTest {
        manager.request(gbaduo, resolution("gbaduo"))
        serve()
        manager.processQueue { _, _ -> }
        // Twinstall's process ends while Android shows the confirmation; a new one gets the result.
        val restarted = restartedManager()
        restarted.onInstallResult("gbaduo", "Gbaduo", InstallStatus.Success)

        assertEquals("gbaduo", recorded.single()?.appId)
        assertEquals("v1", recorded.single()?.version)
        // Handled once: nothing left to record again.
        assertTrue(InstallQueue(File(tmp.root, "committed.json")).items.value.isEmpty())
    }

    @Test
    fun aFailedOrAbandonedCommittedInstallIsForgotten() = runTest {
        manager.request(gbaduo, resolution("gbaduo"))
        serve()
        manager.processQueue { _, _ -> }
        restartedManager().onInstallResult("gbaduo", "Gbaduo", InstallStatus.Failure(InstallFailure.ABORTED))
        assertTrue(InstallQueue(File(tmp.root, "committed.json")).items.value.isEmpty())

        manager.request(retrods, resolution("retrods"))
        serve()
        manager.processQueue { _, _ -> }
        wallClock += 25 * 60 * 60 * 1000L // a day later, nobody answered the prompt
        restartedManager()
        assertTrue(InstallQueue(File(tmp.root, "committed.json")).items.value.isEmpty())
        assertTrue(recorded.isEmpty())
    }
}
