package io.github.poudigne.twinstall.ui.browse

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mikepenz.markdown.m3.Markdown
import io.github.poudigne.twinstall.R
import io.github.poudigne.twinstall.catalog.AppSource
import io.github.poudigne.twinstall.catalog.CatalogApp
import io.github.poudigne.twinstall.catalog.Category
import io.github.poudigne.twinstall.catalog.DualScreen
import io.github.poudigne.twinstall.release.ReleaseInfo
import java.net.URI

/** Where an app is installed from, for the details' "Installed from" line. */
data class SourceLabel(val kind: Kind, val value: String) {
    enum class Kind { GITHUB, WEBSITE }
}

fun sourceLabel(source: AppSource): SourceLabel = when (source) {
    is AppSource.GitHub -> SourceLabel(SourceLabel.Kind.GITHUB, source.repo)
    is AppSource.Html -> SourceLabel(
        SourceLabel.Kind.WEBSITE,
        runCatching { URI(source.url).host }.getOrNull()?.removePrefix("www.") ?: source.url,
    )
}

/**
 * Everything about one app; rendered beside the grid, as a full-screen page, or on the second
 * screen, with the details controls in a footer pinned under the scrolling content.
 *
 * [controller] holds the scroll and screenshot position, so the browser's details controls
 * (right stick, L2/R2, X) drive it from the top window without moving focus. Only as a
 * full-screen page ([pageMode]) is anything focusable: there the D-pad scrolls through the
 * outlined sections, starting at [firstFocus]. Beside the grid or on the second screen the pane
 * never takes focus, so the D-pad stays on the grid.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppDetailsPane(
    app: CatalogApp,
    onOpenUrl: (String) -> Unit,
    controller: DetailsController,
    modifier: Modifier = Modifier,
    release: ReleaseInfo? = null,
    pageMode: Boolean = false,
    firstFocus: FocusRequester = remember { FocusRequester() },
    screenshotHeight: Dp = 160.dp,
) {
    // A new app starts at the top of its details, on its first screenshot.
    val state = controller.stateFor(app)
    Column(modifier.fillMaxWidth().testTag("details-${app.id}")) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(state.scroll)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FocusableSection(pageMode, Modifier.focusRequester(firstFocus)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIcon(app, size = 72.dp)
                    Column(Modifier.padding(start = 16.dp)) {
                        Text(app.name, style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "${stringResource(categoryLabel(app.category))} · ${stringResource(dualScreenLabel(app.dualScreen))}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                        ReleaseRow(app, release, Modifier.padding(top = 4.dp))
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(app.description, style = MaterialTheme.typography.bodyLarge)
            }

            ScreenshotStrip(
                appId = app.id,
                urls = app.screenshots,
                pager = state.screenshots,
                height = screenshotHeight,
            )

            FocusableSection(pageMode) {
                SectionTitle(stringResource(R.string.details_setup))
                Markdown(content = app.setup, modifier = Modifier.testTag("setup-${app.id}"))
            }

            FocusableSection(pageMode) {
                if (app.tags.isNotEmpty()) {
                    SectionTitle(stringResource(R.string.details_tags))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        app.tags.forEach { tag ->
                            Text(
                                "#$tag",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                SectionTitle(stringResource(R.string.details_source))
                val source = sourceLabel(app.source)
                Text(
                    stringResource(
                        if (source.kind == SourceLabel.Kind.GITHUB) R.string.details_source_github else R.string.details_source_website,
                        source.value,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            var buttonFocused by remember { mutableStateOf(false) }
            Button(
                onClick = { onOpenUrl(app.homepage) },
                // Material buttons barely change when focused: add the app's focus border.
                border = if (buttonFocused) BorderStroke(3.dp, MaterialTheme.colorScheme.secondary) else null,
                modifier = Modifier
                    .testTag("homepage-${app.id}")
                    .onFocusChanged { buttonFocused = it.isFocused }
                    // Focusable only on the full-screen page; elsewhere X opens the homepage.
                    .focusProperties { canFocus = pageMode }
                    .onPreviewKeyEvent {
                        if (it.key != Key.ButtonA) return@onPreviewKeyEvent false
                        if (it.type == KeyEventType.KeyUp) onOpenUrl(app.homepage)
                        true
                    },
            ) {
                Text(stringResource(R.string.details_open_homepage))
            }
        }
        DetailsControlsFooter(screenshotsEnabled = app.screenshots.size >= 2, showBack = pageMode)
    }
}

/** A block of text that can hold focus on the full-screen page, so the D-pad scrolls it; focus is outlined. */
@Composable
private fun FocusableSection(focusable: Boolean, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .border(2.dp, if (focused) MaterialTheme.colorScheme.secondary else Color.Transparent, shape)
            .onFocusChanged { focused = it.isFocused }
            .focusable(enabled = focusable)
            .padding(10.dp),
        content = content,
    )
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
    Spacer(Modifier.height(4.dp))
}

fun categoryLabel(category: Category): Int = when (category) {
    Category.GAME -> R.string.category_game
    Category.EMULATOR -> R.string.category_emulator
    Category.APP -> R.string.category_app
    Category.TOOL -> R.string.category_tool
}

fun dualScreenLabel(dualScreen: DualScreen): Int = when (dualScreen) {
    DualScreen.NATIVE -> R.string.dual_screen_native
    DualScreen.OPTIONAL -> R.string.dual_screen_optional
    DualScreen.NONE -> R.string.dual_screen_none
}
