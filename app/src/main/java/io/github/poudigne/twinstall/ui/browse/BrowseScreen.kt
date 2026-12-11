package io.github.poudigne.twinstall.ui.browse

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.poudigne.twinstall.R
import io.github.poudigne.twinstall.catalog.CatalogApp
import io.github.poudigne.twinstall.dualscreen.DetailsAction
import io.github.poudigne.twinstall.dualscreen.SecondScreen
import io.github.poudigne.twinstall.dualscreen.detailsModeAction
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlinx.coroutines.launch

/** Width from which the grid and the details are shown side by side (the Duo's top screen is ~834 dp). */
val TwoPaneMinWidth = 600.dp

/** What the browser can ask for; implemented by [BrowseViewModel] (and fakes in tests). */
interface BrowseActions {
    fun selectCategory(category: BrowseCategory)
    fun nextCategory()
    fun previousCategory()
    fun openSearch()
    fun setQuery(query: String)
    fun closeSearch()
    fun select(appId: String)
    fun openUrl(url: String)
}

/**
 * The catalog browser (catalog-browsing spec). Controller mapping: D-pad moves, A enters the
 * details, B (Back) leaves search/details or exits, L1/R1 switch category, Y opens search.
 *
 * With a [secondScreen] (dual-screen spec) the details live on the second display: the grid
 * spans the full width and A turns on details mode, where the D-pad scrolls and pages the
 * second display and A opens the homepage.
 */
@Composable
fun BrowseScreen(
    state: BrowseUiState,
    versionName: String?,
    actions: BrowseActions,
    modifier: Modifier = Modifier,
    secondScreen: SecondScreen? = null,
) {
    val cardFocus = remember { mutableStateMapOf<String, FocusRequester>() }
    fun cardRequester(id: String) = cardFocus.getOrPut(id) { FocusRequester() }
    val detailsFocus = remember { FocusRequester() }
    val searchFocus = remember { FocusRequester() }
    val tabsFocus = remember { FocusRequester() }
    val gridState = rememberLazyGridState()

    var lastFocusedId by rememberSaveable { mutableStateOf<String?>(null) }
    var detailsOpen by rememberSaveable { mutableStateOf(false) } // one-pane details page
    var detailsHaveFocus by remember { mutableStateOf(false) } // two-pane details pane

    val scope = rememberCoroutineScope()
    val currentState by rememberUpdatedState(state)

    /**
     * Focuses card [id] (or the first visible card). Lazy grid items are only attached after
     * layout, so this retries once per frame before falling back to the tabs.
     */
    suspend fun awaitFocusCard(id: String?) {
        repeat(FOCUS_RETRY_FRAMES) {
            val visible = currentState.visibleApps
            val index = visible.indexOfFirst { it.id == id }.takeIf { it >= 0 } ?: 0
            val target = visible.getOrNull(index)?.id ?: return@repeat
            // The card must be composed to take focus: bring it into view first (the grid may
            // have kept its scroll anchored on a card that moved, e.g. after a search).
            if (gridState.layoutInfo.visibleItemsInfo.none { it.key == target }) {
                runCatching { gridState.scrollToItem(index) }
            }
            if (cardFocus[target]?.requestFocusSafely() == true) return
            withFrameNanos { }
        }
        tabsFocus.requestFocusSafely()
    }

    fun focusCard(id: String?) {
        scope.launch { awaitFocusCard(id) }
    }

    fun focusDetails() {
        scope.launch { detailsFocus.awaitFocus() }
    }

    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .onPreviewKeyEvent { event ->
                    val action: (() -> Unit) = when (event.key) {
                        Key.ButtonL1 -> actions::previousCategory
                        Key.ButtonR1 -> actions::nextCategory
                        Key.ButtonY -> actions::openSearch
                        else -> {
                            // Details mode: the D-pad and A drive the second display; grid focus stays put.
                            val detailsAction = detailsModeAction(event.key)
                            if (secondScreen?.detailsMode != true || detailsAction == null) return@onPreviewKeyEvent false
                            if (event.type == KeyEventType.KeyDown) {
                                scope.launch { performDetailsAction(detailsAction, secondScreen, currentState, actions) }
                            }
                            return@onPreviewKeyEvent true
                        }
                    }
                    // Act on key-up so a held button doesn't repeat; swallow both halves.
                    // L1, R1 and Y also leave details mode.
                    if (event.type == KeyEventType.KeyUp) {
                        secondScreen?.detailsMode = false
                        action()
                    }
                    true
                },
        ) {
            val dualScreen = secondScreen != null
            val wide = maxWidth >= TwoPaneMinWidth
            val twoPane = wide && !dualScreen
            val selected = state.selectedApp

            Column(Modifier.fillMaxSize()) {
                val hint = when {
                    secondScreen?.detailsMode == true -> stringResource(R.string.hint_details_mode)
                    dualScreen -> stringResource(R.string.hint_second_screen)
                    else -> stringResource(R.string.controls_hint)
                }
                Header(state, versionName, statusBesideTitle = wide, hint = hint, hintHighlighted = secondScreen?.detailsMode == true)
                CategoryTabs(state.category, actions::selectCategory, Modifier.focusRequester(tabsFocus))
                if (state.searchOpen) {
                    SearchField(
                        query = state.query,
                        onQueryChange = actions::setQuery,
                        onDone = { focusCard(null) },
                        onClose = actions::closeSearch,
                        modifier = Modifier.focusRequester(searchFocus),
                    )
                }

                when (state.phase) {
                    BrowseUiState.Phase.LOADING -> CenterMessage(stringResource(R.string.catalog_status_loading), loading = true)
                    BrowseUiState.Phase.NO_CATALOG -> CenterMessage(stringResource(R.string.catalog_status_unavailable))
                    BrowseUiState.Phase.READY -> when {
                        dualScreen -> AppGrid(
                            state = state,
                            gridState = gridState,
                            cardRequester = ::cardRequester,
                            onCardFocused = { id -> lastFocusedId = id; actions.select(id) },
                            onCardClick = { id ->
                                actions.select(id)
                                lastFocusedId = id
                                secondScreen?.detailsMode = true
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                        !twoPane && detailsOpen && selected != null ->
                            AppDetailsPane(selected, actions::openUrl, Modifier.fillMaxSize(), firstFocus = detailsFocus)
                        twoPane -> Row(Modifier.fillMaxSize()) {
                            AppGrid(
                                state = state,
                                gridState = gridState,
                                cardRequester = ::cardRequester,
                                onCardFocused = { id -> lastFocusedId = id; actions.select(id) },
                                onCardClick = { id -> actions.select(id); focusDetails() },
                                modifier = Modifier.weight(0.58f).fillMaxHeight(),
                            )
                            VerticalDivider()
                            Box(
                                Modifier
                                    .weight(0.42f)
                                    .fillMaxHeight()
                                    .onFocusChanged { detailsHaveFocus = it.hasFocus },
                            ) {
                                if (selected != null) {
                                    AppDetailsPane(selected, actions::openUrl, Modifier.fillMaxSize(), firstFocus = detailsFocus)
                                }
                            }
                        }
                        else -> AppGrid(
                            state = state,
                            gridState = gridState,
                            cardRequester = ::cardRequester,
                            onCardFocused = { id -> lastFocusedId = id; actions.select(id) },
                            onCardClick = { id -> actions.select(id); lastFocusedId = id; detailsOpen = true },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }

            // Back layers, innermost last (the last enabled handler wins). With none enabled,
            // Back reaches the system and the app exits.
            BackHandler(enabled = !twoPane && !dualScreen && detailsOpen) { detailsOpen = false }
            BackHandler(enabled = twoPane && detailsHaveFocus) { focusCard(lastFocusedId) }
            BackHandler(enabled = state.searchOpen) { actions.closeSearch() }
            BackHandler(enabled = secondScreen?.detailsMode == true) { secondScreen?.detailsMode = false }

            // The second display came or went: keep the same app focused in the new layout.
            var layoutSeen by remember { mutableStateOf(false) }
            LaunchedEffect(dualScreen) {
                if (layoutSeen) {
                    detailsOpen = false
                    awaitFocusCard(lastFocusedId)
                }
                layoutSeen = true
            }

            // Focus the details when the one-pane page opens, and the card again when it closes.
            LaunchedEffect(detailsOpen) {
                if (detailsOpen) detailsFocus.awaitFocus() else awaitFocusCard(lastFocusedId)
            }
            // Open: focus the field. Closed (after being open): back to the first card, once the
            // grid shows the unfiltered apps again.
            var searchWasOpen by remember { mutableStateOf(false) }
            LaunchedEffect(state.searchOpen) {
                if (state.searchOpen) {
                    searchWasOpen = true
                    searchFocus.awaitFocus()
                } else if (searchWasOpen) {
                    searchWasOpen = false
                    awaitFocusCard(null)
                }
            }
            // First card at launch and after a category change (not while typing a query).
            LaunchedEffect(state.phase, state.category) {
                if (state.phase == BrowseUiState.Phase.READY && !state.searchOpen) {
                    gridState.scrollToItem(0)
                    lastFocusedId = null
                    awaitFocusCard(null)
                }
            }
        }
    }
}

@Composable
private fun AppGrid(
    state: BrowseUiState,
    gridState: LazyGridState,
    cardRequester: (String) -> FocusRequester,
    onCardFocused: (String) -> Unit,
    onCardClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.visibleApps.isEmpty()) {
        Box(modifier, contentAlignment = Alignment.Center) {
            Text(
                if (state.query.isNotBlank()) stringResource(R.string.search_no_results, state.query) else stringResource(R.string.category_empty),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(24.dp),
            )
        }
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(132.dp),
        state = gridState,
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.testTag("grid"),
    ) {
        items(state.visibleApps, key = CatalogApp::id) { app ->
            AppCard(
                app = app,
                onFocused = { onCardFocused(app.id) },
                onClick = { onCardClick(app.id) },
                modifier = Modifier.focusRequester(cardRequester(app.id)),
            )
        }
    }
}

@Composable
private fun Header(state: BrowseUiState, versionName: String?, statusBesideTitle: Boolean, hint: String, hintHighlighted: Boolean) {
    val status = catalogStatusText(catalogStatusLine(state.catalogState))
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.width(10.dp))
        Text(
            versionLabel(versionName),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
        )
        if (statusBesideTitle) {
            Spacer(Modifier.weight(1f))
            StatusText(status, Modifier.padding(start = 16.dp))
        }
    }
    // Narrow screens: the status gets its own line instead of colliding with the version.
    if (!statusBesideTitle) StatusText(status, Modifier.padding(horizontal = 20.dp))
    Text(
        hint,
        style = if (hintHighlighted) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelSmall,
        color = if (hintHighlighted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f),
        modifier = Modifier.padding(horizontal = 20.dp).testTag("controls-hint"),
    )
}

/** One details-mode action on the second display (dual-screen spec, "Details mode"). */
private suspend fun performDetailsAction(action: DetailsAction, secondScreen: SecondScreen, state: BrowseUiState, actions: BrowseActions) {
    val app = state.selectedApp ?: return
    val details = secondScreen.details.stateFor(app)
    when (action) {
        DetailsAction.SCROLL_UP -> details.scroll.animateScrollBy(-secondScreen.scrollStepPx)
        DetailsAction.SCROLL_DOWN -> details.scroll.animateScrollBy(secondScreen.scrollStepPx)
        DetailsAction.PREVIOUS_SCREENSHOT ->
            if (details.screenshots.currentPage > 0) details.screenshots.animateScrollToPage(details.screenshots.currentPage - 1)
        DetailsAction.NEXT_SCREENSHOT ->
            if (details.screenshots.currentPage < details.screenshots.pageCount - 1) {
                details.screenshots.animateScrollToPage(details.screenshots.currentPage + 1)
            }
        DetailsAction.OPEN_HOMEPAGE -> actions.openUrl(app.homepage)
    }
}

/** The catalog status line: plain text, never focusable (catalog-sync spec). */
@Composable
private fun StatusText(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.testTag("catalog-status"),
    )
}

@Composable
private fun CategoryTabs(selected: BrowseCategory, onSelect: (BrowseCategory) -> Unit, modifier: Modifier = Modifier) {
    PrimaryScrollableTabRow(
        selectedTabIndex = selected.ordinal,
        edgePadding = 12.dp,
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier,
    ) {
        BrowseCategory.entries.forEach { category ->
            Tab(
                selected = category == selected,
                onClick = { onSelect(category) },
                text = { Text(stringResource(categoryTabLabel(category))) },
                modifier = Modifier.testTag("tab-${category.name}"),
            )
        }
    }
}

@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onDone: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        placeholder = { Text(stringResource(R.string.search_hint)) },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            // While the text field has focus, gamepad B is consumed before it can fall back to
            // Back, so map it here.
            .onPreviewKeyEvent {
                if (it.key != Key.ButtonB) return@onPreviewKeyEvent false
                if (it.type == KeyEventType.KeyUp) onClose()
                true
            }
            .testTag("search-field"),
    )
}

@Composable
private fun CenterMessage(text: String, loading: Boolean = false) {
    Column(
        Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (loading) {
            CircularProgressIndicator()
            Spacer(Modifier.height(16.dp))
        }
        Text(
            text,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(24.dp).testTag("center-message"),
        )
    }
}

@Composable
private fun catalogStatusText(status: CatalogStatusLine): String {
    if (status.kind == CatalogStatusLine.Kind.LOADING && status.date == null) return stringResource(R.string.catalog_status_loading)
    if (status.kind == CatalogStatusLine.Kind.UNAVAILABLE) return stringResource(R.string.catalog_status_unavailable)
    val count = pluralStringResource(R.plurals.catalog_app_count, status.appCount, status.appCount)
    val date = status.date?.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)).orEmpty()
    val res = when (status.kind) {
        CatalogStatusLine.Kind.OFFLINE_SAVED -> R.string.catalog_status_offline_saved
        CatalogStatusLine.Kind.OFFLINE_BUNDLED -> R.string.catalog_status_offline_bundled
        CatalogStatusLine.Kind.UPDATE_FAILED -> R.string.catalog_status_update_failed
        CatalogStatusLine.Kind.NEEDS_APP_UPDATE -> R.string.catalog_status_needs_app_update
        // LOADING with a local copy shows that copy until the refresh answers.
        else -> R.string.catalog_status_live
    }
    return stringResource(res, count, date)
}

private fun categoryTabLabel(category: BrowseCategory): Int = when (category) {
    BrowseCategory.ALL -> R.string.category_all
    BrowseCategory.GAMES -> R.string.category_games
    BrowseCategory.EMULATORS -> R.string.category_emulators
    BrowseCategory.APPS -> R.string.category_apps
    BrowseCategory.TOOLS -> R.string.category_tools
}

/** Frames to wait for a focus target to be attached (about half a second at 60 Hz). */
private const val FOCUS_RETRY_FRAMES = 30

/** Requests focus, retrying once per frame until the target is attached. */
internal suspend fun FocusRequester.awaitFocus(): Boolean {
    repeat(FOCUS_RETRY_FRAMES) {
        if (requestFocusSafely()) return true
        withFrameNanos { }
    }
    return false
}

/** Requests focus, returning false instead of throwing when the target isn't composed yet. */
internal fun FocusRequester.requestFocusSafely(): Boolean =
    try {
        requestFocus()
        true
    } catch (e: IllegalStateException) {
        false
    }
