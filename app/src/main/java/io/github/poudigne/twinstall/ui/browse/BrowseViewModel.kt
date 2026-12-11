package io.github.poudigne.twinstall.ui.browse

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.poudigne.twinstall.TwinstallApplication
import io.github.poudigne.twinstall.apps.InstalledApp
import io.github.poudigne.twinstall.apps.InstalledApps
import io.github.poudigne.twinstall.apps.PrimaryAction
import io.github.poudigne.twinstall.apps.primaryAction
import io.github.poudigne.twinstall.catalog.CatalogApp
import io.github.poudigne.twinstall.catalog.CatalogState
import io.github.poudigne.twinstall.catalog.CatalogSync
import io.github.poudigne.twinstall.install.DownloadState
import io.github.poudigne.twinstall.install.InstallManager
import io.github.poudigne.twinstall.release.ResolveResult
import io.github.poudigne.twinstall.release.ReleaseInfo
import io.github.poudigne.twinstall.release.ReleaseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.FlowPreview

data class BrowseUiState(
    val catalogState: CatalogState = CatalogState(),
    val category: BrowseCategory = BrowseCategory.ALL,
    val query: String = "",
    val searchOpen: Boolean = false,
    /** Apps of the selected category matching the query, in catalog order. */
    val visibleApps: List<CatalogApp> = emptyList(),
    /** The app whose details are shown: follows grid focus, or the first visible app. */
    val selectedApp: CatalogApp? = null,
    /** Latest release info per app id, for the apps resolved so far (release-resolution spec). */
    val releases: Map<String, ReleaseInfo> = emptyMap(),
    /** Installed catalog apps by package name (app-install spec). */
    val installed: Map<String, InstalledApp> = emptyMap(),
    /** Install jobs by app id: queued, downloading, installing or failed. */
    val downloads: Map<String, DownloadState> = emptyMap(),
) {
    val selectedRelease: ReleaseInfo? get() = selectedApp?.let { releases[it.id] }

    /** What A does for [app] right now. */
    fun actionFor(app: CatalogApp): PrimaryAction =
        primaryAction(installed[app.packageName], releases[app.id], downloads[app.id])

    enum class Phase { LOADING, NO_CATALOG, READY }

    val phase: Phase
        get() = when {
            catalogState.catalog != null -> Phase.READY
            catalogState.sync == CatalogSync.LOADING -> Phase.LOADING
            else -> Phase.NO_CATALOG
        }
}

/**
 * Browser state: the catalog from [catalogState] plus category, search and selection.
 * Refreshes the catalog once when created (once per launch). The selected app's latest release is
 * resolved through [releaseRepository] once the selection settles for [resolveDelayMs].
 */
@OptIn(FlowPreview::class)
class BrowseViewModel(
    catalogState: StateFlow<CatalogState>,
    private val releaseRepository: ReleaseRepository? = null,
    resolveDelayMs: Long = 300,
    private val installedApps: InstalledApps? = null,
    private val installManager: InstallManager? = null,
    downloads: StateFlow<Map<String, DownloadState>>? = installManager?.states,
    refresh: suspend () -> Unit,
) : ViewModel() {
    private val category = MutableStateFlow(BrowseCategory.ALL)
    private val query = MutableStateFlow("")
    private val searchOpen = MutableStateFlow(false)
    private val selectedId = MutableStateFlow<String?>(null)

    val uiState: StateFlow<BrowseUiState> =
        combine(catalogState, category, query, searchOpen, selectedId) { catalog, category, query, searchOpen, selectedId ->
            val visible = filterApps(catalog.catalog?.apps.orEmpty(), category, query)
            val selected = resolveSelection(selectedId, visible)
            BrowseUiState(
                catalogState = catalog,
                category = category,
                query = query,
                searchOpen = searchOpen,
                visibleApps = visible,
                selectedApp = visible.firstOrNull { it.id == selected },
            )
        }.combine(
            combine(
                releaseRepository?.releases ?: MutableStateFlow(emptyMap()),
                installedApps?.installed ?: MutableStateFlow(emptyMap()),
                downloads ?: MutableStateFlow(emptyMap()),
                ::Triple,
            ),
        ) { state, (releases, installed, jobs) ->
            state.copy(releases = releases, installed = installed, downloads = jobs)
        }.stateIn(viewModelScope, SharingStarted.Eagerly, BrowseUiState(catalogState = catalogState.value))

    init {
        viewModelScope.launch { refresh() }
        if (installedApps != null) {
            viewModelScope.launch {
                catalogState.map { state -> state.catalog?.apps.orEmpty().map { it.packageName }.toSet() }
                    .distinctUntilChanged()
                    .collect { installedApps.refresh(it) }
            }
        }
        if (releaseRepository != null) {
            viewModelScope.launch {
                uiState.map { it.selectedApp }.filterNotNull().distinctUntilChanged()
                    .let { if (resolveDelayMs > 0) it.debounce(resolveDelayMs) else it }
                    .collect { app -> launch { releaseRepository.resolve(app) } }
            }
        }
    }

    fun selectCategory(value: BrowseCategory) = category.update { value }
    fun nextCategory() = category.update { it.next() }
    fun previousCategory() = category.update { it.previous() }

    fun openSearch() = searchOpen.update { true }
    fun setQuery(value: String) = query.update { value }

    /** Closing the search also clears the query (catalog-browsing spec, "Close search"). */
    fun closeSearch() {
        searchOpen.value = false
        query.value = ""
    }

    fun select(appId: String) = selectedId.update { appId }

    /** Queues [app]'s latest release for download and install (app-install spec). */
    fun install(app: CatalogApp) {
        val manager = installManager ?: return
        viewModelScope.launch {
            // Usually cached; resolves again if the result expired since the details showed it.
            val result = releaseRepository?.resolve(app) as? ResolveResult.Success ?: return@launch
            manager.request(app, result.resolution)
        }
    }

    /** Cancels [app]'s queued or running download. */
    fun cancel(app: CatalogApp) {
        installManager?.cancel(app.id)
    }

    /** Re-reads installed versions, e.g. when Twinstall returns to the foreground. */
    fun refreshInstalled() {
        installedApps?.let { viewModelScope.launch { it.refresh() } }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val application = this[APPLICATION_KEY] as TwinstallApplication
                val repository = application.catalogRepository
                BrowseViewModel(
                    repository.state,
                    application.releaseRepository,
                    installedApps = application.installedApps,
                    installManager = application.installManager,
                    refresh = repository::refresh,
                )
            }
        }
    }
}
