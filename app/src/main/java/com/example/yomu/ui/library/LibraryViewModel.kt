package com.example.yomu.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.yomu.data.entities.Novel
import com.example.yomu.repository.NovelRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class LibraryViewModel(
    private val novelRepository: NovelRepository
) : ViewModel() {
    
    private val _novels = MutableStateFlow<List<Novel>>(emptyList())
    val novels: StateFlow<List<Novel>> = _novels.asStateFlow()
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _sortMode = MutableStateFlow(LibrarySortMode.TITLE)
    val sortMode: StateFlow<LibrarySortMode> = _sortMode.asStateFlow()

    private val _filterMode = MutableStateFlow(LibraryFilterMode.ALL)
    val filterMode: StateFlow<LibraryFilterMode> = _filterMode.asStateFlow()

    init {
        loadLibrary()
    }
    
    private fun loadLibrary() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                novelRepository.getBookmarkedNovels().collect { novelList ->
                    _novels.value = novelList
                    _isLoading.value = false
                }
            } catch (e: Exception) {
                _isLoading.value = false
                // Handle error
            }
        }
    }
    
    fun refreshLibrary() {
        loadLibrary()
    }
    
    fun removeFromLibrary(novel: Novel) {
        viewModelScope.launch {
            try {
                val updatedNovel = novel.copy(isBookmarked = false)
                novelRepository.updateNovel(updatedNovel)
            } catch (e: Exception) {
                // Handle error
            }
        }
    }

    fun search(query: String) {
        _searchQuery.value = query
    }

    fun setSortMode(mode: LibrarySortMode) {
        _sortMode.value = mode
    }

    fun setFilterMode(mode: LibraryFilterMode) {
        _filterMode.value = mode
    }

    fun downloadChapters(novel: Novel, count: Int = 5) {
        viewModelScope.launch {
            // TODO: Implement chapter download functionality
            // downloadManager.downloadChaptersForNovel(novel.id, count)
        }
    }

    class Factory(private val novelRepository: NovelRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(LibraryViewModel::class.java)) {
                return LibraryViewModel(novelRepository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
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