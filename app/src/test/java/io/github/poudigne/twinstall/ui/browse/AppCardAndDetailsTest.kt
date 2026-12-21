package io.github.poudigne.twinstall.ui.browse

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.poudigne.twinstall.catalog.AppSource
import io.github.poudigne.twinstall.ui.theme.TwinstallTheme
import io.github.poudigne.twinstall.R
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AppCardAndDetailsTest {
    @get:Rule
    val compose = createComposeRule()

    private val pokedaisy = TestApps.apps[0]
    private val melonds = TestApps.apps[1]

    @Test
    fun cardWithoutIconShowsLetterAndCanTakeFocus() {
        val focus = FocusRequester()
        compose.setContent {
            TwinstallTheme { AppCard(melonds, onFocused = {}, onClick = {}, modifier = Modifier.focusRequester(focus)) }
        }
        // The card merges its children's semantics, so look inside it with the unmerged tree.
        // Robolectric's legacy graphics measure text at ~1 px per character, so short texts are
        // checked for existence; real rendering is checked on the Duo.
        compose.onNodeWithTag("icon-letter-melonds", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("M", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("melonDS", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("Opt. 2 screens", useUnmergedTree = true).assertIsDisplayed()

        compose.runOnIdle { focus.requestFocus() }
        compose.onNodeWithTag("card-melonds").assertIsFocused()
    }

    @Test
    fun cardsHaveTheSameHeightWithOrWithoutBadgeAndLongName() {
        val plain = TestApps.app("plain", io.github.poudigne.twinstall.catalog.Category.GAME, name = "Short")
        val long = TestApps.app(
            "long", io.github.poudigne.twinstall.catalog.Category.GAME,
            name = "A rather long app name that wraps onto two lines",
            dualScreen = io.github.poudigne.twinstall.catalog.DualScreen.NATIVE,
        )
        compose.setContent {
            TwinstallTheme {
                Row(Modifier.width(300.dp)) {
                    AppCard(plain, onFocused = {}, onClick = {}, modifier = Modifier.width(140.dp))
                    AppCard(long, onFocused = {}, onClick = {}, modifier = Modifier.width(140.dp))
                }
            }
        }
        val plainHeight = compose.onNodeWithTag("card-plain").getUnclippedBoundsInRoot().height
        val longHeight = compose.onNodeWithTag("card-long").getUnclippedBoundsInRoot().height
        assertEquals(plainHeight, longHeight)
    }

    @Test
    fun detailsShowEverySectionAndOpenHomepage() {
        val opened = mutableListOf<String>()
        compose.setContent { TwinstallTheme { AppDetailsPane(pokedaisy, onOpenUrl = { opened += it }, controller = DetailsController()) } }

        compose.onNodeWithText("PokeDaisy").assertIsDisplayed()
        compose.onNodeWithText("Game · Built for two screens").assertIsDisplayed()
        compose.onNodeWithText("Description of PokeDaisy").assertIsDisplayed()
        compose.onNodeWithText("Checking the latest version…", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Setup").performScrollTo().assertIsDisplayed()
        // Markdown is rendered: the ** markers are gone.
        // The renderer parses Markdown off the main thread, which Compose's idling doesn't track.
        compose.waitUntil(timeoutMillis = 5_000) {
            compose.onAllNodesWithText("Supply your own ROM of PokeDaisy.", substring = true, useUnmergedTree = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("#pokemon").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Website · pokedaisy.com").performScrollTo().assertIsDisplayed()

        compose.onNodeWithTag("homepage-pokedaisy").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(listOf("https://example.com/pokedaisy"), opened) }
    }

    @Test
    fun sourceLabels() {
        assertEquals(SourceLabel(SourceLabel.Kind.GITHUB, "owner/app"), sourceLabel(AppSource.GitHub("owner/app", "x", false)))
        assertEquals(
            SourceLabel(SourceLabel.Kind.WEBSITE, "pokedaisy.com"),
            sourceLabel(AppSource.Html("https://www.pokedaisy.com/releases/latest", "a", "(a)")),
        )
        assertEquals(SourceLabel(SourceLabel.Kind.WEBSITE, "dl.example.org"), sourceLabel(AppSource.Html("https://dl.example.org/x", "a", "(a)")))
        assertEquals(SourceLabel(SourceLabel.Kind.WEBSITE, "nexusmods.com"), sourceLabel(AppSource.Page("https://www.nexusmods.com/m/1")))
    }

    @Test
    fun downloadPageDetailsShowTheHostAndGetItButton() {
        val mod = TestApps.app("stardual", io.github.poudigne.twinstall.catalog.Category.MOD, "Stardual Valley",
            source = AppSource.Page("https://www.nexusmods.com/stardewvalley/mods/55498")).copy(packageName = "")
        var clicked = 0
        compose.setContent {
            TwinstallTheme {
                AppDetailsPane(
                    mod, onOpenUrl = {}, controller = DetailsController(),
                    action = io.github.poudigne.twinstall.apps.PrimaryAction.GET_FROM_PAGE,
                    onAction = { clicked++ },
                )
            }
        }
        compose.onNodeWithText("Download from nexusmods.com", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Checking the latest version…", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithText("Get it on nexusmods.com", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("action-stardual").performClick()
        compose.runOnIdle { assertEquals(1, clicked) }
        assertEquals(R.string.action_get, actionLabel(io.github.poudigne.twinstall.apps.PrimaryAction.GET_FROM_PAGE))
    }

    @Test
    fun cardShowsQueuedThenPercentageInPlaceOfTheBadge() {
        var download by androidx.compose.runtime.mutableStateOf<io.github.poudigne.twinstall.install.DownloadState?>(
            io.github.poudigne.twinstall.install.DownloadState.Queued,
        )
        compose.setContent { TwinstallTheme { AppCard(melonds, onFocused = {}, onClick = {}, download = download) } }
        compose.onNodeWithText("Queued", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Opt. 2 screens", useUnmergedTree = true).assertDoesNotExist()

        compose.runOnIdle { download = io.github.poudigne.twinstall.install.DownloadState.Downloading(42) }
        compose.onNodeWithText("42 %", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("card-progress-melonds", useUnmergedTree = true).assertExists()

        compose.runOnIdle { download = null }
        compose.onNodeWithText("Opt. 2 screens", useUnmergedTree = true).assertExists()
    }

    @Test
    fun detailsShowProgressAndCancel() {
        compose.setContent {
            TwinstallTheme {
                AppDetailsPane(
                    melonds, onOpenUrl = {}, controller = DetailsController(),
                    action = io.github.poudigne.twinstall.apps.PrimaryAction.CANCEL,
                    download = io.github.poudigne.twinstall.install.DownloadState.Downloading(42),
                )
            }
        }
        compose.onNodeWithText("Cancel", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("42 %", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("progress-melonds", useUnmergedTree = true).assertExists()
    }

    @Test
    fun installedCardsShowTheMarkAndKeepTheirHeight() {
        // The mark sits beside the dual-screen chip.
        run {
            compose.setContent {
                TwinstallTheme {
                    Row {
                        AppCard(melonds, onFocused = {}, onClick = {}, installed = true, modifier = Modifier.width(150.dp))
                        AppCard(pokedaisy, onFocused = {}, onClick = {}, installed = false, modifier = Modifier.width(150.dp))
                    }
                }
            }
            compose.onNodeWithTag("installed-melonds", useUnmergedTree = true).assertExists()
            compose.onNodeWithTag("installed-pokedaisy", useUnmergedTree = true).assertDoesNotExist()
            assertEquals(
                compose.onNodeWithTag("card-melonds").getUnclippedBoundsInRoot().height,
                compose.onNodeWithTag("card-pokedaisy").getUnclippedBoundsInRoot().height,
            )
        }
    }

    @Test
    fun updateMarkReplacesTheInstalledMark() {
        compose.setContent {
            TwinstallTheme {
                Row {
                    AppCard(melonds, onFocused = {}, onClick = {}, installed = true, hasUpdate = true, modifier = Modifier.width(150.dp))
                    AppCard(pokedaisy, onFocused = {}, onClick = {}, installed = true, modifier = Modifier.width(150.dp))
                }
            }
        }
        compose.onNodeWithTag("update-melonds", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("installed-melonds", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("installed-pokedaisy", useUnmergedTree = true).assertExists()
        assertEquals(
            compose.onNodeWithTag("card-melonds").getUnclippedBoundsInRoot().height,
            compose.onNodeWithTag("card-pokedaisy").getUnclippedBoundsInRoot().height,
        )
    }
}
