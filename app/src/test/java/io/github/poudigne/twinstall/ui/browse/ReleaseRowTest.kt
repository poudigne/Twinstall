package io.github.poudigne.twinstall.ui.browse

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import io.github.poudigne.twinstall.release.ReleaseInfo
import io.github.poudigne.twinstall.release.Resolution
import io.github.poudigne.twinstall.release.ResolutionError
import io.github.poudigne.twinstall.ui.theme.TwinstallTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ReleaseRowTest {
    @get:Rule
    val compose = createComposeRule()

    private val app = TestApps.apps[1] // melonDS, GitHub source owner/melonds

    @Test
    fun summaryHasVersionDateAndSize() {
        val r = Resolution("v1.0.6", "u", sizeBytes = 11_770_954, publishedAt = Instant.parse("2026-12-06T10:00:00Z"))
        assertEquals("v1.0.6 · Dec 6 · 12 MB", releaseSummary(r, ZoneOffset.UTC, LocalDate.of(2026, 12, 11), Locale.US))
        assertEquals("v1.0.6 · Dec 6, 2026 · 12 MB", releaseSummary(r, ZoneOffset.UTC, LocalDate.of(2027, 1, 2), Locale.US))
        assertEquals("1.7.0", releaseSummary(Resolution("1.7.0", "u")))
        assertEquals("45 MB", formatSize(45_123_456))
        assertEquals("4.2 MB", formatSize(4_200_000))
        assertEquals("850 KB", formatSize(850_000))
    }

    private fun show(release: ReleaseInfo?) = compose.setContent {
        TwinstallTheme { AppDetailsPane(app, onOpenUrl = {}, controller = DetailsController(), release = release) }
    }

    @Test
    fun resolvedReleaseIsShownInTheDetails() {
        show(ReleaseInfo.Resolved(Resolution("v1.0.6", "u", sizeBytes = 45_000_000)))
        compose.onNodeWithText("Latest: v1.0.6 · 45 MB", useUnmergedTree = true).assertExists()
    }

    @Test
    fun checkingWhileLoading() {
        show(ReleaseInfo.Loading)
        compose.onNodeWithText("Checking the latest version…", useUnmergedTree = true).assertExists()
    }

    @Test
    fun everyErrorIsExplained() {
        val cases = listOf(
            ResolutionError.Offline to "No internet connection. Connect to check the latest version.",
            ResolutionError.Unreachable(502) to "Couldn’t reach owner/melonds. Try again later.",
            ResolutionError.RateLimited(null) to "GitHub limits how often Twinstall can check. Try again in a few minutes.",
            ResolutionError.NoMatchingApk to "No installable APK was found in this app’s releases.",
            ResolutionError.PageChanged to "The download page changed and no longer links to an APK. The catalog entry needs an update.",
        )
        var current by androidx.compose.runtime.mutableStateOf<ReleaseInfo?>(null)
        compose.setContent {
            TwinstallTheme { AppDetailsPane(app, onOpenUrl = {}, controller = DetailsController(), release = current) }
        }
        for ((error, text) in cases) {
            compose.runOnIdle { current = ReleaseInfo.Failed(error) }
            compose.onNodeWithText(text, useUnmergedTree = true).assertExists()
        }
        compose.runOnIdle { current = ReleaseInfo.Failed(ResolutionError.RateLimited(Instant.parse("2026-12-11T15:00:00Z"))) }
        compose.onNodeWithTag("release-melonds", useUnmergedTree = true).assertExists()
    }
}
