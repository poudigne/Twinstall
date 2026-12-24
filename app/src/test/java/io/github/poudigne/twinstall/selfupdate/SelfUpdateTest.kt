package io.github.poudigne.twinstall.selfupdate

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.core.app.ApplicationProvider
import io.github.poudigne.twinstall.BuildConfig
import io.github.poudigne.twinstall.catalog.CatalogApp
import io.github.poudigne.twinstall.catalog.CatalogOrigin
import io.github.poudigne.twinstall.catalog.CatalogState
import io.github.poudigne.twinstall.catalog.CatalogSync
import io.github.poudigne.twinstall.catalog.Category
import io.github.poudigne.twinstall.release.ReleaseInfo
import io.github.poudigne.twinstall.release.Resolution
import io.github.poudigne.twinstall.ui.browse.BrowseActions
import io.github.poudigne.twinstall.ui.browse.BrowseCategory
import io.github.poudigne.twinstall.ui.browse.BrowseScreen
import io.github.poudigne.twinstall.ui.browse.BrowseUiState
import io.github.poudigne.twinstall.ui.browse.TestApps
import io.github.poudigne.twinstall.ui.theme.TwinstallTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import io.github.poudigne.twinstall.MainActivity
import io.github.poudigne.twinstall.apps.PrimaryAction
import io.github.poudigne.twinstall.catalog.AppSource
import io.github.poudigne.twinstall.install.DownloadState
import io.github.poudigne.twinstall.settings.AboutDialog
import io.github.poudigne.twinstall.settings.SettingsActions
import io.github.poudigne.twinstall.settings.SettingsUiState
import io.github.poudigne.twinstall.settings.UpdateChannel
import io.github.poudigne.twinstall.updates.FoundUpdate
import io.github.poudigne.twinstall.updates.openTarget
import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class SelfUpdateTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun noticeAfterASelfUpdate() {
        val manager = context.getSystemService(NotificationManager::class.java)
        SelfUpdateReceiver().onReceive(context, Intent(Intent.ACTION_MY_PACKAGE_REPLACED))
        assertTrue(shadowOf(manager).allNotifications.isEmpty()) // no permission: nothing

        shadowOf(context as Application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        SelfUpdateReceiver().onReceive(context, Intent(Intent.ACTION_MY_PACKAGE_REPLACED))
        val posted = shadowOf(manager).allNotifications.single()
        assertEquals("Twinstall updated to ${BuildConfig.VERSION_NAME}", shadowOf(posted).contentTitle.toString())
    }

    @Test
    fun twinstallIsNotListedAndItsSourceIsBuiltIn() {
        val self = TestApps.app("twinstall", Category.TOOL, name = "Twinstall").copy(packageName = BuildConfig.APPLICATION_ID)
        val state = CatalogState(TestApps.catalog.copy(apps = TestApps.catalog.apps + self), CatalogOrigin.SAVED, CatalogSync.LIVE)
        assertEquals(TestApps.catalog.apps, state.withoutSelf().catalog!!.apps) // an old saved catalog listing it
        assertEquals(AppSource.GitHub("poudigne/Twinstall", "^twinstall-v[0-9.]+\\.apk$", false), SelfUpdate.app(UpdateChannel.STABLE).source)
        // The background check covers it once, whatever the catalog says.
        assertEquals(listOf(SelfUpdate.app(UpdateChannel.STABLE)), TestApps.catalog.copy(apps = listOf(self)).withSelf(UpdateChannel.STABLE).apps)
    }

    @Test
    fun notificationOpensAboutOnlyForTwinstallAlone() {
        val selfFound = FoundUpdate(SelfUpdate.ID, "Twinstall", "v1.0.1")
        val other = FoundUpdate("gbaduo", "GBADuo", "v1.0.6")
        assertEquals(MainActivity.TAB_ABOUT, openTarget(listOf(selfFound)))
        assertEquals(MainActivity.TAB_INSTALLED, openTarget(listOf(selfFound, other)))
        assertEquals(MainActivity.TAB_INSTALLED, openTarget(listOf(other)))
    }

    @Test
    fun selfUpdateStatus() {
        val current = "v${BuildConfig.VERSION_NAME}"
        assertEquals(PrimaryAction.OPEN, SelfUpdateState(release = resolved(current)).action)
        assertFalse(SelfUpdateState(release = resolved(current)).updateAvailable)
        assertTrue(SelfUpdateState(release = resolved("v99.0.0")).updateAvailable)
        assertEquals(PrimaryAction.CANCEL, SelfUpdateState(release = resolved("v99.0.0"), download = DownloadState.Downloading(10)).action)
        assertFalse(SelfUpdateState(release = null).updateAvailable) // no release published yet
    }

    @Test
    fun aboutExplainsANightlyOnTheStableChannel() {
        val settingsActions = object : SettingsActions {
            override fun cycleInterval() = Unit
            override fun cycleChannel() = Unit
            override fun saveToken(token: String?) = Unit
            override fun openNotificationSettings() = Unit
            override fun updateSelf() = Unit
            override fun cancelSelfUpdate() = Unit
            override fun checkSelf() = Unit
        }
        // Running 1.1.3-nightly.4 on Stable while the latest release is v1.1.2: no downgrade offered.
        var state by androidx.compose.runtime.mutableStateOf(
            SelfUpdateState(versionName = "1.1.3-nightly.4", release = resolved("v1.1.2"), channel = UpdateChannel.STABLE),
        )
        compose.setContent { TwinstallTheme { AboutDialog(state, settingsActions, onDismiss = {}) } }
        compose.onNodeWithText("Up to date.").assertExists()
        compose.onNodeWithTag("about-update").assertDoesNotExist()
        compose.onNodeWithText("You’re on a nightly build. Stable updates resume when a release newer than this build is out.").assertExists()

        // On Nightly the line goes; a newer release is offered on either channel.
        compose.runOnIdle { state = state.copy(channel = UpdateChannel.NIGHTLY) }
        compose.onNodeWithTag("about-nightly-on-stable").assertDoesNotExist()
        compose.runOnIdle { state = state.copy(release = resolved("v1.1.3")) }
        compose.onNodeWithText("Update to v1.1.3").assertExists()
    }

    @Test
    @Config(qualifiers = "w834dp-h468dp-land")
    fun theHeaderMarksTheVersionWhileAnUpdateIsAvailable() {
        val newer = resolved("v99.0.0")
        var state by androidx.compose.runtime.mutableStateOf(
            BrowseUiState(
                catalogState = CatalogState(TestApps.catalog, CatalogOrigin.SAVED, CatalogSync.LIVE),
                visibleApps = TestApps.catalog.apps,
                selectedApp = TestApps.catalog.apps.first(),
                releases = mapOf(SelfUpdate.ID to newer),
            ),
        )
        compose.setContent { TwinstallTheme { BrowseScreen(state, BuildConfig.VERSION_NAME, actions) } }
        compose.onNodeWithTag("update-${SelfUpdate.ID}").assertExists()
        compose.onNodeWithText("Version ${BuildConfig.VERSION_NAME}").assertExists()

        // Downloading: the mark goes (no update to start any more).
        compose.runOnIdle { state = state.copy(downloads = mapOf(SelfUpdate.ID to DownloadState.Downloading(40))) }
        compose.onNodeWithTag("update-${SelfUpdate.ID}").assertDoesNotExist()

        // Up to date, or the lookup failed: no mark.
        compose.runOnIdle { state = state.copy(downloads = emptyMap(), releases = mapOf(SelfUpdate.ID to resolved("v${BuildConfig.VERSION_NAME}"))) }
        compose.onNodeWithTag("update-${SelfUpdate.ID}").assertDoesNotExist()
        compose.runOnIdle { state = state.copy(releases = mapOf(SelfUpdate.ID to ReleaseInfo.Failed(io.github.poudigne.twinstall.release.ResolutionError.Offline))) }
        compose.onNodeWithTag("update-${SelfUpdate.ID}").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w834dp-h468dp-land")
    fun startMenuAboutWithAnUpdate() {
        val calls = mutableListOf<String>()
        val settingsActions = object : SettingsActions {
            override fun cycleInterval() = Unit
            override fun cycleChannel() = Unit
            override fun saveToken(token: String?) = Unit
            override fun openNotificationSettings() = Unit
            override fun updateSelf() { calls += "update" }
            override fun cancelSelfUpdate() { calls += "cancel" }
            override fun checkSelf() { calls += "check" }
        }
        val state = BrowseUiState(
            catalogState = CatalogState(TestApps.catalog, CatalogOrigin.SAVED, CatalogSync.LIVE),
            visibleApps = TestApps.catalog.apps,
            selectedApp = TestApps.catalog.apps.first(),
            releases = mapOf(SelfUpdate.ID to resolved("v99.0.0")),
        )
        compose.setContent {
            TwinstallTheme { BrowseScreen(state, BuildConfig.VERSION_NAME, actions, settings = SettingsUiState(), settingsActions = settingsActions) }
        }
        // The Start legend says there's a Twinstall update.
        compose.onNode(hasTestTag("legend-Start") and hasAnyDescendant(hasText("Menu · Twinstall update")), useUnmergedTree = true).assertExists()
        val first = "card-${TestApps.catalog.apps.first().id}"
        compose.onNodeWithTag(first).performKeyInput { pressKey(Key.ButtonStart) }
        compose.onNodeWithText("About · update available").assertExists()
        compose.onNodeWithTag("menu-settings").performKeyInput { pressKey(Key.DirectionDown) }
        compose.onNodeWithTag("menu-about").assertIsFocused()
        compose.onNodeWithTag("menu-about").performKeyInput { pressKey(Key.ButtonA) }

        // About: version, status, "Update to v99.0.0" focused; A updates.
        compose.onNode(isDialog()).assert(hasAnyDescendant(hasText("Version ${BuildConfig.VERSION_NAME}")))
        compose.onNodeWithText("Version v99.0.0 is available.").assertExists()
        compose.onNodeWithTag("about-update").assertIsFocused()
        compose.onNodeWithTag("about-update").performKeyInput { pressKey(Key.ButtonA) }
        compose.onNodeWithTag("about-update").performKeyInput { pressKey(Key.DirectionDown) }
        compose.onNodeWithTag("about-check").assertIsFocused()
        compose.onNodeWithTag("about-check").performKeyInput { pressKey(Key.ButtonA) }
        compose.runOnIdle { assertEquals(listOf("update", "check"), calls) }
        compose.onNodeWithTag("about-check").performKeyInput { pressKey(Key.ButtonB) }
        compose.onNode(isDialog()).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w834dp-h468dp-land")
    fun aboutUpToDate() {
        val settingsActions = object : SettingsActions {
            override fun cycleInterval() = Unit
            override fun cycleChannel() = Unit
            override fun saveToken(token: String?) = Unit
            override fun openNotificationSettings() = Unit
            override fun updateSelf() = Unit
            override fun cancelSelfUpdate() = Unit
            override fun checkSelf() = Unit
        }
        compose.setContent {
            TwinstallTheme { AboutDialog(SelfUpdateState(release = resolved("v${BuildConfig.VERSION_NAME}")), settingsActions, onDismiss = {}) }
        }
        compose.onNodeWithText("Up to date.").assertExists()
        compose.onNodeWithTag("about-update").assertDoesNotExist()
        compose.onNodeWithTag("about-check").assertIsFocused()
    }

    @Test
    @Config(qualifiers = "w834dp-h468dp-land")
    fun checkForUpdatesGivesFeedback() {
        var checks = 0
        val settingsActions = object : SettingsActions {
            override fun cycleInterval() = Unit
            override fun cycleChannel() = Unit
            override fun saveToken(token: String?) = Unit
            override fun openNotificationSettings() = Unit
            override fun updateSelf() = Unit
            override fun cancelSelfUpdate() = Unit
            override fun checkSelf() { checks++ }
        }
        var state by androidx.compose.runtime.mutableStateOf(SelfUpdateState(release = resolved("v${BuildConfig.VERSION_NAME}")))
        compose.setContent { TwinstallTheme { AboutDialog(state, settingsActions, onDismiss = {}) } }

        // Checking: the status and the button say so, and A does nothing more.
        compose.runOnIdle { state = state.copy(checking = true) }
        compose.onNodeWithText("Checking for updates…").assertExists()
        compose.onNodeWithText("Checking…").assertExists()
        compose.onNodeWithTag("about-check").assertIsFocused()
        compose.onNodeWithTag("about-check").performKeyInput { pressKey(Key.ButtonA) }
        compose.runOnIdle { assertEquals(0, checks) }

        // Done: up to date, with the time it was checked; the button is back.
        compose.runOnIdle { state = state.copy(checking = false, checkedAt = java.time.Instant.now()) }
        compose.onNode(hasTestTag("about-status") and hasText("Up to date. Checked at ", substring = true)).assertExists()
        compose.onNodeWithText("Check for updates").assertExists()
        compose.onNodeWithTag("about-check").performKeyInput { pressKey(Key.ButtonA) }
        compose.runOnIdle { assertEquals(1, checks) }
    }

    private fun resolved(tag: String) = ReleaseInfo.Resolved(Resolution(tag, "u"))

    private val actions = object : BrowseActions {
        override fun selectCategory(category: BrowseCategory) = Unit
        override fun nextCategory() = Unit
        override fun previousCategory() = Unit
        override fun openSearch() = Unit
        override fun setQuery(query: String) = Unit
        override fun closeSearch() = Unit
        override fun select(appId: String) = Unit
        override fun openUrl(url: String) = Unit
        override fun runPrimaryAction(app: CatalogApp) = Unit
        override fun uninstall(app: CatalogApp) = Unit
        override fun openApp(app: CatalogApp) = Unit
        override fun skipUpdate(app: CatalogApp, skip: Boolean) = Unit
    }
}
