package io.github.poudigne.twinstall.dualscreen

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import io.github.poudigne.twinstall.catalog.CatalogOrigin
import io.github.poudigne.twinstall.catalog.CatalogState
import io.github.poudigne.twinstall.catalog.CatalogSync
import io.github.poudigne.twinstall.ui.browse.BrowseActions
import io.github.poudigne.twinstall.ui.browse.BrowseCategory
import io.github.poudigne.twinstall.ui.browse.BrowseScreen
import io.github.poudigne.twinstall.ui.browse.BrowseUiState
import io.github.poudigne.twinstall.ui.browse.BrowseViewModel
import io.github.poudigne.twinstall.ui.browse.TestApps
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

/**
 * The top screen and the second display side by side in one window, sharing a [SecondScreen],
 * like MainActivity does across the activity and its Presentation (dual-screen spec).
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w834dp-h900dp-land")
class SecondScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val catalogState = MutableStateFlow(CatalogState(TestApps.catalog, CatalogOrigin.SAVED, CatalogSync.LIVE))
    private val secondScreen = SecondScreen(displayId = 2, scrollStepPx = 150f)
    private val useSecondScreen = mutableStateOf(true)
    private val opened = mutableListOf<String>()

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
                Column {
                    Box(Modifier.weight(1f)) {
                        BrowseScreen(state, "0.1.0", actions, secondScreen = secondScreen.takeIf { useSecondScreen.value })
                    }
                    // The "bottom screen": short, so its details have to scroll.
                    if (useSecondScreen.value) {
                        Box(Modifier.fillMaxWidth().height(220.dp)) {
                            SecondScreenDetails(state, secondScreen, onOpenUrl = actions::openUrl)
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    private fun press(tag: String, key: Key) = compose.onNodeWithTag(tag).performKeyInput { pressKey(key) }
    private fun back() {
        compose.waitForIdle() // let Back handlers enabled by the previous key take effect
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
    }

    @Test
    fun fullWidthGridOnTopAndFocusedAppOnTheSecondScreen() {
        launch()
        compose.onNodeWithTag("card-pokedaisy").assertIsFocused()
        // The only details are on the second screen; the top has no details pane.
        compose.onNodeWithTag("second-screen").assertExists()
        compose.onNodeWithTag("details-pokedaisy").assertExists()
        compose.onNodeWithTag("controls-hint").assertTextContains("Details on the bottom screen", substring = true)

        press("card-pokedaisy", Key.DirectionRight)
        compose.onNodeWithTag("card-melonds").assertIsFocused()
        compose.onNodeWithTag("details-melonds").assertExists()
        compose.onNodeWithTag("details-pokedaisy").assertDoesNotExist()
    }

    @Test
    fun detailsModeScrollsPagesAndOpensHomepageWhileTheCardKeepsFocus() {
        launch()
        press("card-pokedaisy", Key.ButtonA)
        assertTrue(secondScreen.detailsMode)
        compose.onNodeWithTag("controls-hint").assertTextContains("Details mode", substring = true)

        press("card-pokedaisy", Key.DirectionDown)
        compose.waitForIdle()
        assertTrue("scrolled", secondScreen.details.current!!.scroll.value > 0)
        compose.onNodeWithTag("card-pokedaisy").assertIsFocused()

        press("card-pokedaisy", Key.DirectionRight)
        compose.waitForIdle()
        assertEquals(1, secondScreen.details.current!!.screenshots.currentPage)
        compose.onNodeWithTag("card-pokedaisy").assertIsFocused() // D-pad didn't move grid focus

        press("card-pokedaisy", Key.ButtonA)
        compose.runOnIdle { assertEquals(listOf("https://example.com/pokedaisy"), opened) }
    }

    @Test
    fun backLeavesDetailsModeThenExits() {
        launch()
        press("card-pokedaisy", Key.ButtonA)
        back()
        assertFalse(secondScreen.detailsMode)
        compose.onNodeWithTag("card-pokedaisy").assertIsFocused()
        assertFalse(compose.activity.isFinishing)
        back()
        assertTrue(compose.activity.isFinishing)
    }

    @Test
    fun shoulderButtonLeavesDetailsModeAndSwitchesCategory() {
        launch()
        press("card-pokedaisy", Key.ButtonA)
        press("card-pokedaisy", Key.ButtonR1)
        assertFalse(secondScreen.detailsMode)
        compose.onNodeWithTag("tab-GAMES").assertIsSelected()
    }

    @Test
    fun secondScreenMessageWhenTheCategoryIsEmpty() {
        launch()
        press("card-pokedaisy", Key.ButtonL1) // wraps to TOOLS: no apps
        compose.onNodeWithTag("second-screen").assertExists()
        compose.onNode(
            hasText("No apps in this category yet.") and hasAnyAncestor(hasTestTag("second-screen")),
            useUnmergedTree = true,
        ).assertExists()
    }

    @Test
    fun switchingLayoutsKeepsTheFocusedApp() {
        launch()
        press("card-pokedaisy", Key.DirectionRight)
        compose.onNodeWithTag("card-melonds").assertIsFocused()

        useSecondScreen.value = false // second display removed
        compose.waitForIdle()
        compose.onNodeWithTag("card-melonds").assertIsFocused()
        compose.onNodeWithTag("details-melonds").assertExists() // two-pane details pane is back

        useSecondScreen.value = true // and added again
        compose.waitForIdle()
        compose.onNodeWithTag("card-melonds").assertIsFocused()
    }

    @Test
    fun secondDisplayDetectedAfterLaunchShowsTheFocusedCard() {
        // On the device the display arrives just after the first frame (single-screen layout).
        useSecondScreen.value = false
        launch()
        compose.onNodeWithTag("card-pokedaisy").assertIsFocused()
        useSecondScreen.value = true
        compose.waitForIdle()
        compose.onNodeWithTag("card-pokedaisy").assertIsFocused()
        compose.onNode(hasTestTag("details-pokedaisy") and hasAnyAncestor(hasTestTag("second-screen"))).assertExists()
    }

    @Test
    fun loadingMessageOnTheSecondScreen() {
        catalogState.value = CatalogState()
        launch()
        assertEquals(BrowseUiState.Phase.LOADING, BrowseUiState(catalogState.value).phase)
        compose.onNodeWithTag("second-screen").assertExists()
    }
}
