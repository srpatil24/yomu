package com.example.yomu.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.yomu.data.entities.Novel
import com.example.yomu.extensions.ExtensionSource
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class ExtensionSearchViewModel(
    private val source: ExtensionSource,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {

    private val _novels = MutableStateFlow<List<Novel>>(emptyList())
    val novels: StateFlow<List<Novel>> = _novels

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    private val lock = Mutex()
    private var currentPage = 1
    private var isLastPage = false
    private var currentQuery: String = ""

    init {
        loadPopular()
    }

    fun loadPopular() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                currentPage = 1
                currentQuery = ""
                isLastPage = false
                val list = withContext(ioDispatcher) { source.getPopularNovels(currentPage) }
                _novels.value = list
            } catch (e: Exception) {
                _error.value = e.message ?: "Unknown error"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun search(query: String) {
        if (query.isBlank()) return
        viewModelScope.launch {
            _isLoading.value = true
            try {
                currentPage = 1
                isLastPage = false
                currentQuery = query.trim()
                val list = withContext(ioDispatcher) { source.searchNovels(currentQuery, currentPage) }
                _novels.value = list
            } catch (e: Exception) {
                _error.value = e.message ?: "Search failed"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun loadNextPage() {
        if (isLastPage || _isLoading.value) return
        viewModelScope.launch {
            lock.withLock {
                val nextPage = currentPage + 1
                _isLoading.value = true
                try {
                    val newItems = withContext(ioDispatcher) {
                        if (currentQuery.isBlank()) {
                            source.getPopularNovels(nextPage)
                        } else {
                            source.searchNovels(currentQuery, nextPage)
                        }
                    }
                    if (newItems.isEmpty()) {
                        isLastPage = true
                    } else {
                        currentPage = nextPage
                        _novels.value = _novels.value + newItems
                    }
                } catch (e: Exception) {
                    _error.value = e.message
                } finally {
                    _isLoading.value = false
                }
            }
        }
    }

    fun clearError() { _error.value = null }

    class Factory(private val source: ExtensionSource) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            @Suppress("UNCHECKED_CAST")
            return ExtensionSearchViewModel(source) as T
        }
    }
} 