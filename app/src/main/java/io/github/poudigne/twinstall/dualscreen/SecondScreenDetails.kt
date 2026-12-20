package io.github.poudigne.twinstall.dualscreen

import android.app.Presentation
import android.os.Bundle
import android.view.Display
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import io.github.poudigne.twinstall.R
import io.github.poudigne.twinstall.catalog.CatalogApp
import io.github.poudigne.twinstall.ui.browse.AppDetailsPane
import io.github.poudigne.twinstall.ui.browse.BrowseUiState
import io.github.poudigne.twinstall.ui.browse.menuActions

/**
 * What the second display shows (dual-screen spec): the selected app's details with their
 * controls footer, or a message matching the top screen's state.
 */
@Composable
fun SecondScreenDetails(
    state: BrowseUiState,
    secondScreen: SecondScreen,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
    onPrimaryAction: (CatalogApp) -> Unit = {},
    onMore: ((CatalogApp) -> Unit)? = null,
) {
    Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(
            Modifier
                .fillMaxSize()
                .testTag("second-screen"),
            contentAlignment = Alignment.Center,
        ) {
            val app = state.selectedApp
            when {
                state.phase == BrowseUiState.Phase.LOADING -> CircularProgressIndicator()
                state.phase == BrowseUiState.Phase.NO_CATALOG -> Message(stringResource(R.string.catalog_status_unavailable))
                app == null -> Message(
                    if (state.query.isNotBlank()) stringResource(R.string.search_no_results, state.query) else stringResource(R.string.category_empty),
                )
                else -> AppDetailsPane(
                    app = app,
                    onOpenUrl = onOpenUrl,
                    controller = secondScreen.details,
                    release = state.releases[app.id],
                    action = state.actionFor(app),
                    download = state.downloads[app.id],
                    onAction = { onPrimaryAction(app) },
                    onMore = onMore?.let { open -> { open(app) } }?.takeIf { menuActions(app, state).isNotEmpty() },
                    screenshotHeight = 220.dp,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
private fun Message(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, modifier = Modifier.padding(32.dp))
}

/**
 * Hosts Compose on the second display with the activity's lifecycle, view-model and saved-state
 * owners. The window is never focusable: the device spike showed that otherwise one tap on the
 * bottom screen moves key focus there and the controller stops driving the grid. Touch still works.
 * FLAG_ALT_FOCUSABLE_IM (with NOT_FOCUSABLE) lets the window be the input method's layering target
 * without taking focus: the Duo shows the keyboard on the bottom screen, and without this flag
 * the keyboard is stacked under this window and the search field looks like it has no keyboard.
 */
class DetailsPresentation(
    private val activity: ComponentActivity,
    display: Display,
    private val content: @Composable () -> Unit,
) : Presentation(activity, display) {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window?.addFlags(
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM,
        )
        setContentView(
            ComposeView(context).apply {
                setViewTreeLifecycleOwner(activity)
                setViewTreeViewModelStoreOwner(activity)
                setViewTreeSavedStateRegistryOwner(activity)
                setContent { content() }
            },
        )
    }
}
