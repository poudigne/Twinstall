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
import io.github.poudigne.twinstall.apps.InstalledApp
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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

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
    @Config(qualifiers = "w834dp-h468dp-land")
    fun ownCardSaysRunning() {
        val self = TestApps.app("twinstall", Category.TOOL, name = "Twinstall").copy(packageName = BuildConfig.APPLICATION_ID)
        val state = BrowseUiState(
            catalogState = CatalogState(TestApps.catalog.copy(apps = listOf(self)), CatalogOrigin.SAVED, CatalogSync.LIVE),
            visibleApps = listOf(self),
            selectedApp = self,
            installed = mapOf(self.packageName to InstalledApp(self.packageName, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE.toLong())),
            releases = mapOf(self.id to ReleaseInfo.Resolved(Resolution("v${BuildConfig.VERSION_NAME}", "u"))),
        )
        val actions = object : BrowseActions {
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
        }
        compose.setContent { TwinstallTheme { BrowseScreen(state, BuildConfig.VERSION_NAME, actions) } }
        compose.onNode(hasTestTag("legend-A") and hasAnyDescendant(hasText("Running")), useUnmergedTree = true).assertExists()
        compose.onNode(hasTestTag("installed-twinstall"), useUnmergedTree = true).assertExists()
    }
}
