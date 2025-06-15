package com.example.yomu.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.yomu.data.entities.Novel
import com.example.yomu.repository.NovelRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val novelRepository: NovelRepository
) : ViewModel() {

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _sortMode = MutableStateFlow(LibrarySortMode.TITLE)
    val sortMode: StateFlow<LibrarySortMode> = _sortMode.asStateFlow()

    private val _filterMode = MutableStateFlow(LibraryFilterMode.ALL)
    val filterMode: StateFlow<LibraryFilterMode> = _filterMode.asStateFlow()

    val novels: StateFlow<List<Novel>> = combine(
        novelRepository.getBookmarkedNovels(),
        searchQuery,
        sortMode,
        filterMode
    ) { bookmarkedNovels, query, sort, filter ->
        var filteredNovels = bookmarkedNovels

        // Apply search filter
        if (query.isNotBlank()) {
            filteredNovels = filteredNovels.filter { novel ->
                novel.title.contains(query, ignoreCase = true) ||
                        novel.author.contains(query, ignoreCase = true)
            }
        }

        // Apply reading status filter
        filteredNovels = when (filter) {
            LibraryFilterMode.ALL -> filteredNovels
            LibraryFilterMode.READING -> filteredNovels.filter { it.lastChapterRead > 0 }
            LibraryFilterMode.COMPLETED -> filteredNovels.filter { 
                it.lastChapterRead >= it.totalChapters && it.totalChapters > 0 
            }
            LibraryFilterMode.UNREAD -> filteredNovels.filter { it.lastChapterRead == 0 }
        }

        // Apply sorting
        when (sort) {
            LibrarySortMode.TITLE -> filteredNovels.sortedBy { it.title }
            LibrarySortMode.AUTHOR -> filteredNovels.sortedBy { it.author }
            LibrarySortMode.LAST_READ -> filteredNovels.sortedByDescending { it.lastReadTimestamp }
            LibrarySortMode.DATE_ADDED -> filteredNovels.sortedByDescending { it.dateAdded }
            LibrarySortMode.TOTAL_CHAPTERS -> filteredNovels.sortedByDescending { it.totalChapters }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun search(query: String) {
        _searchQuery.value = query
    }

    fun setSortMode(mode: LibrarySortMode) {
        _sortMode.value = mode
    }

    fun setFilterMode(mode: LibraryFilterMode) {
        _filterMode.value = mode
    }

    fun refreshLibrary() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                // Trigger refresh of novel data from extensions
                // This could update chapter counts, statuses, etc.
                // For now, just reload from database
            } catch (e: Exception) {
                // Handle error
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun removeNovelFromLibrary(novel: Novel) {
        viewModelScope.launch {
            novelRepository.updateBookmarkStatus(novel.id, false)
        }
    }

    fun downloadChapters(novel: Novel, count: Int = 5) {
        viewModelScope.launch {
            // TODO: Implement chapter download functionality
            // downloadManager.downloadChaptersForNovel(novel.id, count)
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