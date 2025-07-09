package com.example.yomu.ui.library

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.yomu.data.entities.Novel
import com.example.yomu.repository.NovelRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val novelRepository: NovelRepository
) : ViewModel() {

    // Search state
    private val _searchQuery = MutableStateFlow("")
    private val _isSearchMode = MutableStateFlow(false)
    val isSearchMode: StateFlow<Boolean> = _isSearchMode.asStateFlow()

    // Filter states
    private val _showDownloaded = MutableStateFlow(false)
    private val _showUnread = MutableStateFlow(false)
    private val _showStarted = MutableStateFlow(false)

    // Sort states
    private val _sortOption = MutableStateFlow(SortOption.ALPHABETICALLY)
    private val _sortAscending = MutableStateFlow(true)

    // Loading and error states
    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    // Combined library novels with search, filters, and sorting
    @OptIn(ExperimentalCoroutinesApi::class)
    val libraryNovels: StateFlow<List<Novel>> = combine(
        novelRepository.getLibraryNovels(),
        _searchQuery,
        _showDownloaded,
        _showUnread,
        _showStarted,
        _sortOption,
        _sortAscending
    ) { values ->
        val novels = values[0] as List<Novel>
        val query = values[1] as String
        val downloaded = values[2] as Boolean
        val unread = values[3] as Boolean
        val started = values[4] as Boolean
        val sortOption = values[5] as SortOption
        val ascending = values[6] as Boolean
        
        Log.d("LibraryViewModel", "Processing ${novels.size} novels with filters - downloaded: $downloaded, unread: $unread, started: $started, sort: $sortOption, ascending: $ascending")
        
        var filtered = novels

        // Apply search filter first if in search mode
        if (query.isNotBlank()) {
            filtered = filtered.filter { novel ->
                novel.title.contains(query, ignoreCase = true) ||
                novel.author.contains(query, ignoreCase = true)
            }
        }

        // Apply additional filters on top of search results
        if (downloaded) {
            // Filter novels that have downloaded chapters
            // For now, we'll assume novels with totalChapters > 0 have some downloaded content
            filtered = filtered.filter { novel ->
                novel.totalChapters > 0
            }
        }

        if (unread) {
            // Filter novels that have unread chapters
            filtered = filtered.filter { novel ->
                novel.lastChapterRead < novel.totalChapters
            }
        }

        if (started) {
            // Filter novels that have been started (reading history exists)
            filtered = filtered.filter { novel ->
                novel.lastChapterRead > 0 || novel.lastReadTimestamp > 0
            }
        }

        // Apply sorting
        val sorted = when (sortOption) {
            SortOption.ALPHABETICALLY -> {
                if (ascending) filtered.sortedBy { it.title.lowercase() }
                else filtered.sortedByDescending { it.title.lowercase() }
            }
            SortOption.TOTAL_CHAPTERS -> {
                if (ascending) filtered.sortedBy { it.totalChapters }
                else filtered.sortedByDescending { it.totalChapters }
            }
            SortOption.LAST_READ -> {
                if (ascending) {
                    filtered.sortedBy { novel ->
                        novel.lastReadTimestamp
                    }
                } else {
                    filtered.sortedByDescending { novel ->
                        novel.lastReadTimestamp
                    }
                }
            }
            SortOption.UNREAD_COUNT -> {
                if (ascending) {
                    filtered.sortedBy { novel ->
                        novel.totalChapters - novel.lastChapterRead // Approximate unread count
                    }
                } else {
                    filtered.sortedByDescending { novel ->
                        novel.totalChapters - novel.lastChapterRead // Approximate unread count
                    }
                }
            }
            SortOption.DATE_ADDED -> {
                if (ascending) filtered.sortedBy { it.dateAdded }
                else filtered.sortedByDescending { it.dateAdded }
            }
        }
        Log.d("LibraryViewModel", "After filtering and sorting, ${sorted.size} novels remain")
        sorted
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Filter state getters
    val showDownloaded: StateFlow<Boolean> = _showDownloaded.asStateFlow()
    val showUnread: StateFlow<Boolean> = _showUnread.asStateFlow()
    val showStarted: StateFlow<Boolean> = _showStarted.asStateFlow()

    // Sort state getters
    val sortOption: StateFlow<SortOption> = _sortOption.asStateFlow()
    val sortAscending: StateFlow<Boolean> = _sortAscending.asStateFlow()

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
        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                novelRepository.refreshLibrary()
            } catch (e: Exception) {
                _error.value = e.message ?: "Failed to refresh library"
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    fun removeFromLibrary(novel: Novel) {
        viewModelScope.launch {
            try {
                novelRepository.removeFromLibrary(novel.id)
            } catch (e: Exception) {
                _error.value = e.message ?: "Failed to remove novel from library"
            }
        }
    }

    fun clearError() {
        _error.value = null
    }

    // Filter methods
    fun setDownloadedFilter(enabled: Boolean) {
        _showDownloaded.value = enabled
    }

    fun setUnreadFilter(enabled: Boolean) {
        _showUnread.value = enabled
    }

    fun setStartedFilter(enabled: Boolean) {
        _showStarted.value = enabled
    }

    // Sort methods
    fun setSortOption(option: SortOption) {
        _sortOption.value = option
    }

    fun setSortDirection(ascending: Boolean) {
        _sortAscending.value = ascending
    }

    fun toggleSortDirection() {
        _sortAscending.value = !_sortAscending.value
    }

    // Display settings
    private val _gridColumns = MutableStateFlow(3)
    val gridColumns: StateFlow<Int> = _gridColumns.asStateFlow()

    fun setGridColumns(columns: Int) {
        _gridColumns.value = columns
    }

    // Random entry
    fun openRandomEntry() {
        viewModelScope.launch {
            try {
                val currentNovels = libraryNovels.value
                if (currentNovels.isNotEmpty()) {
                    val randomNovel = currentNovels.random()
                    // Navigate to random novel - this will be handled in the Fragment
                    _randomNovelToOpen.value = randomNovel
                }
            } catch (e: Exception) {
                _error.value = e.message ?: "Failed to open random entry"
            }
        }
    }

    private val _randomNovelToOpen = MutableStateFlow<Novel?>(null)
    val randomNovelToOpen: StateFlow<Novel?> = _randomNovelToOpen.asStateFlow()

    // Clear random novel
    fun clearRandomNovel() {
        _randomNovelToOpen.value = null
    }

    // Debug method to add sample novels for testing
    fun addSampleNovels() {
        viewModelScope.launch {
            try {
                val sampleNovels = listOf(
                    Novel(
                        id = "sample1",
                        title = "The Great Novel",
                        author = "Author A",
                        url = "https://example.com/novel1",
                        sourceId = "test_source",
                        coverUrl = "",
                        description = "A great story",
                        status = "Ongoing",
                        genres = listOf("Fantasy", "Adventure"),
                        isBookmarked = true,
                        totalChapters = 150,
                        lastChapterRead = 50,
                        lastReadTimestamp = System.currentTimeMillis() - 86400000L, // 1 day ago
                        dateAdded = System.currentTimeMillis() - 86400000L * 7 // 1 week ago
                    ),
                    Novel(
                        id = "sample2",
                        title = "Amazing Adventure",
                        author = "Author B",
                        url = "https://example.com/novel2",
                        sourceId = "test_source",
                        coverUrl = "",
                        description = "An amazing adventure",
                        status = "Completed",
                        genres = listOf("Action", "Adventure"),
                        isBookmarked = true,
                        totalChapters = 200,
                        lastChapterRead = 0,
                        lastReadTimestamp = 0L,
                        dateAdded = System.currentTimeMillis() - 86400000L * 14 // 2 weeks ago
                    ),
                    Novel(
                        id = "sample3",
                        title = "Wonderful World",
                        author = "Author C",
                        url = "https://example.com/novel3",
                        sourceId = "test_source",
                        coverUrl = "",
                        description = "A wonderful world to explore",
                        status = "Ongoing",
                        genres = listOf("Fantasy", "Drama"),
                        isBookmarked = true,
                        totalChapters = 100,
                        lastChapterRead = 100,
                        lastReadTimestamp = System.currentTimeMillis() - 3600000L, // 1 hour ago
                        dateAdded = System.currentTimeMillis() - 86400000L * 3 // 3 days ago
                    )
                )
                
                sampleNovels.forEach { novel ->
                    novelRepository.insertNovel(novel)
                }
                
                _error.value = "Added ${sampleNovels.size} sample novels for testing"
            } catch (e: Exception) {
                _error.value = "Failed to add sample novels: ${e.message}"
            }
        }
    }

    enum class SortOption {
        ALPHABETICALLY,
        TOTAL_CHAPTERS,
        LAST_READ,
        UNREAD_COUNT,
        DATE_ADDED
    }
} 