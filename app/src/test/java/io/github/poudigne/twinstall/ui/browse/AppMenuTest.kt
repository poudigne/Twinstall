package io.github.poudigne.twinstall.ui.browse

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import io.github.poudigne.twinstall.R
import io.github.poudigne.twinstall.apps.InstalledApp
import io.github.poudigne.twinstall.catalog.Category
import io.github.poudigne.twinstall.apps.PrimaryAction
import io.github.poudigne.twinstall.install.DownloadState
import io.github.poudigne.twinstall.install.InstallFailure
import io.github.poudigne.twinstall.release.ReleaseInfo
import io.github.poudigne.twinstall.release.Resolution
import io.github.poudigne.twinstall.tracking.MemorySkipStore
import io.github.poudigne.twinstall.tracking.SkippedUpdates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AppMenuTest {
    private val gbaduo = TestApps.app("gbaduo", Category.EMULATOR)

    @Test
    fun uninstallOnlyForInstalledApps() {
        assertEquals(emptyList<MenuAction>(), menuActions(gbaduo, BrowseUiState()))
        val installed = BrowseUiState(installed = mapOf(gbaduo.packageName to InstalledApp(gbaduo.packageName, "1", 1)))
        assertEquals(listOf(MenuAction.UNINSTALL), menuActions(gbaduo, installed))
    }

    @Test
    fun downloadPageAppsOfferTheirPageAndLinkOnlyEntriesHaveNoMenu() {
        val pageApp = TestApps.app("pageapp", Category.GAME, source = io.github.poudigne.twinstall.catalog.AppSource.Page("https://example.com/dl"))
        val installed = BrowseUiState(installed = mapOf(pageApp.packageName to InstalledApp(pageApp.packageName, "1", 1)))
        val actions = menuActions(pageApp, installed)
        assertEquals(listOf(MenuAction.OPEN_PAGE, MenuAction.UNINSTALL), actions)
        assertEquals(MenuAction.OPEN_PAGE, initialMenuAction(pageApp, installed, actions))
        assertEquals(emptyList<MenuAction>(), menuActions(pageApp, BrowseUiState()))

        val mod = pageApp.copy(id = "stardual", packageName = "", category = Category.MOD)
        assertEquals(emptyList<MenuAction>(), menuActions(mod, installed))
    }

    private fun withUpdate(skipped: Map<String, String> = emptyMap(), latest: String = "v1.0.6") = BrowseUiState(
        installed = mapOf(gbaduo.packageName to InstalledApp(gbaduo.packageName, "1.0.5", 1)),
        releases = mapOf(gbaduo.id to ReleaseInfo.Resolved(Resolution(latest, "u"))),
        skipped = skipped,
    )

    @Test
    fun updateOffersOpenAndSkipBeforeUninstall() {
        val state = withUpdate()
        assertEquals(PrimaryAction.UPDATE, state.actionFor(gbaduo))
        assertEquals(listOf(MenuAction.OPEN, MenuAction.SKIP_UPDATE, MenuAction.UNINSTALL), menuActions(gbaduo, state))
    }

    @Test
    fun skippedReleaseLeavesOpenAndCanBeOfferedAgain() {
        val state = withUpdate(skipped = mapOf(gbaduo.packageName to "v1.0.6"))
        assertEquals(PrimaryAction.OPEN, state.actionFor(gbaduo))
        assertFalse(state.hasUpdate(gbaduo))
        assertEquals(0, state.copy(catalogState = io.github.poudigne.twinstall.catalog.CatalogState(TestApps.catalog.copy(apps = listOf(gbaduo)))).updateCount)
        assertEquals(listOf(MenuAction.UNSKIP_UPDATE, MenuAction.UNINSTALL), menuActions(gbaduo, state))
    }

    @Test
    fun aNewerReleaseIsOfferedDespiteAnOlderSkip() {
        val state = withUpdate(skipped = mapOf(gbaduo.packageName to "v1.0.6"), latest = "v1.0.7")
        assertEquals(PrimaryAction.UPDATE, state.actionFor(gbaduo))
        assertTrue(state.hasUpdate(gbaduo))
        assertFalse(state.isSkipped(gbaduo))
    }

    @Test
    fun signatureConflictFocusesUninstall() {
        val state = withUpdate()
        val actions = menuActions(gbaduo, state)
        assertEquals(MenuAction.OPEN, initialMenuAction(gbaduo, state, actions))
        val failed = state.copy(downloads = mapOf(gbaduo.id to DownloadState.Failed(InstallFailure.CONFLICT)))
        assertEquals(MenuAction.UNINSTALL, initialMenuAction(gbaduo, failed, actions))
    }

    @Test
    fun skipsArePersistedAndPruned() {
        val store = MemorySkipStore()
        val skips = SkippedUpdates(store)
        skips.set("a", "v2")
        skips.set("b", "v3")
        assertEquals(mapOf("a" to "v2", "b" to "v3"), SkippedUpdates(store).skipped.value) // survives a restart
        skips.prune(checked = setOf("a"), installedPackages = setOf("a"))
        assertEquals(mapOf("a" to "v2", "b" to "v3"), skips.skipped.value) // b wasn't checked: kept
        skips.prune(checked = setOf("a", "b"), installedPackages = setOf("a"))
        assertEquals(mapOf("a" to "v2"), skips.skipped.value)
        assertEquals(mapOf("a" to "v2"), store.values)
        skips.set("a", null)
        assertEquals(emptyMap<String, String>(), store.values)
    }

    @Test
    fun skipLabelsNameTheRelease() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Skip v1.0.6", context.getString(MenuAction.SKIP_UPDATE.label, "v1.0.6"))
        assertEquals("Offer v1.0.6 again", context.getString(MenuAction.UNSKIP_UPDATE.label, "v1.0.6"))
        assertEquals("Open without updating", context.getString(MenuAction.OPEN.label, "v1.0.6"))
    }

    @Test
    fun uninstallAsksAndroidForThePackage() {
        val intent = uninstallIntent("com.khumam.gbaduo")
        assertEquals(Intent.ACTION_DELETE, intent.action)
        assertEquals("package:com.khumam.gbaduo", intent.dataString)
    }

    @Test
    fun signatureConflictPointsToSelectUninstall() {
        val text = ApplicationProvider.getApplicationContext<Context>().getString(R.string.install_failed_conflict)
        assertTrue(text, text.contains("Select, then Uninstall"))
    }
}
