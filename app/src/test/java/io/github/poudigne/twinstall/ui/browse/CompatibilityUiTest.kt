package io.github.poudigne.twinstall.ui.browse

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import io.github.poudigne.twinstall.catalog.Category
import io.github.poudigne.twinstall.catalog.Compatibility
import io.github.poudigne.twinstall.catalog.CompatibilityStatus
import io.github.poudigne.twinstall.catalog.Platform
import io.github.poudigne.twinstall.ui.theme.TwinstallTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CompatibilityUiTest {
    @get:Rule
    val compose = createComposeRule()

    private val gbaduo = TestApps.app("gbaduo", Category.EMULATOR, name = "GBADuo").copy(
        platforms = listOf(Platform.GBA, Platform.GBC, Platform.GB),
        compatibility = Compatibility(CompatibilityStatus.PLAYABLE, "v1.0.6", "Companion works."),
    )
    private val untested = TestApps.app("melonds", Category.EMULATOR)

    @Test
    fun cardBadgePerStatus() {
        val working = TestApps.app("w", Category.GAME).copy(compatibility = Compatibility(CompatibilityStatus.WORKING, note = "30 fps."))
        val broken = TestApps.app("b", Category.GAME).copy(compatibility = Compatibility(CompatibilityStatus.BROKEN, note = "Crashes."))
        compose.setContent {
            TwinstallTheme {
                Column {
                    listOf(gbaduo, untested, working, broken).forEach {
                        AppCard(it, onFocused = {}, onClick = {}, modifier = Modifier.width(170.dp))
                    }
                }
            }
        }
        compose.onNodeWithTag("compat-gbaduo", useUnmergedTree = true).assertTextEquals("Playable")
        compose.onNodeWithTag("compat-melonds", useUnmergedTree = true).assertTextEquals("Untested")
        compose.onNodeWithTag("compat-w", useUnmergedTree = true).assertTextEquals("Working")
        compose.onNodeWithTag("compat-b", useUnmergedTree = true).assertTextEquals("Broken")
    }

    @Test
    fun detailsShowPlatformsAndCompatibility() {
        compose.setContent { TwinstallTheme { AppDetailsPane(gbaduo, onOpenUrl = {}, controller = DetailsController()) } }
        compose.onNodeWithTag("platforms-gbaduo", useUnmergedTree = true).assertTextEquals("Game Boy Advance · Game Boy Color · Game Boy")
        compose.onNode(hasTestTag("compat-details-gbaduo") and hasAnyDescendant(hasText("Playable · Tested with v1.0.6")), useUnmergedTree = true).assertExists()
        compose.onNode(hasTestTag("compat-details-gbaduo") and hasAnyDescendant(hasText("Companion works.")), useUnmergedTree = true).assertExists()
    }

    @Test
    fun untestedDetailsAndNoPlatforms() {
        compose.setContent { TwinstallTheme { AppDetailsPane(untested, onOpenUrl = {}, controller = DetailsController()) } }
        compose.onNode(hasTestTag("compat-details-melonds") and hasAnyDescendant(hasText("Not tested on the Retroid Pocket Duo yet.")), useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("platforms-melonds", useUnmergedTree = true).assertDoesNotExist()
    }
}
