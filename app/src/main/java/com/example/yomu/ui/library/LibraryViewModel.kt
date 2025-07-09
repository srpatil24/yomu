package com.example.yomu.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.yomu.data.entities.Novel
import com.example.yomu.repository.NovelRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val novelRepository: NovelRepository
) : ViewModel() {

    private val _allNovels = MutableStateFlow<List<Novel>>(emptyList())
    
    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _libraryNovels = MutableStateFlow<List<Novel>>(emptyList())
    val libraryNovels = _libraryNovels.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    // Search mode state
    private val _isSearchMode = MutableStateFlow(false)
    val isSearchMode = _isSearchMode.asStateFlow()

    init {
        fetchLibraryNovels()
        setupFiltering()
    }

    private fun fetchLibraryNovels() {
        viewModelScope.launch {
            _isLoading.value = true
            novelRepository.getBookmarkedNovels().collectLatest { novels ->
                _allNovels.value = novels
                _isLoading.value = false
            }
        }
    }

    private fun setupFiltering() {
        viewModelScope.launch {
            combine(_allNovels, _searchQuery) { novels, query ->
                if (query.isBlank()) {
                    novels
                } else {
                    novels.filter { novel ->
                        novel.title.contains(query, ignoreCase = true) ||
                        novel.author.contains(query, ignoreCase = true)
                    }
                }
            }.collectLatest { filteredNovels ->
                _libraryNovels.value = filteredNovels
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun enterSearchMode() {
        _isSearchMode.value = true
    }

    fun exitSearchMode() {
        _isSearchMode.value = false
        _searchQuery.value = ""
    }

    fun refreshLibrary() {
        if (_isRefreshing.value) {
            _error.value = "Library refresh already running"
            return
        }
        viewModelScope.launch {
            _isRefreshing.value = true
            val res = novelRepository.refreshLibrary()
            if (res.isFailure) _error.value = res.exceptionOrNull()?.message
            _isRefreshing.value = false
        }
    }

    fun openRandomEntry() {
        val novels = _libraryNovels.value
        if (novels.isNotEmpty()) {
            // TODO: Implement random novel opening
            // This could emit an event that the Fragment observes
        }
    }

    fun clearError() { _error.value = null }

    fun removeFromLibrary(novel: Novel) {
        viewModelScope.launch {
            novelRepository.removeFromLibrary(novel.id)
        }
    }
}

enum class LibrarySortMode {
    TITLE,
    AUTHOR,
    LAST_READ,
    DATE_ADDED,
    TOTAL_CHAPTERS
}

enum class LibraryFilterMode {
    ALL,
    READING,
    COMPLETED,
    UNREAD
} 