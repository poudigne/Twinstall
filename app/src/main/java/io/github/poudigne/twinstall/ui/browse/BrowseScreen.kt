package io.github.poudigne.twinstall.ui.browse

import androidx.activity.compose.BackHandler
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
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.poudigne.twinstall.R
import io.github.poudigne.twinstall.catalog.AppSource
import io.github.poudigne.twinstall.catalog.CatalogApp
import io.github.poudigne.twinstall.dualscreen.DetailsButton
import io.github.poudigne.twinstall.dualscreen.SecondScreen
import io.github.poudigne.twinstall.dualscreen.detailsButtonAction
import io.github.poudigne.twinstall.settings.SettingsActions
import io.github.poudigne.twinstall.settings.SettingsDialog
import io.github.poudigne.twinstall.settings.SettingsUiState
import io.github.poudigne.twinstall.settings.TwinstallMenuDialog
import io.github.poudigne.twinstall.selfupdate.SelfUpdate
import io.github.poudigne.twinstall.settings.AboutDialog
import io.github.poudigne.twinstall.settings.StartDialog
import io.github.poudigne.twinstall.settings.StartMenuState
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

    /** Runs [app]'s primary action: install, update, open or cancel (app-install spec). */
    fun runPrimaryAction(app: CatalogApp)

    /** Asks Android to uninstall [app]; Android confirms (app-menu spec). */
    fun uninstall(app: CatalogApp)

    /** Launches [app] as it is, even with an update available (app-menu spec, "Open"). */
    fun openApp(app: CatalogApp)

    /** Skips [app]'s latest release, or offers it again (app-tracking spec, "Skip this version"). */
    fun skipUpdate(app: CatalogApp, skip: Boolean)
}

/**
 * The catalog browser (catalog-browsing spec). Grid controls: D-pad moves, L1/R1 switch category,
 * Y opens search, B (Back) closes search or the details page and otherwise exits. A runs the
 * focused app's primary action (install, update, open, cancel) on wide layouts and on the details
 * page; on a narrow grid it opens the details page. Tapping a card only selects it.
 *
 * Details controls, modeless and the same in every layout (dual-screen spec): the right stick
 * scrolls the details, L2/R2 page screenshots and X opens the homepage, without moving grid focus.
 * With a [secondScreen] the details live on the second display and the grid spans the full width.
 */
@Composable
fun BrowseScreen(
    state: BrowseUiState,
    versionName: String?,
    actions: BrowseActions,
    modifier: Modifier = Modifier,
    secondScreen: SecondScreen? = null,
    rightStick: RightStickState = remember { RightStickState() },
    menu: AppMenuState = remember { AppMenuState() },
    settings: SettingsUiState? = null,
    settingsActions: SettingsActions? = null,
    // Start: the Twinstall menu, then Settings or About (app-settings and self-update specs).
    startMenu: StartMenuState = remember { StartMenuState() },
) {
    val cardFocus = remember { mutableStateMapOf<String, FocusRequester>() }
    fun cardRequester(id: String) = cardFocus.getOrPut(id) { FocusRequester() }
    val detailsFocus = remember { FocusRequester() }
    val searchFocus = remember { FocusRequester() }
    val tabsFocus = remember { FocusRequester() }
    val gridState = rememberLazyGridState()

    var lastFocusedId by rememberSaveable { mutableStateOf<String?>(null) }
    var detailsOpen by rememberSaveable { mutableStateOf(false) } // one-pane details page
    var gridFocused by remember { mutableStateOf(false) }

    // Where the shown details keep their scroll and screenshot position: the second display's, or
    // this screen's (side pane or page). The details controls act on it.
    val localDetails = remember { DetailsController() }
    val currentDetails by rememberUpdatedState(secondScreen?.details ?: localDetails)

    val scope = rememberCoroutineScope()
    val currentState by rememberUpdatedState(state)
    // The layout's width, for the key handler that sits outside BoxWithConstraints' scope.
    val maxWidthState = remember { mutableStateOf(0.dp) }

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
            if (cardFocus[target]?.requestFocusSafely() == true) {
                // Keep the details (beside, or on the second screen) on the card we focused, even
                // if another card briefly had focus while the layout changed.
                lastFocusedId = target
                actions.select(target)
                return
            }
            withFrameNanos { }
        }
        tabsFocus.requestFocusSafely()
    }

    fun focusCard(id: String?) {
        scope.launch { awaitFocusCard(id) }
    }

    // Right stick: scroll the shown details while the stick is tilted. The frame loop only runs
    // while tilted, so the UI can go idle otherwise.
    val maxScrollPxPerSecond = with(LocalDensity.current) { MAX_STICK_SCROLL.toPx() }
    // derivedStateOf: recompose only when the stick crosses the dead zone, not on every motion event.
    val stickTilted by remember(rightStick) { derivedStateOf { stickScrollFactor(rightStick.vertical) != 0f } }
    LaunchedEffect(stickTilted) {
        if (!stickTilted) return@LaunchedEffect
        var lastFrame = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastFrame != 0L) {
                    val app = currentState.selectedApp
                    val factor = stickScrollFactor(rightStick.vertical)
                    if (app != null && factor != 0f) {
                        val seconds = (now - lastFrame) / 1_000_000_000f
                        currentDetails.stateFor(app).scroll.dispatchRawDelta(factor * maxScrollPxPerSecond * seconds)
                    }
                }
                lastFrame = now
            }
        }
    }

    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .onPreviewKeyEvent { event ->
                    val pageShown = detailsOpen && secondScreen == null && maxWidthState.value < TwoPaneMinWidth
                    val action: (() -> Unit) = when (event.key) {
                        // A: the primary action of the app on a card (wide layouts) or on the page.
                        // On a narrow grid, A reaches the card and opens the page.
                        Key.ButtonA -> {
                            val wideGrid = gridFocused && (secondScreen != null || maxWidthState.value >= TwoPaneMinWidth)
                            if (!wideGrid && !pageShown) return@onPreviewKeyEvent false
                            val app = currentState.selectedApp ?: return@onPreviewKeyEvent true
                            ({ actions.runPrimaryAction(app) })
                        }
                        Key.ButtonStart -> {
                            if (settingsActions == null) return@onPreviewKeyEvent false
                            ({ startMenu.open = StartDialog.MENU })
                        }
                        // Select: the "More options" menu, when the selected app has extra actions.
                        Key.ButtonSelect -> {
                            val app = currentState.selectedApp
                            ({ if (app != null && menuActions(app, currentState).isNotEmpty()) menu.openFor = app.id })
                        }
                        Key.ButtonL1 -> actions::previousCategory
                        Key.ButtonR1 -> actions::nextCategory
                        Key.ButtonY -> actions::openSearch
                        else -> {
                            // Details controls (X, L2, R2): act on the shown details, never on focus.
                            val button = detailsButtonAction(event.key) ?: return@onPreviewKeyEvent false
                            val details = currentDetails
                            ({ scope.launch { performDetailsButton(button, details, currentState, actions) } })
                        }
                    }
                    // Act on key-up so a held button doesn't repeat; swallow both halves (this also
                    // stops an unhandled X from turning into Delete in the search field).
                    if (event.type == KeyEventType.KeyUp) action()
                    true
                },
        ) {
            maxWidthState.value = maxWidth
            val dualScreen = secondScreen != null
            val wide = maxWidth >= TwoPaneMinWidth
            val twoPane = wide && !dualScreen
            val selected = state.selectedApp

            Column(Modifier.fillMaxSize()) {
                Header(
                    state,
                    versionName,
                    statusBesideTitle = wide,
                    showDetailsButton = !wide && !dualScreen,
                    pageOpen = !twoPane && !dualScreen && detailsOpen,
                    showStartMenu = settingsActions != null,
                    selfUpdateAvailable = state.selfUpdate.updateAvailable,
                )
                CategoryTabs(state.category, actions::selectCategory, state.updateCount, Modifier.focusRequester(tabsFocus))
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
                    BrowseUiState.Phase.READY -> if (!twoPane && !dualScreen && detailsOpen && selected != null) {
                        AppDetailsPane(
                            app = selected,
                            onOpenUrl = actions::openUrl,
                            controller = localDetails,
                            modifier = Modifier.fillMaxSize(),
                            release = state.releases[selected.id],
                            action = state.actionFor(selected),
                            download = state.downloads[selected.id],
                            onAction = { actions.runPrimaryAction(selected) },
                            onMore = { menu.openFor = selected.id }.takeIf { menuActions(selected, state).isNotEmpty() },
                            pageMode = true,
                            firstFocus = detailsFocus,
                        )
                    } else {
                        // One grid at one place in the tree for every layout, so switching layouts
                        // (e.g. the second display appearing) keeps it and its focus.
                        Row(Modifier.fillMaxSize()) {
                            AppGrid(
                                state = state,
                                gridState = gridState,
                                cardRequester = ::cardRequester,
                                onCardFocused = { id -> lastFocusedId = id; actions.select(id) },
                                onCardClick = { id ->
                                    actions.select(id)
                                    lastFocusedId = id
                                    // Narrow screens open the details page. On wide layouts the
                                    // details are already shown; A was handled above as the
                                    // primary action, so this is a tap, which only selects.
                                    if (!twoPane && !dualScreen) detailsOpen = true
                                },
                                modifier = Modifier
                                    .weight(if (twoPane) 0.58f else 1f)
                                    .fillMaxHeight()
                                    .onFocusChanged { gridFocused = it.hasFocus },
                            )
                            if (twoPane) {
                                VerticalDivider()
                                Box(Modifier.weight(0.42f).fillMaxHeight()) {
                                    if (selected != null) {
                                        AppDetailsPane(
                                            selected,
                                            actions::openUrl,
                                            localDetails,
                                            Modifier.fillMaxSize(),
                                            release = state.releases[selected.id],
                                            action = state.actionFor(selected),
                                            download = state.downloads[selected.id],
                                            onAction = { actions.runPrimaryAction(selected) },
                                            onMore = { menu.openFor = selected.id }.takeIf { menuActions(selected, state).isNotEmpty() },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // The "More options" menu, over whichever layout is shown.
            val menuApp = state.catalogState.catalog?.apps?.firstOrNull { it.id == menu.openFor }
            if (menuApp != null) {
                val menuItems = menuActions(menuApp, state)
                AppMenuDialog(
                    app = menuApp,
                    actions = menuItems,
                    initialFocus = initialMenuAction(menuApp, state, menuItems),
                    onChoose = { action ->
                        menu.openFor = null
                        when (action) {
                            MenuAction.OPEN -> actions.openApp(menuApp)
                            MenuAction.SKIP_UPDATE -> actions.skipUpdate(menuApp, true)
                            MenuAction.UNSKIP_UPDATE -> actions.skipUpdate(menuApp, false)
                            MenuAction.OPEN_PAGE -> (menuApp.source as? AppSource.Page)?.let { actions.openUrl(it.url) }
                            MenuAction.UNINSTALL -> actions.uninstall(menuApp)
                        }
                    },
                    onDismiss = { menu.openFor = null },
                    latestTag = state.latestTag(menuApp),
                )
            }

            when (startMenu.open) {
                StartDialog.MENU -> TwinstallMenuDialog(
                    onSettings = { startMenu.open = StartDialog.SETTINGS },
                    onAbout = { startMenu.open = StartDialog.ABOUT },
                    onDismiss = { startMenu.open = null },
                    selfUpdateAvailable = state.selfUpdate.updateAvailable,
                )
                StartDialog.SETTINGS -> if (settings != null && settingsActions != null) {
                    SettingsDialog(settings, settingsActions, onDismiss = { startMenu.open = null })
                }
                StartDialog.ABOUT -> if (settingsActions != null) {
                    AboutDialog(state.selfUpdate, settingsActions, onDismiss = { startMenu.open = null })
                }
                null -> Unit
            }

            // Back layers, innermost last (the last enabled handler wins). With none enabled,
            // Back reaches the system and the app exits.
            BackHandler(enabled = !twoPane && !dualScreen && detailsOpen) { detailsOpen = false }
            BackHandler(enabled = state.searchOpen) { actions.closeSearch() }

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
            // The focused card left the grid (e.g. uninstalled from the Installed tab): focus the
            // first card instead of letting focus fall back to the tabs.
            val visibleIds = state.visibleApps.map { it.id }
            LaunchedEffect(visibleIds) {
                val focusedId = lastFocusedId
                if (focusedId != null && focusedId !in visibleIds && !state.searchOpen && !detailsOpen && visibleIds.isNotEmpty()) {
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
                when {
                    state.query.isNotBlank() -> stringResource(R.string.search_no_results, state.query)
                    state.category == BrowseCategory.INSTALLED -> stringResource(R.string.installed_empty)
                    else -> stringResource(R.string.category_empty)
                },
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
                download = state.downloads[app.id],
                installed = app.packageName in state.installed,
                hasUpdate = state.hasUpdate(app),
            )
        }
    }
}

@Composable
private fun Header(
    state: BrowseUiState,
    versionName: String?,
    statusBesideTitle: Boolean,
    showDetailsButton: Boolean,
    pageOpen: Boolean,
    showStartMenu: Boolean = false,
    selfUpdateAvailable: Boolean = false,
) {
    val selected = state.selectedApp
    val status = catalogStatusText(catalogStatusLine(state.catalogState))
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.app_title), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.width(10.dp))
        Text(
            versionLabel(versionName),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
        )
        // A newer Twinstall release: the cards' update mark beside the version (self-update spec,
        // "Update mark in the header"). An indicator only; Start → About updates.
        if (selfUpdateAvailable) {
            Spacer(Modifier.width(6.dp))
            UpdateMark(SelfUpdate.ID, diameter = 16.dp)
        }
        if (statusBesideTitle) {
            Spacer(Modifier.weight(1f))
            StatusText(status, Modifier.padding(start = 16.dp))
        }
    }
    // Narrow screens: the status gets its own line instead of colliding with the version.
    if (!statusBesideTitle) StatusText(status, Modifier.padding(horizontal = 20.dp))
    ControlsLegend(
        buildList {
            add(LegendItem(listOf("L1", "R1"), stringResource(R.string.legend_category)))
            add(LegendItem(listOf("Y"), stringResource(R.string.legend_search)))
            // A: the selected app's primary action, except on a narrow grid where it opens the page.
            if (showDetailsButton && !pageOpen) {
                add(LegendItem(listOf("A"), stringResource(R.string.legend_details)))
            } else if (selected != null) {
                val action = state.actionFor(selected)
                add(LegendItem(listOf("A"), stringResource(actionLabel(action)), enabled = action.runnable))
            }
            // Select: the "More options" menu, dimmed when the selected app has nothing to offer.
            if (selected != null) {
                add(LegendItem(listOf("Select"), stringResource(R.string.legend_more), enabled = menuActions(selected, state).isNotEmpty()))
            }
            if (showStartMenu) {
                add(LegendItem(listOf("Start"), stringResource(if (selfUpdateAvailable) R.string.legend_menu_update else R.string.legend_menu)))
            }
            // On the details page, B belongs to the page (its footer shows "B Back").
            if (!pageOpen) add(LegendItem(listOf("B"), stringResource(R.string.legend_exit)))
        },
        Modifier.padding(horizontal = 20.dp, vertical = 4.dp).testTag("controls-legend"),
    )
}

/** One details control (X, L2, R2) on the shown details (dual-screen spec, "Details controls"). */
private suspend fun performDetailsButton(button: DetailsButton, details: DetailsController, state: BrowseUiState, actions: BrowseActions) {
    val app = state.selectedApp ?: return
    val screenshots = details.stateFor(app).screenshots
    when (button) {
        DetailsButton.OPEN_HOMEPAGE -> actions.openUrl(app.homepage)
        DetailsButton.PREVIOUS_SCREENSHOT ->
            if (screenshots.currentPage > 0) screenshots.animateScrollToPage(screenshots.currentPage - 1)
        DetailsButton.NEXT_SCREENSHOT ->
            if (screenshots.currentPage < screenshots.pageCount - 1) screenshots.animateScrollToPage(screenshots.currentPage + 1)
    }
}

/** Right stick at full tilt scrolls about one and a half bottom screens per second. */
private val MAX_STICK_SCROLL = 720.dp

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
private fun CategoryTabs(selected: BrowseCategory, onSelect: (BrowseCategory) -> Unit, updateCount: Int, modifier: Modifier = Modifier) {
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
                text = {
                    val label = stringResource(categoryTabLabel(category))
                    // "Installed · 2": how many installed apps have an update.
                    Text(if (category == BrowseCategory.INSTALLED && updateCount > 0) "$label · $updateCount" else label)
                },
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
    BrowseCategory.INSTALLED -> R.string.category_installed
    BrowseCategory.GAMES -> R.string.category_games
    BrowseCategory.MODS -> R.string.category_mods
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
