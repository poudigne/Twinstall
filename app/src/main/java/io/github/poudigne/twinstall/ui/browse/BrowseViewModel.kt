package io.github.poudigne.twinstall.ui.browse

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.poudigne.twinstall.TwinstallApplication
import io.github.poudigne.twinstall.catalog.CatalogApp
import io.github.poudigne.twinstall.catalog.CatalogState
import io.github.poudigne.twinstall.catalog.CatalogSync
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BrowseUiState(
    val catalogState: CatalogState = CatalogState(),
    val category: BrowseCategory = BrowseCategory.ALL,
    val query: String = "",
    val searchOpen: Boolean = false,
    /** Apps of the selected category matching the query, in catalog order. */
    val visibleApps: List<CatalogApp> = emptyList(),
    /** The app whose details are shown: follows grid focus, or the first visible app. */
    val selectedApp: CatalogApp? = null,
) {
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
 * Refreshes the catalog once when created (once per launch).
 */
class BrowseViewModel(
    catalogState: StateFlow<CatalogState>,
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
        }.stateIn(viewModelScope, SharingStarted.Eagerly, BrowseUiState(catalogState = catalogState.value))

    init {
        viewModelScope.launch { refresh() }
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

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val repository = (this[APPLICATION_KEY] as TwinstallApplication).catalogRepository
                BrowseViewModel(repository.state, repository::refresh)
            }
        }
    }
}
