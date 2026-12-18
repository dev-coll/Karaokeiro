package com.karaokebook

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.karaokebook.data.catalog.CatalogLoader
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class MainViewModel(private val catalogLoader: CatalogLoader) : ViewModel() {
    private val _catalogState = MutableStateFlow<CatalogLoader.State>(CatalogLoader.State.Loading)
    val catalogState: StateFlow<CatalogLoader.State> = _catalogState

    init {
        viewModelScope.launch { _catalogState.value = catalogLoader.ensureLoaded() }
    }
}
