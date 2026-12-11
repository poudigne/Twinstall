package io.github.poudigne.twinstall.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.poudigne.twinstall.TwinstallApplication
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** Exposes the catalog to the UI and refreshes it once per launch. */
class CatalogViewModel(private val repository: CatalogRepository) : ViewModel() {
    val state: StateFlow<CatalogState> = repository.state

    init {
        viewModelScope.launch { repository.refresh() }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                CatalogViewModel((this[APPLICATION_KEY] as TwinstallApplication).catalogRepository)
            }
        }
    }
}
