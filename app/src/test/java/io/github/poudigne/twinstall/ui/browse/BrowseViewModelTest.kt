package io.github.poudigne.twinstall.ui.browse

import io.github.poudigne.twinstall.catalog.AppSource
import io.github.poudigne.twinstall.catalog.Catalog
import io.github.poudigne.twinstall.catalog.CatalogApp
import io.github.poudigne.twinstall.catalog.CatalogOrigin
import io.github.poudigne.twinstall.catalog.CatalogState
import io.github.poudigne.twinstall.catalog.CatalogSync
import io.github.poudigne.twinstall.catalog.Category
import io.github.poudigne.twinstall.catalog.DualScreen
import io.github.poudigne.twinstall.release.ReleaseInfo
import io.github.poudigne.twinstall.release.ReleaseRepository
import io.github.poudigne.twinstall.release.Resolution
import io.github.poudigne.twinstall.release.ResolveResult
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
class BrowseViewModelTest {
    private fun app(id: String, category: Category, tags: List<String> = emptyList()) = CatalogApp(
        id = id, name = id, packageName = "com.example.${id.replace("-", "")}", category = category,
        description = "d", dualScreen = DualScreen.NONE, setup = "s", minSdk = 29,
        homepage = "https://example.com", source = AppSource.GitHub("a/b", "x", false), tags = tags,
    )

    private val catalog = Catalog(
        schemaVersion = 1,
        updatedAt = Instant.parse("2026-12-11T00:00:00Z"),
        apps = listOf(
            app("pokedaisy", Category.GAME, listOf("pokemon")),
            app("melonds", Category.EMULATOR, listOf("nds")),
            app("azahar", Category.EMULATOR, listOf("3ds")),
            app("launcher", Category.APP),
        ),
    )
    private val source = MutableStateFlow(CatalogState())
    private var refreshCalls = 0

    private val dispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel() = BrowseViewModel(source) { refreshCalls++ }
    private fun BrowseViewModel.visibleIds() = uiState.value.visibleApps.map { it.id }

    @Test
    fun refreshesOnceAndStartsLoading() {
        val vm = viewModel()
        assertEquals(1, refreshCalls)
        assertEquals(BrowseUiState.Phase.LOADING, vm.uiState.value.phase)
    }

    @Test
    fun noCatalogAfterFailedLoad() {
        val vm = viewModel()
        source.value = CatalogState(null, CatalogOrigin.NONE, CatalogSync.OFFLINE)
        assertEquals(BrowseUiState.Phase.NO_CATALOG, vm.uiState.value.phase)
    }

    @Test
    fun catalogArrivalSelectsFirstApp() {
        val vm = viewModel()
        source.value = CatalogState(catalog, CatalogOrigin.SAVED, CatalogSync.LIVE)
        assertEquals(BrowseUiState.Phase.READY, vm.uiState.value.phase)
        assertEquals(listOf("pokedaisy", "melonds", "azahar", "launcher"), vm.visibleIds())
        assertEquals("pokedaisy", vm.uiState.value.selectedApp?.id)
    }

    @Test
    fun categoryChangesFilterAndMoveSelection() {
        val vm = viewModel()
        source.value = CatalogState(catalog, CatalogOrigin.SAVED, CatalogSync.LIVE)
        vm.select("launcher")

        vm.nextCategory() // INSTALLED (nothing installed here)
        assertEquals(BrowseCategory.INSTALLED, vm.uiState.value.category)
        assertEquals(emptyList<String>(), vm.visibleIds())
        vm.nextCategory() // GAMES
        assertEquals(BrowseCategory.GAMES, vm.uiState.value.category)
        assertEquals(listOf("pokedaisy"), vm.visibleIds())
        assertEquals("pokedaisy", vm.uiState.value.selectedApp?.id)

        vm.previousCategory()
        vm.previousCategory()
        vm.previousCategory() // TOOLS (wrapped)
        assertEquals(BrowseCategory.TOOLS, vm.uiState.value.category)
        assertEquals(emptyList<String>(), vm.visibleIds())
        assertNull(vm.uiState.value.selectedApp)
    }

    @Test
    fun selectionFollowsFocusAndSurvivesWhileVisible() {
        val vm = viewModel()
        source.value = CatalogState(catalog, CatalogOrigin.SAVED, CatalogSync.LIVE)
        vm.select("azahar")
        assertEquals("azahar", vm.uiState.value.selectedApp?.id)
        vm.selectCategory(BrowseCategory.EMULATORS)
        assertEquals("azahar", vm.uiState.value.selectedApp?.id)
    }

    @Test
    fun searchFiltersAndClosingClearsIt() {
        val vm = viewModel()
        source.value = CatalogState(catalog, CatalogOrigin.SAVED, CatalogSync.LIVE)
        vm.openSearch()
        vm.setQuery("3ds")
        assertTrue(vm.uiState.value.searchOpen)
        assertEquals(listOf("azahar"), vm.visibleIds())
        assertEquals("azahar", vm.uiState.value.selectedApp?.id)

        vm.closeSearch()
        assertFalse(vm.uiState.value.searchOpen)
        assertEquals("", vm.uiState.value.query)
        assertEquals(4, vm.visibleIds().size)
    }

    @Test
    fun checkForUpdatesShowsCheckingThenTheTime() {
        var selfLookups = 0
        val answer = kotlinx.coroutines.CompletableDeferred<Unit>()
        val releases = ReleaseRepository({ src ->
            if ((src as AppSource.GitHub).repo == "poudigne/Twinstall") {
                selfLookups++
                if (selfLookups > 1) answer.await() // the forced check waits until released
            }
            ResolveResult.Success(Resolution("v${io.github.poudigne.twinstall.BuildConfig.VERSION_NAME}", "u"))
        })
        val vm = BrowseViewModel(source, releases, resolveDelayMs = 0) {}
        assertEquals(1, selfLookups) // at launch
        assertFalse(vm.uiState.value.selfUpdate.checking)

        vm.checkSelf()
        assertTrue(vm.uiState.value.selfUpdate.checking)
        vm.checkSelf() // ignored while checking
        assertEquals(2, selfLookups)

        answer.complete(Unit)
        assertTrue(vm.uiState.value.selfUpdate.checking) // still shown for the minimum time
        dispatcher.scheduler.advanceUntilIdle()
        val state = vm.uiState.value.selfUpdate
        assertFalse(state.checking)
        assertNotNull(state.checkedAt)
        assertEquals(2, selfLookups)
    }

    @Test
    fun selectedAppIsResolvedAndExposed() {
        val resolved = mutableListOf<String>()
        val releases = ReleaseRepository({ src ->
            // Twinstall's own source is looked up at launch too (self-update); left out here.
            (src as AppSource.GitHub).repo.takeIf { it != "poudigne/Twinstall" }?.let { resolved += it }
            ResolveResult.Success(Resolution("v1", "u"))
        })
        val vm = BrowseViewModel(source, releases, resolveDelayMs = 0) {}
        source.value = CatalogState(catalog, CatalogOrigin.SAVED, CatalogSync.LIVE)
        assertEquals("pokedaisy", vm.uiState.value.selectedApp?.id)
        assertEquals(ReleaseInfo.Resolved(Resolution("v1", "u")), vm.uiState.value.selectedRelease)

        vm.select("melonds")
        assertEquals(2, resolved.size)
        assertEquals(ReleaseInfo.Resolved(Resolution("v1", "u")), vm.uiState.value.releases["melonds"])
    }

    @Test
    fun installedAppsAreResolvedWithoutBeingSelected() {
        val resolved = mutableListOf<String>()
        val releases = ReleaseRepository({ src ->
            // Twinstall's own source is looked up at launch too (self-update); left out here.
            (src as AppSource.GitHub).repo.takeIf { it != "poudigne/Twinstall" }?.let { resolved += it }
            ResolveResult.Success(Resolution("v1", "u"))
        })
        val pm = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>().packageManager
        listOf("com.example.melonds", "com.example.launcher").forEach { pkg ->
            org.robolectric.Shadows.shadowOf(pm).installPackage(android.content.pm.PackageInfo().apply { packageName = pkg; versionName = "1"; longVersionCode = 1 })
        }
        // A long debounce: only installed apps are looked up, not the selected one.
        val vm = BrowseViewModel(source, releases, resolveDelayMs = 60_000, installedApps = io.github.poudigne.twinstall.apps.InstalledApps(pm)) {}
        source.value = CatalogState(catalog, CatalogOrigin.SAVED, CatalogSync.LIVE)
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        Thread.sleep(200) // the installed list is read on Dispatchers.IO
        org.robolectric.shadows.ShadowLooper.idleMainLooper()

        assertEquals(setOf("a/b"), resolved.toSet())
        assertEquals(2, resolved.size) // melonds and launcher (both use source a/b here), and no others
        assertEquals(setOf("melonds", "launcher", "twinstall-self"), vm.uiState.value.releases.keys)
    }

    @Test
    fun aTokenChangeRetriesFailedLookupsOfInstalledAndSelectedApps() {
        val catalog = catalog.copy(apps = catalog.apps.map { it.copy(source = AppSource.GitHub("o/${it.id}", "x", false)) })
        val resolved = mutableListOf<String>()
        var limited = true
        val releases = ReleaseRepository({ src ->
            val repo = (src as AppSource.GitHub).repo
            resolved += repo
            when {
                repo == "o/azahar" -> ResolveResult.Success(Resolution("v1", "u")) // fine before the token
                limited -> ResolveResult.Failure(io.github.poudigne.twinstall.release.ResolutionError.RateLimited(Instant.now().plusSeconds(3600)))
                else -> ResolveResult.Success(Resolution("v2", "u"))
            }
        })
        val pm = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>().packageManager
        listOf("com.example.melonds", "com.example.azahar").forEach { pkg ->
            org.robolectric.Shadows.shadowOf(pm).installPackage(android.content.pm.PackageInfo().apply { packageName = pkg; versionName = "1"; longVersionCode = 1 })
        }
        val vm = BrowseViewModel(source, releases, resolveDelayMs = 0, installedApps = io.github.poudigne.twinstall.apps.InstalledApps(pm)) {}
        source.value = CatalogState(catalog, CatalogOrigin.SAVED, CatalogSync.LIVE)
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        Thread.sleep(200) // the installed list is read on Dispatchers.IO
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        // Launch: self, the selected pokedaisy, installed melonds (limited) and azahar (fine).
        assertEquals(setOf("poudigne/Twinstall", "o/pokedaisy", "o/melonds", "o/azahar"), resolved.toSet())
        assertTrue(vm.uiState.value.releases["melonds"] is ReleaseInfo.Failed)

        resolved.clear()
        limited = false
        vm.tokenChanged()

        // Failed ones are asked again; azahar's success is reused; launcher (not installed, not selected) isn't looked up.
        assertEquals(setOf("poudigne/Twinstall", "o/pokedaisy", "o/melonds"), resolved.toSet())
        assertEquals(3, resolved.size)
        assertEquals(ReleaseInfo.Resolved(Resolution("v2", "u")), vm.uiState.value.releases["melonds"])
        assertEquals(ReleaseInfo.Resolved(Resolution("v2", "u")), vm.uiState.value.selectedRelease)
    }

    @Test
    fun aChannelChangeLooksTwinstallUpAgainOnTheNewChannel() {
        val sources = mutableListOf<AppSource.GitHub>()
        val releases = ReleaseRepository({ src ->
            sources += src as AppSource.GitHub
            ResolveResult.Success(Resolution(if (src.includePrerelease) "1.1.3-nightly.4" else "v1.1.2", "u"))
        })
        val channel = kotlinx.coroutines.flow.MutableStateFlow(io.github.poudigne.twinstall.settings.UpdateChannel.STABLE)
        val vm = BrowseViewModel(source, releases, resolveDelayMs = 0, selfChannel = channel) {}
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        val self = { sources.filter { it.repo == "poudigne/Twinstall" } }
        assertEquals(listOf(false), self().map { it.includePrerelease })
        assertEquals("v1.1.2", vm.uiState.value.selfUpdate.latestVersion)

        channel.value = io.github.poudigne.twinstall.settings.UpdateChannel.NIGHTLY
        org.robolectric.shadows.ShadowLooper.idleMainLooper()

        assertEquals(listOf(false, true), self().map { it.includePrerelease })
        assertEquals("1.1.3-nightly.4", vm.uiState.value.selfUpdate.latestVersion)
        assertEquals(io.github.poudigne.twinstall.settings.UpdateChannel.NIGHTLY, vm.uiState.value.selfUpdate.channel)
    }

    @Test
    fun brokenEntriesAreHiddenUnlessInstalled() {
        val broken = io.github.poudigne.twinstall.catalog.Compatibility(io.github.poudigne.twinstall.catalog.CompatibilityStatus.BROKEN, "v1", "Crashes.")
        val withBroken = catalog.copy(
            apps = catalog.apps.map { if (it.id == "melonds" || it.id == "azahar") it.copy(compatibility = broken) else it },
        )
        val pm = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>().packageManager
        org.robolectric.Shadows.shadowOf(pm).installPackage(android.content.pm.PackageInfo().apply { packageName = "com.example.azahar"; versionName = "1"; longVersionCode = 1 })
        val vm = BrowseViewModel(source, installedApps = io.github.poudigne.twinstall.apps.InstalledApps(pm)) {}
        source.value = CatalogState(withBroken, CatalogOrigin.SAVED, CatalogSync.LIVE)
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        Thread.sleep(200) // the installed list is read on Dispatchers.IO
        org.robolectric.shadows.ShadowLooper.idleMainLooper()

        // melonDS (broken, not installed) is gone everywhere; Azahar (broken, installed) stays.
        assertEquals(listOf("pokedaisy", "azahar", "launcher"), vm.visibleIds())
        assertEquals(3, vm.uiState.value.catalogState.catalog!!.apps.size) // the header count
        vm.selectCategory(BrowseCategory.EMULATORS)
        assertEquals(listOf("azahar"), vm.visibleIds())
        vm.selectCategory(BrowseCategory.INSTALLED)
        assertEquals(listOf("azahar"), vm.visibleIds())
        vm.selectCategory(BrowseCategory.ALL)
        vm.openSearch()
        vm.setQuery("melonds")
        assertEquals(emptyList<String>(), vm.visibleIds())
    }

    @Test
    fun downloadPageAppsAreNotLookedUpAndLinkOnlyNeverInstalled() {
        val resolved = mutableListOf<AppSource>()
        val releases = ReleaseRepository({ src ->
            if (src !is AppSource.GitHub || src.repo != "poudigne/Twinstall") resolved += src
            ResolveResult.Success(Resolution("v1", "u"))
        })
        val pageApp = TestApps.app("pageapp", io.github.poudigne.twinstall.catalog.Category.GAME, source = AppSource.Page("https://example.com/dl"))
        val mod = TestApps.app("stardual", io.github.poudigne.twinstall.catalog.Category.MOD, source = AppSource.Page("https://www.nexusmods.com/m/1"))
            .copy(packageName = "")
        val pm = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>().packageManager
        org.robolectric.Shadows.shadowOf(pm).installPackage(android.content.pm.PackageInfo().apply { packageName = pageApp.packageName; versionName = "1"; longVersionCode = 1 })
        val vm = BrowseViewModel(source, releases, resolveDelayMs = 0, installedApps = io.github.poudigne.twinstall.apps.InstalledApps(pm)) {}
        source.value = CatalogState(catalog.copy(apps = listOf(pageApp, mod)), CatalogOrigin.SAVED, CatalogSync.LIVE)
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        Thread.sleep(200) // the installed list is read on Dispatchers.IO
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        vm.select("stardual")
        org.robolectric.shadows.ShadowLooper.idleMainLooper()

        assertEquals(emptyList<AppSource>(), resolved)
        assertEquals(0, vm.uiState.value.updateCount)
        assertEquals(io.github.poudigne.twinstall.apps.PrimaryAction.OPEN, vm.uiState.value.actionFor(pageApp))
        vm.selectCategory(BrowseCategory.INSTALLED)
        assertEquals(listOf("pageapp"), vm.visibleIds())
    }

    @Test
    fun theLatestReleaseInstalledElsewhereIsRecognizedAndLosesItsUpdateMark() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val db = androidx.room.Room.inMemoryDatabaseBuilder(context, io.github.poudigne.twinstall.tracking.TwinstallDatabase::class.java)
            .allowMainThreadQueries().build()
        try {
            val dir = java.nio.file.Files.createTempDirectory("vm").toFile()
            val apk = java.io.File(dir, "base.apk").apply { writeText("melonds v1.0") }
            val sha = io.github.poudigne.twinstall.tracking.ApkHashes.sha256Of(apk)!!
            val pm = context.packageManager
            // Installed elsewhere, reporting 0.1 for release v1.0: the version comparison says "update".
            org.robolectric.Shadows.shadowOf(pm).installPackage(
                android.content.pm.PackageInfo().apply {
                    packageName = "com.example.melonds"; versionName = "0.1"; longVersionCode = 3
                    applicationInfo = android.content.pm.ApplicationInfo().apply { packageName = "com.example.melonds"; sourceDir = apk.path }
                },
            )
            val releases = ReleaseRepository({ src ->
                if ((src as AppSource.GitHub).repo == "o/melonds") ResolveResult.Success(Resolution("v1.0", "https://x/m.apk", sha256 = sha)) else ResolveResult.Success(Resolution("v1", "u"))
            })
            val catalog = catalog.copy(apps = catalog.apps.map { it.copy(source = AppSource.GitHub("o/${it.id}", "x", false)) })
            val dao = db.trackedInstalls()
            val tracked = io.github.poudigne.twinstall.tracking.TrackedInstalls(dao, kotlinx.coroutines.MainScope())
            val recognizer = io.github.poudigne.twinstall.tracking.InstallRecognizer(
                io.github.poudigne.twinstall.tracking.ApkHashes(java.io.File(dir, "apk-hashes.json")),
                tracked::record,
            )
            val vm = BrowseViewModel(source, releases, resolveDelayMs = 0, installedApps = io.github.poudigne.twinstall.apps.InstalledApps(pm), trackedInstalls = tracked, recognizer = recognizer) {}
            source.value = CatalogState(catalog, CatalogOrigin.SAVED, CatalogSync.LIVE)
            repeat(6) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                Thread.sleep(100) // installed list, hashing and Room run off the main thread
            }
            org.robolectric.shadows.ShadowLooper.idleMainLooper()

            val record = kotlinx.coroutines.runBlocking { dao.all() }.single()
            assertEquals("v1.0", record.tag)
            assertEquals(3L, record.versionCode)
            val melonds = catalog.apps.first { it.id == "melonds" }
            assertFalse(vm.uiState.value.hasUpdate(melonds))
        } finally {
            db.close()
        }
    }

    @Test
    fun recordsSurviveAColdStartWhereResumeRefreshesFirst() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val db = androidx.room.Room.inMemoryDatabaseBuilder(context, io.github.poudigne.twinstall.tracking.TwinstallDatabase::class.java)
            .allowMainThreadQueries().build()
        try {
            val dao = db.trackedInstalls()
            kotlinx.coroutines.runBlocking {
                dao.upsert(
                    io.github.poudigne.twinstall.tracking.TrackedInstall(
                        "com.example.melonds", "melonds", tag = "v1.0", assetUrl = "https://x/m.apk", versionCode = 1, installedAt = 1,
                    ),
                )
            }
            val pm = context.packageManager
            org.robolectric.Shadows.shadowOf(pm).installPackage(android.content.pm.PackageInfo().apply { packageName = "com.example.melonds"; versionName = "0.1"; longVersionCode = 1 })
            // A fresh process: the saved catalog is already there, and the first refresh is the resume one.
            source.value = CatalogState(catalog, CatalogOrigin.SAVED, CatalogSync.LIVE)
            val apps = io.github.poudigne.twinstall.apps.InstalledApps(pm)
            val tracked = io.github.poudigne.twinstall.tracking.TrackedInstalls(dao, kotlinx.coroutines.MainScope())
            val vm = BrowseViewModel(source, installedApps = apps, trackedInstalls = tracked) {}
            vm.refreshInstalled()
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            Thread.sleep(300) // the installed list is read on Dispatchers.IO
            org.robolectric.shadows.ShadowLooper.idleMainLooper()

            assertEquals(listOf("com.example.melonds"), kotlinx.coroutines.runBlocking { dao.all() }.map { it.packageName })
        } finally {
            db.close()
        }
    }
}
