package io.github.poudigne.twinstall.ui.browse

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.github.poudigne.twinstall.catalog.CatalogApp
import kotlinx.coroutines.launch

/** Scroll and screenshot position of one app's details. Replaced whenever the app changes. */
class DetailsState(val appId: String, screenshotCount: Int) {
    val scroll = ScrollState(0)
    val screenshots = PagerState(currentPage = 0, pageCount = { screenshotCount })
}

/**
 * Holds the [DetailsState] of the details shown in one place (a pane, or the second screen), so
 * code outside that composition (the top screen's details mode) can scroll and page it. Not
 * observable on purpose: it's read when building the pane and when handling keys.
 */
class DetailsController {
    var current: DetailsState? = null
        private set

    /** The state for [app]: kept while the app is the same, reset (top, first screenshot) otherwise. */
    fun stateFor(app: CatalogApp): DetailsState =
        current?.takeIf { it.appId == app.id } ?: DetailsState(app.id, app.screenshots.size).also { current = it }
}

/**
 * The app's screenshots, one per page, with a "2 / 5" indicator. When [keyboardPaging] is set the
 * strip can take focus (outlined) and D-pad left/right page through it, letting focus leave
 * sideways at either end.
 */
@Composable
fun ScreenshotStrip(
    appId: String,
    urls: List<String>,
    pager: PagerState,
    height: Dp,
    keyboardPaging: Boolean,
    modifier: Modifier = Modifier,
) {
    if (urls.isEmpty()) return
    val scope = rememberCoroutineScope()
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("screenshots-$appId")
            .border(2.dp, if (focused) MaterialTheme.colorScheme.secondary else Color.Transparent, shape)
            .then(
                if (keyboardPaging) {
                    Modifier
                        .onPreviewKeyEvent {
                            val target = when (it.key) {
                                Key.DirectionRight -> pager.currentPage + 1
                                Key.DirectionLeft -> pager.currentPage - 1
                                else -> return@onPreviewKeyEvent false
                            }
                            if (target !in 0 until urls.size) return@onPreviewKeyEvent false
                            if (it.type == KeyEventType.KeyDown) scope.launch { pager.animateScrollToPage(target) }
                            true
                        }
                        .onFocusChanged { focused = it.isFocused }
                        .focusable()
                } else {
                    Modifier
                },
            )
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        HorizontalPager(
            state = pager,
            pageSpacing = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(height),
        ) { page ->
            Box(
                Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center,
            ) {
                AsyncImage(
                    model = urls[page],
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Text(
            "${pager.currentPage + 1} / ${urls.size}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
            modifier = Modifier.testTag("screenshot-position-$appId"),
        )
    }
}
