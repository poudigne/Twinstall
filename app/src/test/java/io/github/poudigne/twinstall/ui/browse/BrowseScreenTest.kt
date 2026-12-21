package io.github.poudigne.twinstall.ui.browse

import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import io.github.poudigne.twinstall.catalog.CatalogOrigin
import io.github.poudigne.twinstall.catalog.CatalogState
import io.github.poudigne.twinstall.catalog.CatalogSync
import io.github.poudigne.twinstall.ui.theme.TwinstallTheme
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Controller behaviour of the browser (catalog-browsing spec). Duo top screen ≈ 834×468 dp. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class BrowseScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val opened = mutableListOf<String>()
    private val primaryActions = mutableListOf<String>()
    private val uninstalled = mutableListOf<String>()
    private val launched = mutableListOf<String>()
    private val catalogState = MutableStateFlow(CatalogState(TestApps.catalog, CatalogOrigin.SAVED, CatalogSync.LIVE))

    private lateinit var vm: BrowseViewModel
    private var installed = emptyMap<String, io.github.poudigne.twinstall.apps.InstalledApp>()

    private fun launch() {
        // Every app resolves to v1.0 at once; installed versions come from [installed].
        val releases = io.github.poudigne.twinstall.release.ReleaseRepository({
            io.github.poudigne.twinstall.release.ResolveResult.Success(io.github.poudigne.twinstall.release.Resolution("v1.0", "u"))
        })
        // Installed apps come from Robolectric's package manager, as on a device.
        val pm = compose.activity.packageManager
        installed.values.forEach { app ->
            org.robolectric.Shadows.shadowOf(pm).installPackage(
                android.content.pm.PackageInfo().apply {
                    packageName = app.packageName
                    versionName = app.versionName
                    longVersionCode = app.versionCode
                },
            )
        }
        vm = BrowseViewModel(
            catalogState,
            releases,
            resolveDelayMs = 0,
            installedApps = io.github.poudigne.twinstall.apps.InstalledApps(pm),
            skippedUpdates = io.github.poudigne.twinstall.tracking.SkippedUpdates(io.github.poudigne.twinstall.tracking.MemorySkipStore()),
        ) {}
        val actions = object : BrowseActions {
            override fun selectCategory(category: BrowseCategory) = vm.selectCategory(category)
            override fun nextCategory() = vm.nextCategory()
            override fun previousCategory() = vm.previousCategory()
            override fun openSearch() = vm.openSearch()
            override fun setQuery(query: String) = vm.setQuery(query)
            override fun closeSearch() = vm.closeSearch()
            override fun select(appId: String) = vm.select(appId)
            override fun openUrl(url: String) {
                opened += url
            }
            override fun runPrimaryAction(app: io.github.poudigne.twinstall.catalog.CatalogApp) {
                primaryActions += app.id
            }
            override fun openApp(app: io.github.poudigne.twinstall.catalog.CatalogApp) { launched += app.id }
            override fun skipUpdate(app: io.github.poudigne.twinstall.catalog.CatalogApp, skip: Boolean) = vm.skipUpdate(app, skip)
            override fun uninstall(app: io.github.poudigne.twinstall.catalog.CatalogApp) {
                uninstalled += app.id
            }
        }
        compose.setContent {
            TwinstallTheme {
                val state by vm.uiState.collectAsState()
                BrowseScreen(state, "0.1.0", actions)
            }
        }
        compose.waitForIdle()
    }

    private fun press(tag: String, key: Key) = compose.onNodeWithTag(tag).performKeyInput { pressKey(key) }
    private fun back() = compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }

    @Test
    @Config(qualifiers = "w834dp-h468dp-land")
    fun firstCardFocusedAtLaunchWithHeader() {
        launch()
        compose.onNodeWithTag("card-pokedaisy").assertIsFocused()
        compose.onNodeWithText("Twinstall (dev)").assertIsDisplayed() // tests run on the debug build
        compose.onNodeWithText("Version 0.1.0").assertIsDisplayed()
        compose.onNodeWithTag("catalog-status").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w834dp-h468dp-land")
    fun shoulderButtonsSwitchCategoryWithWrapAround() {
        installed = mapOf("com.example.pokedaisy" to io.github.poudigne.twinstall.apps.InstalledApp("com.example.pokedaisy", "1.0", 1))
        launch()
        press("card-pokedaisy", Key.ButtonR1) // INSTALLED, right after All
        compose.onNodeWithTag("tab-INSTALLED").assertIsSelected()
        compose.onNodeWithTag("card-pokedaisy").assertIsFocused()
        compose.onNodeWithTag("card-melonds").assertDoesNotExist()

        press("card-pokedaisy", Key.ButtonR1)
        compose.onNodeWithTag("tab-GAMES").assertIsSelected()
        compose.onNodeWithTag("card-melonds").assertDoesNotExist()

        press("card-pokedaisy", Key.ButtonR1) // MODS: none in this catalog
        compose.onNodeWithTag("tab-MODS").assertIsSelected()
        compose.onNodeWithText("No apps in this category yet.").assertIsDisplayed()

        press("tab-MODS", Key.ButtonR1) // EMULATORS: the shoulder buttons still work on an empty tab
        compose.onNodeWithTag("card-melonds").assertIsFocused()

        press("card-melonds", Key.ButtonL1) // MODS
        press("tab-MODS", Key.ButtonL1) // GAMES
        press("card-pokedaisy", Key.ButtonL1) // INSTALLED
        press("card-pokedaisy", Key.ButtonL1) // ALL
        press("card-pokedaisy", Key.ButtonL1) // wraps to TOOLS
        compose.onNodeWithTag("tab-TOOLS").assertIsSelected()
        compose.onNodeWithText("No apps in this category yet.").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w834dp-h468dp-land")
    fun searchFiltersAndBackClosesIt() {
        launch()
        press("card-pokedaisy", Key.ButtonY)
        compose.onNodeWithTag("search-field").assertIsFocused()
        compose.onNodeWithTag("search-field").performTextInput("3ds")
        compose.onNodeWithTag("card-azahar").assertIsDisplayed()
        compose.onNodeWithTag("card-pokedaisy").assertDoesNotExist()

        compose.onNodeWithTag("search-field").performTextInput(" zzz")
        compose.onNodeWithText("No apps match “3ds zzz”.").assertIsDisplayed()

        back()
        compose.onNodeWithTag("search-field").assertDoesNotExist()
        compose.onNodeWithTag("card-melonds").assertIsDisplayed()
        compose.onNodeWithTag("card-pokedaisy").assertIsFocused()
    }

    @Test
    @Config(qualifiers = "w834dp-h468dp-land")
    fun gamepadBClosesSearchFromTheTextField() {
        launch()
        press("card-pokedaisy", Key.ButtonY)
        compose.onNodeWithTag("search-field").performTextInput("3ds")
        press("search-field", Key.ButtonB)
        compose.onNodeWithTag("search-field").assertDoesNotExist()
        compose.onNodeWithTag("card-pokedaisy").assertIsFocused()
    }

    @Test
    @Config(qualifiers = "w834dp-h468dp-land")
    fun twoPaneDetailsFollowFocusAndAreDrivenWithoutEnteringThem() {
        launch()
        compose.onNodeWithTag("details-pokedaisy").assertIsDisplayed()
        press("card-pokedaisy", Key.DirectionRight)
        compose.onNodeWithTag("card-melonds").assertIsFocused()
        compose.onNodeWithTag("details-melonds").assertIsDisplayed()
        press("card-melonds", Key.DirectionLeft)

        // A runs the app's primary action and doesn't move focus into the pane.
        press("card-pokedaisy", Key.ButtonA)
        compose.waitForIdle()
        compose.onNodeWithTag("card-pokedaisy").assertIsFocused()
        assertEquals(listOf("pokedaisy"), primaryActions)

        // R2 pages the side pane's screenshots and X opens the homepage; focus stays on the card.
        press("card-pokedaisy", Key.ButtonR2)
        compose.onNodeWithTag("screenshot-position-pokedaisy", useUnmergedTree = true).assertTextEquals("2 / 3")
        press("card-pokedaisy", Key.ButtonX)
        compose.runOnIdle { assertEquals(listOf("https://example.com/pokedaisy"), opened) }
        compose.onNodeWithTag("card-pokedaisy").assertIsFocused()
        assertFalse(compose.activity.isFinishing)
    }

    @Test
    @Config(qualifiers = "w400dp-h800dp-port")
    fun onePaneOpensFullScreenDetailsAndBackReturnsToCard() {
        launch()
        compose.onNodeWithTag("details-pokedaisy").assertDoesNotExist()
        press("card-pokedaisy", Key.DirectionRight)
        press("card-melonds", Key.ButtonA)
        compose.onNodeWithTag("details-melonds").assertIsDisplayed()
        compose.onNodeWithTag("grid").assertDoesNotExist()
        press("details-melonds", Key.ButtonX)
        compose.runOnIdle { assertEquals(listOf("https://example.com/melonds"), opened) }
        // A on the page is the primary action (A on the narrow grid only opened the page).
        assertEquals(emptyList<String>(), primaryActions)
        press("details-melonds", Key.ButtonA)
        compose.runOnIdle { assertEquals(listOf("melonds"), primaryActions) }

        back()
        compose.onNodeWithTag("card-melonds").assertIsFocused()
    }

    @Test
    @Config(qualifiers = "w834dp-h468dp-land")
    fun legendShowsTheFocusedAppsPrimaryAction() {
        installed = mapOf("com.example.melonds" to io.github.poudigne.twinstall.apps.InstalledApp("com.example.melonds", "1.0", 1))
        launch()
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("Install", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("legend-A", useUnmergedTree = true).assertExists()
        compose.onNode(hasTestTag("legend-A") and hasAnyDescendant(hasText("Install")), useUnmergedTree = true).assertExists()

        press("card-pokedaisy", Key.DirectionRight) // melonDS 1.0 is installed and the latest is v1.0
        compose.waitUntil(5_000) {
            compose.onAllNodes(hasTestTag("legend-A") and hasAnyDescendant(hasText("Open")), useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("action-melonds", useUnmergedTree = true).assertExists()
    }

    @Test
    @Config(qualifiers = "w834dp-h468dp-land")
    fun installedTabCountsUpdatesAndListsThemFirst() {
        // Every release resolves to v1.0: melonDS 0.9 has an update, PokeDaisy 1.0 doesn't.
        installed = mapOf(
            "com.example.pokedaisy" to io.github.poudigne.twinstall.apps.InstalledApp("com.example.pokedaisy", "1.0", 1),
            "com.example.melonds" to io.github.poudigne.twinstall.apps.InstalledApp("com.example.melonds", "0.9", 1),
        )
        launch()
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Installed · 1", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("update-melonds", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("installed-pokedaisy", useUnmergedTree = true).assertExists()

        press("card-pokedaisy", Key.ButtonR1)
        compose.onNodeWithTag("tab-INSTALLED").assertIsSelected()
        compose.onNodeWithTag("card-melonds").assertIsFocused() // updates first
        compose.onNodeWithTag("card-azahar").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w834dp-h468dp-land")
    fun selectOpensTheMoreMenuForInstalledAppsOnly() {
        installed = mapOf("com.example.melonds" to io.github.poudigne.twinstall.apps.InstalledApp("com.example.melonds", "1.0", 1))
        launch()
        // PokeDaisy isn't installed: Select does nothing, and the legend dims it.
        press("card-pokedaisy", Key.ButtonSelect)
        compose.onNode(isDialog()).assertDoesNotExist()

        press("card-pokedaisy", Key.DirectionRight)
        compose.waitUntil(5_000) { compose.onAllNodesWithTag("installed-melonds", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("legend-Select", useUnmergedTree = true).assertExists()
        press("card-melonds", Key.ButtonSelect)
        compose.onNodeWithTag("menu-uninstall").assertIsFocused()

        // B closes it without doing anything; focus is back on the card.
        compose.onNodeWithTag("menu-uninstall").performKeyInput { pressKey(Key.ButtonB) }
        compose.onNode(isDialog()).assertDoesNotExist()
        compose.onNodeWithTag("card-melonds").assertIsFocused()
        assertEquals(emptyList<String>(), uninstalled)

        // Select, then A on Uninstall.
        press("card-melonds", Key.ButtonSelect)
        compose.onNodeWithTag("menu-uninstall").performKeyInput { pressKey(Key.ButtonA) }
        compose.runOnIdle { assertEquals(listOf("melonds"), uninstalled) }
        compose.onNode(isDialog()).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w834dp-h468dp-land")
    fun moreMenuOpensWithoutUpdatingAndSkipsTheRelease() {
        // melonDS 0.9 is installed and v1.0 is out: A would update.
        installed = mapOf("com.example.melonds" to io.github.poudigne.twinstall.apps.InstalledApp("com.example.melonds", "0.9", 1))
        launch()
        press("card-pokedaisy", Key.DirectionRight)
        compose.waitUntil(5_000) { compose.onAllNodesWithTag("update-melonds", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }

        // Select, A on "Open without updating" (focused first): launched, not updated.
        press("card-melonds", Key.ButtonSelect)
        compose.onNodeWithTag("menu-open").assertIsFocused()
        compose.onNodeWithTag("menu-open").performKeyInput { pressKey(Key.ButtonA) }
        compose.runOnIdle {
            assertEquals(listOf("melonds"), launched)
            assertEquals(emptyList<String>(), primaryActions)
        }

        // Select, down, A on "Skip v1.0": the update mark goes, the installed mark shows.
        press("card-melonds", Key.ButtonSelect)
        compose.onNodeWithText("Skip v1.0").assertExists()
        compose.onNodeWithTag("menu-open").performKeyInput { pressKey(Key.DirectionDown) }
        compose.onNodeWithTag("menu-skip_update").assertIsFocused()
        compose.onNodeWithTag("menu-skip_update").performKeyInput { pressKey(Key.ButtonA) }
        compose.waitUntil(5_000) { compose.onAllNodesWithTag("installed-melonds", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("update-melonds", useUnmergedTree = true).assertDoesNotExist()

        // The menu now offers it again, first.
        press("card-melonds", Key.ButtonSelect)
        compose.onNodeWithTag("menu-unskip_update").assertIsFocused()
        compose.onNodeWithTag("menu-unskip_update").performKeyInput { pressKey(Key.ButtonA) }
        compose.waitUntil(5_000) { compose.onAllNodesWithTag("update-melonds", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    @Config(qualifiers = "w834dp-h468dp-land")
    fun focusMovesToACardWhenTheFocusedOneIsUninstalled() {
        installed = mapOf(
            "com.example.pokedaisy" to io.github.poudigne.twinstall.apps.InstalledApp("com.example.pokedaisy", "1.0", 1),
            "com.example.melonds" to io.github.poudigne.twinstall.apps.InstalledApp("com.example.melonds", "1.0", 1),
        )
        launch()
        press("card-pokedaisy", Key.ButtonR1) // Installed
        press("card-pokedaisy", Key.DirectionRight)
        compose.onNodeWithTag("card-melonds").assertIsFocused()

        // melonDS gets uninstalled (Twinstall re-reads installed apps on resume).
        org.robolectric.Shadows.shadowOf(compose.activity.packageManager).deletePackage("com.example.melonds")
        compose.runOnIdle { vm.refreshInstalled() }
        compose.waitUntil(5_000) { compose.onAllNodesWithTag("card-melonds").fetchSemanticsNodes().isEmpty() }
        compose.waitForIdle()
        compose.onNodeWithTag("card-pokedaisy").assertIsFocused()
    }

    @Test
    @Config(qualifiers = "w834dp-h468dp-land")
    fun tappingACardOnlySelectsIt() {
        launch()
        compose.onNodeWithTag("card-melonds").performClick()
        compose.onNodeWithTag("details-melonds").assertIsDisplayed()
        compose.runOnIdle { assertEquals(emptyList<String>(), primaryActions) }
    }

    @Test
    @Config(qualifiers = "w834dp-h468dp-land")
    fun backFromGridExits() {
        launch()
        back()
        assertTrue(compose.activity.isFinishing)
    }

    @Test
    @Config(qualifiers = "w834dp-h468dp-land")
    fun noCatalogMessage() {
        catalogState.value = CatalogState(null, CatalogOrigin.NONE, CatalogSync.OFFLINE)
        launch()
        compose.onNodeWithTag("center-message").assertIsDisplayed()
        compose.onNodeWithTag("grid").assertDoesNotExist()
    }
}
