package io.github.poudigne.twinstall.ui.browse

import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import io.github.poudigne.twinstall.catalog.Category
import io.github.poudigne.twinstall.ui.theme.TwinstallTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class ScreenshotStripTest {
    @get:Rule
    val compose = createComposeRule()

    private val withShots = TestApps.app("shots", Category.GAME)
        .copy(screenshots = listOf("https://example.com/1.png", "https://example.com/2.png", "https://example.com/3.png"))
    private val withoutShots = TestApps.app("plain", Category.GAME)

    @Test
    fun noStripWithoutScreenshots() {
        compose.setContent { TwinstallTheme { AppDetailsPane(withoutShots, onOpenUrl = {}) } }
        compose.onNodeWithTag("details-plain").assertExists()
        compose.onNodeWithTag("screenshots-plain").assertDoesNotExist()
    }

    @Test
    fun dpadPagesThroughScreenshotsInTheSingleScreenPane() {
        val first = FocusRequester()
        compose.setContent { TwinstallTheme { AppDetailsPane(withShots, onOpenUrl = {}, firstFocus = first) } }
        compose.onNodeWithTag("screenshot-position-shots", useUnmergedTree = true).assertTextEquals("1 / 3")

        compose.runOnIdle { first.requestFocus() }
        compose.onNodeWithTag("details-shots").performKeyInput { pressKey(Key.DirectionDown) }
        compose.onNodeWithTag("screenshots-shots").assertIsFocused()

        compose.onNodeWithTag("screenshots-shots").performKeyInput { pressKey(Key.DirectionRight) }
        compose.onNodeWithTag("screenshot-position-shots", useUnmergedTree = true).assertTextEquals("2 / 3")
        compose.onNodeWithTag("screenshots-shots").performKeyInput { pressKey(Key.DirectionLeft) }
        compose.onNodeWithTag("screenshot-position-shots", useUnmergedTree = true).assertTextEquals("1 / 3")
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
