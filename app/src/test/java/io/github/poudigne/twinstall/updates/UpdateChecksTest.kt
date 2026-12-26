package io.github.poudigne.twinstall.updates

import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import io.github.poudigne.twinstall.MainActivity
import io.github.poudigne.twinstall.apps.InstalledApp
import io.github.poudigne.twinstall.catalog.AppSource
import io.github.poudigne.twinstall.catalog.Category
import io.github.poudigne.twinstall.release.Resolution
import io.github.poudigne.twinstall.release.ResolveResult
import io.github.poudigne.twinstall.settings.UpdateInterval
import io.github.poudigne.twinstall.ui.browse.TestApps
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class UpdateChecksTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val gbaduo = TestApps.app("gbaduo", Category.EMULATOR, name = "GBADuo")
    private val retrods = TestApps.app("retrods", Category.EMULATOR, name = "RetroDS")
    private val melonds = TestApps.app("melonds", Category.EMULATOR, name = "melonDS")

    @Test
    fun checkerFindsOnlyOutdatedInstalledApps() = runTest {
        val checker = UpdateChecker(
            loadCatalog = { TestApps.catalog.copy(apps = listOf(gbaduo, retrods, melonds)) },
            readInstalled = { _ ->
                mapOf(
                    gbaduo.packageName to InstalledApp(gbaduo.packageName, "1.0.5", 22),
                    retrods.packageName to InstalledApp(retrods.packageName, "1.2.0", 5),
                )
            },
            readTracked = { _, _ -> emptyMap() },
            resolve = { app -> ResolveResult.Success(Resolution(if (app.id == "gbaduo") "v1.0.6" else "v1.2.0", "u")) },
        )
        // GBADuo is outdated, RetroDS is up to date, melonDS isn't installed.
        assertEquals(listOf(FoundUpdate("gbaduo", "GBADuo", "v1.0.6")), checker.check().found)
    }

    @Test
    fun downloadPageAppsAreNeverCheckedOrAnnounced() = runTest {
        val page = TestApps.app("pageapp", Category.GAME, source = AppSource.Page("https://example.com/dl"))
        val resolved = mutableListOf<String>()
        val checker = UpdateChecker(
            loadCatalog = { TestApps.catalog.copy(apps = listOf(page)) },
            readInstalled = { _ -> mapOf(page.packageName to InstalledApp(page.packageName, "1.0.0", 1)) },
            readTracked = { _, _ -> emptyMap() },
            resolve = { app -> resolved += app.id; ResolveResult.Success(Resolution("v9.0.0", "u")) },
        )
        assertEquals(emptyList<FoundUpdate>(), checker.check().found)
        assertEquals(emptyList<String>(), resolved)
    }

    @Test
    fun skippedReleaseIsNotAnnouncedButTheNextOneIs() = runTest {
        var latest = "v1.0.6"
        val checker = UpdateChecker(
            loadCatalog = { TestApps.catalog.copy(apps = listOf(gbaduo)) },
            readInstalled = { _ -> mapOf(gbaduo.packageName to InstalledApp(gbaduo.packageName, "1.0.5", 22)) },
            readTracked = { _, _ -> emptyMap() },
            resolve = { ResolveResult.Success(Resolution(latest, "u")) },
            readSkipped = { mapOf(gbaduo.packageName to "v1.0.6") },
        )
        assertEquals(emptyList<FoundUpdate>(), checker.check().found)
        latest = "v1.0.7"
        assertEquals(listOf(FoundUpdate("gbaduo", "GBADuo", "v1.0.7")), checker.check().found)
    }

    @Test
    fun aRecognizedInstallHasNoUpdateAndAFailedLookupIsReported() = runTest {
        val recognized = mutableListOf<String>()
        val checker = UpdateChecker(
            loadCatalog = { TestApps.catalog.copy(apps = listOf(gbaduo, retrods)) },
            readInstalled = { _ ->
                mapOf(
                    // Reports 0.1 for release v1.0, like Balatro Dual Screen.
                    gbaduo.packageName to InstalledApp(gbaduo.packageName, "0.1", 3),
                    retrods.packageName to InstalledApp(retrods.packageName, "1.2.0", 5),
                )
            },
            readTracked = { _, _ -> emptyMap() },
            resolve = { app -> if (app.id == "gbaduo") ResolveResult.Success(Resolution("v1.0", "u", sha256 = "ab")) else ResolveResult.Failure(io.github.poudigne.twinstall.release.ResolutionError.Offline) },
            recognize = { app, installed, _, latest ->
                recognized += app.id
                io.github.poudigne.twinstall.tracking.TrackedInstall(installed.packageName, app.id, tag = latest.version, assetUrl = latest.apkUrl, versionCode = installed.versionCode, installedAt = 1)
            },
        )
        val result = checker.check()
        assertEquals(emptyList<FoundUpdate>(), result.found)
        assertEquals(setOf("retrods"), result.unresolved)
        assertEquals(listOf("gbaduo"), recognized)
    }

    @Test
    fun aFailedLookupKeepsWhatWasNotified() {
        val previous = mapOf("gbaduo" to "v1.0.7", "retrods" to "v1.2.1", "updated" to "v2")
        // GBADuo couldn't be looked up, RetroDS is still pending, "updated" was installed since.
        val remembered = rememberedAfter(previous, listOf(FoundUpdate("retrods", "RetroDS", "v1.2.1")), unresolved = setOf("gbaduo"))
        assertEquals(mapOf("gbaduo" to "v1.0.7", "retrods" to "v1.2.1"), remembered)
        // The next check finds GBADuo v1.0.7 again: not new.
        assertEquals(emptyList<FoundUpdate>(), newUpdates(remembered, listOf(FoundUpdate("gbaduo", "GBADuo", "v1.0.7"))))
    }

    @Test
    fun deduplication() {
        val found = listOf(FoundUpdate("gbaduo", "GBADuo", "v1.0.7"), FoundUpdate("retrods", "RetroDS", "v1.2.1"))
        assertEquals(found, newUpdates(emptyMap(), found))
        assertEquals(emptyList<FoundUpdate>(), newUpdates(mapOf("gbaduo" to "v1.0.7", "retrods" to "v1.2.1"), found))
        assertEquals(listOf(found[0]), newUpdates(mapOf("gbaduo" to "v1.0.6", "retrods" to "v1.2.1"), found))
    }

    @Test
    fun notificationIsPostedOncePerReleaseAndOpensInstalled() {
        val manager = context.getSystemService(NotificationManager::class.java)
        val notifier = UpdateNotifier(context)
        val found = listOf(FoundUpdate("gbaduo", "GBADuo", "v1.0.7"), FoundUpdate("retrods", "RetroDS", "v1.2.1"))
        // Without the permission nothing is posted, but the releases are remembered.
        notifier.notifyNew(listOf(FoundUpdate("other", "Other", "v1")))
        assertTrue(shadowOf(manager).allNotifications.isEmpty())

        shadowOf(context as android.app.Application).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        notifier.notifyNew(found)
        val posted = shadowOf(manager).allNotifications.single()
        assertEquals("2 updates available", shadowOf(posted).contentTitle.toString())
        assertEquals("GBADuo v1.0.7, RetroDS v1.2.1", shadowOf(posted).contentText.toString())
        val intent = shadowOf(posted.contentIntent).savedIntent
        assertEquals(io.github.poudigne.twinstall.ui.browse.BrowseCategory.INSTALLED, MainActivity.tabToOpen(intent))
        assertNull(MainActivity.tabToOpen(android.content.Intent()))

        manager.cancelAll()
        notifier.notifyNew(found) // same releases: nothing new
        assertTrue(shadowOf(manager).allNotifications.isEmpty())
        notifier.notifyNew(listOf(FoundUpdate("gbaduo", "GBADuo", "v1.0.8"))) // newer release
        assertEquals("1 update available", shadowOf(shadowOf(manager).allNotifications.single()).contentTitle.toString())

        // One new release among announced ones: the title counts both, the text names only the new one.
        manager.cancelAll()
        notifier.notifyNew(listOf(FoundUpdate("gbaduo", "GBADuo", "v1.0.8"), FoundUpdate("brawl", "Brawl Recompiled", "builder-v0.5.16")))
        val mixed = shadowOf(shadowOf(manager).allNotifications.single())
        assertEquals("2 updates available", mixed.contentTitle.toString())
        assertEquals("Brawl Recompiled builder-v0.5.16", mixed.contentText.toString())
    }

    @Test
    fun workerChecksThenNotifies() {
        val notified = mutableListOf<CheckResult>()
        val found = CheckResult(listOf(FoundUpdate("gbaduo", "GBADuo", "v1.0.6")))
        val worker = TestListenableWorkerBuilder<UpdateCheckWorker>(context)
            .setWorkerFactory(
                object : WorkerFactory() {
                    override fun createWorker(appContext: Context, workerClassName: String, workerParameters: WorkerParameters): ListenableWorker =
                        UpdateCheckWorker(appContext, workerParameters, { found }, { notified += it })
                },
            )
            .build()
        assertEquals(ListenableWorker.Result.success(), runBlocking { worker.doWork() })
        assertEquals(listOf(found), notified)
    }

    @Test
    fun scheduleFollowsTheInterval() {
        assertNull(UpdateSchedule.request(UpdateInterval.OFF))
        val request = UpdateSchedule.request(UpdateInterval.H12)!!
        assertEquals(TimeUnit.HOURS.toMillis(12), request.workSpec.intervalDuration)
        assertEquals(TimeUnit.HOURS.toMillis(12), request.workSpec.initialDelay)
        assertTrue(request.workSpec.constraints.requiresBatteryNotLow())
    }
}
