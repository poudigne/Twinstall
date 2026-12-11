package io.github.poudigne.twinstall.ui.browse

import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import io.github.poudigne.twinstall.catalog.Category
import io.github.poudigne.twinstall.ui.theme.TwinstallTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ScreenshotStripTest {
    @get:Rule
    val compose = createComposeRule()

    private val withShots = TestApps.app("shots", Category.GAME)
        .copy(screenshots = listOf("https://example.com/1.png", "https://example.com/2.png", "https://example.com/3.png"))
    private val oneShot = TestApps.app("one", Category.GAME).copy(screenshots = listOf("https://example.com/1.png"))
    private val withoutShots = TestApps.app("plain", Category.GAME)

    @Test
    fun noStripWithoutScreenshots() {
        compose.setContent { TwinstallTheme { AppDetailsPane(withoutShots, onOpenUrl = {}, controller = DetailsController()) } }
        compose.onNodeWithTag("details-plain").assertExists()
        compose.onNodeWithTag("screenshots-plain").assertDoesNotExist()
    }

    @Test
    fun stripShowsThePositionFromTheController() {
        val controller = DetailsController()
        compose.setContent { TwinstallTheme { AppDetailsPane(withShots, onOpenUrl = {}, controller = controller) } }
        compose.onNodeWithTag("screenshot-position-shots", useUnmergedTree = true).assertTextEquals("1 / 3")
        compose.runOnIdle { kotlinx.coroutines.runBlocking { controller.stateFor(withShots).screenshots.scrollToPage(2) } }
        compose.onNodeWithTag("screenshot-position-shots", useUnmergedTree = true).assertTextEquals("3 / 3")
    }

    @Test
    fun footerListsTheDetailsControlsAndDimsScreenshotsWhenThereIsNothingToPage() {
        compose.setContent { TwinstallTheme { AppDetailsPane(oneShot, onOpenUrl = {}, controller = DetailsController()) } }
        compose.onNodeWithTag("details-footer").assertExists()
        compose.onNodeWithTag("legend-RS", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("legend-X", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("legend-L2-R2", useUnmergedTree = true).assertExists()
        // "Back" only belongs to the full-screen page.
        compose.onNodeWithTag("legend-B", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun pageModeFooterHasBack() {
        compose.setContent {
            TwinstallTheme { AppDetailsPane(withShots, onOpenUrl = {}, controller = DetailsController(), pageMode = true) }
        }
        compose.onNodeWithTag("legend-B", useUnmergedTree = true).assertExists()
    }

    @Test
    fun controllerKeepsStateForTheSameAppAndResetsForAnother() {
        val controller = DetailsController()
        val a = controller.stateFor(withShots)
        assertSame(a, controller.stateFor(withShots))
        val b = controller.stateFor(withoutShots)
        assertNotSame(a, b)
        assertEquals("plain", controller.current?.appId)
        assertEquals(0, b.scroll.value)
        assertEquals(0, b.screenshots.pageCount)
    }
}
