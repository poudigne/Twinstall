package io.github.poudigne.twinstall.ui.browse

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import io.github.poudigne.twinstall.R
import io.github.poudigne.twinstall.apps.InstalledApp
import io.github.poudigne.twinstall.catalog.Category
import org.junit.Assert.assertEquals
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
