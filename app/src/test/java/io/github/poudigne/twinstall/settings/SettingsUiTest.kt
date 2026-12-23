package io.github.poudigne.twinstall.settings

import androidx.activity.ComponentActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import io.github.poudigne.twinstall.catalog.CatalogOrigin
import io.github.poudigne.twinstall.catalog.CatalogState
import io.github.poudigne.twinstall.catalog.CatalogSync
import io.github.poudigne.twinstall.ui.browse.BrowseActions
import io.github.poudigne.twinstall.ui.browse.BrowseCategory
import io.github.poudigne.twinstall.ui.browse.BrowseScreen
import io.github.poudigne.twinstall.ui.browse.BrowseViewModel
import io.github.poudigne.twinstall.ui.browse.TestApps
import io.github.poudigne.twinstall.ui.theme.TwinstallTheme
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w834dp-h468dp-land")
class SettingsUiTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var state by mutableStateOf(SettingsUiState())
    private val savedTokens = mutableListOf<String?>()
    private var notificationSettingsOpened = 0

    private val settingsActions = object : SettingsActions {
        override fun cycleInterval() {
            state = state.copy(interval = state.interval.next())
        }

        override fun cycleChannel() {
            state = state.copy(channel = state.channel.next())
        }

        override fun saveToken(token: String?) {
            savedTokens += token
            state = state.copy(tokenSet = token != null)
        }

        override fun openNotificationSettings() {
            notificationSettingsOpened++
        }

        override fun updateSelf() = Unit
        override fun cancelSelfUpdate() = Unit
        override fun checkSelf() = Unit
    }

    private fun launch() {
        val vm = BrowseViewModel(MutableStateFlow(CatalogState(TestApps.catalog, CatalogOrigin.SAVED, CatalogSync.LIVE))) {}
        val actions = object : BrowseActions {
            override fun selectCategory(category: BrowseCategory) = vm.selectCategory(category)
            override fun nextCategory() = vm.nextCategory()
            override fun previousCategory() = vm.previousCategory()
            override fun openSearch() = vm.openSearch()
            override fun setQuery(query: String) = vm.setQuery(query)
            override fun closeSearch() = vm.closeSearch()
            override fun select(appId: String) = vm.select(appId)
            override fun openUrl(url: String) = Unit
            override fun runPrimaryAction(app: io.github.poudigne.twinstall.catalog.CatalogApp) = Unit
            override fun uninstall(app: io.github.poudigne.twinstall.catalog.CatalogApp) = Unit
            override fun openApp(app: io.github.poudigne.twinstall.catalog.CatalogApp) = Unit
            override fun skipUpdate(app: io.github.poudigne.twinstall.catalog.CatalogApp, skip: Boolean) = Unit
        }
        compose.setContent {
            TwinstallTheme {
                val ui by vm.uiState.collectAsState()
                BrowseScreen(ui, "0.1.0", actions, settings = state, settingsActions = settingsActions)
            }
        }
        compose.waitForIdle()
    }

    private fun pressOn(tag: String, key: Key) = compose.onNodeWithTag(tag).performKeyInput { pressKey(key) }

    @Test
    fun startOpensTheMenuAndBClosesIt() {
        launch()
        compose.onNode(hasTestTag("legend-Start") and hasAnyDescendant(hasText("Menu")), useUnmergedTree = true).assertExists()
        pressOn("card-pokedaisy", Key.ButtonStart)
        compose.onNodeWithTag("menu-settings").assertIsFocused()
        pressOn("menu-settings", Key.ButtonB)
        compose.onNode(isDialog()).assertDoesNotExist()
        compose.onNodeWithTag("card-pokedaisy").assertIsFocused()
    }

    @Test
    fun settingsRowsWithTheController() {
        launch()
        pressOn("card-pokedaisy", Key.ButtonStart)
        pressOn("menu-settings", Key.ButtonA)
        compose.onNodeWithTag("setting-interval").assertIsFocused()
        compose.onNode(hasTestTag("setting-interval") and hasAnyDescendant(hasText("Every 24 hours")), useUnmergedTree = true).assertExists()

        // A cycles the interval: 24 h → Off.
        pressOn("setting-interval", Key.ButtonA)
        compose.onNode(hasTestTag("setting-interval") and hasAnyDescendant(hasText("Off")), useUnmergedTree = true).assertExists()

        // D-pad down: Twinstall updates; A switches Stable → Nightly.
        pressOn("setting-interval", Key.DirectionDown)
        compose.onNodeWithTag("setting-channel").assertIsFocused()
        compose.onNode(hasTestTag("setting-channel") and hasAnyDescendant(hasText("Stable")), useUnmergedTree = true).assertExists()
        pressOn("setting-channel", Key.ButtonA)
        compose.onNode(hasTestTag("setting-channel") and hasAnyDescendant(hasText("Nightly")), useUnmergedTree = true).assertExists()

        // D-pad down twice more: Notifications.
        pressOn("setting-channel", Key.DirectionDown)
        compose.onNodeWithTag("setting-token").assertIsFocused()
        pressOn("setting-token", Key.DirectionDown)
        compose.onNodeWithTag("setting-notifications").assertIsFocused()
        pressOn("setting-notifications", Key.ButtonA)
        compose.runOnIdle { assertEquals(1, notificationSettingsOpened) }

    }

    // The token dialog's text field can't be laid out under Robolectric's legacy graphics in a
    // dialog window (it never settles); entering a token is checked on the Duo (task 4.2).
    @Test
    fun savedTokenShowsAsSetNeverItsValue() {
        launch()
        pressOn("card-pokedaisy", Key.ButtonStart)
        pressOn("menu-settings", Key.ButtonA)
        compose.onNode(hasTestTag("setting-token") and hasAnyDescendant(hasText("Not set")), useUnmergedTree = true).assertExists()
        compose.runOnIdle { settingsActions.saveToken("github_pat_secret") }
        compose.onNode(hasTestTag("setting-token") and hasAnyDescendant(hasText("Set")), useUnmergedTree = true).assertExists()
        compose.onNode(hasText("github_pat_secret", substring = true), useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun rejectedTokenIsShown() {
        state = SettingsUiState(tokenSet = true, tokenRejected = true)
        launch()
        pressOn("card-pokedaisy", Key.ButtonStart)
        pressOn("menu-settings", Key.ButtonA)
        compose.onNode(hasTestTag("setting-token") and hasAnyDescendant(hasText("Rejected by GitHub")), useUnmergedTree = true).assertExists()
    }

}
