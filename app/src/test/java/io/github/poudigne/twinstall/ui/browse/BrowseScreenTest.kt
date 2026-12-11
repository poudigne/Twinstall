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
    private val catalogState = MutableStateFlow(CatalogState(TestApps.catalog, CatalogOrigin.SAVED, CatalogSync.LIVE))

    private fun launch() {
        val vm = BrowseViewModel(catalogState) {}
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
        compose.onNodeWithText("Twinstall").assertIsDisplayed()
        compose.onNodeWithText("Version 0.1.0").assertIsDisplayed()
        compose.onNodeWithTag("catalog-status").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w834dp-h468dp-land")
    fun shoulderButtonsSwitchCategoryWithWrapAround() {
        launch()
        press("card-pokedaisy", Key.ButtonR1)
        compose.onNodeWithTag("tab-GAMES").assertIsSelected()
        compose.onNodeWithTag("card-melonds").assertDoesNotExist()

        press("card-pokedaisy", Key.ButtonR1) // EMULATORS
        compose.onNodeWithTag("card-melonds").assertIsFocused()

        press("card-melonds", Key.ButtonL1)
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

        // A doesn't move focus into the pane (reserved for installing).
        press("card-pokedaisy", Key.ButtonA)
        compose.waitForIdle()
        compose.onNodeWithTag("card-pokedaisy").assertIsFocused()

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

        back()
        compose.onNodeWithTag("card-melonds").assertIsFocused()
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
