package com.example.yomu.ui.search

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.yomu.data.entities.Novel
import com.example.yomu.extensions.ExtensionManager
import com.example.yomu.extensions.ExtensionSource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ExtensionSearchViewModel @Inject constructor(
    private val extensionManager: ExtensionManager,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val source: ExtensionSource

    init {
        val extensionId = savedStateHandle.get<String>("extra_extension_id")
            ?: throw IllegalArgumentException("Missing extension_id")
        source = extensionManager.getExtensionSource(extensionId)
            ?: throw IllegalStateException("Extension not found: $extensionId")
    }

    private val _novels = MutableStateFlow<List<Novel>>(emptyList())
    val novels: StateFlow<List<Novel>> = _novels

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    private var currentPage = 1
    private var currentQuery = ""
    private var isLastPage = false
    private var isSearching = false

    fun search(query: String) {
        currentQuery = query
        currentPage = 1
        isLastPage = false
        isSearching = true
        _novels.value = emptyList()
        loadNextPage()
    }

    fun loadPopularNovels() {
        currentQuery = ""
        currentPage = 1
        isLastPage = false
        isSearching = false
        _novels.value = emptyList()
        loadNextPage()
    }

    fun loadNextPage() {
        if (_isLoading.value || isLastPage) return
        if (isSearching && currentQuery.isEmpty()) return

        _isLoading.value = true
        viewModelScope.launch {
            try {
                val newNovels = if (isSearching) {
                    source.searchNovels(currentQuery, currentPage)
                } else {
                    source.getPopularNovels(currentPage)
                }
                
                if (newNovels.isEmpty()) {
                    isLastPage = true
                } else {
                    val currentList = _novels.value.toMutableList()
                    currentList.addAll(newNovels)
                    _novels.value = currentList
                    currentPage++
                }
            } catch (e: Exception) {
                _error.value = e.message ?: "An error occurred"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun clearError() {
        _error.value = null
    }
} 