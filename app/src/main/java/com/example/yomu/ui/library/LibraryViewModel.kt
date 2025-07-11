package com.example.yomu.ui.library

import android.content.Context
import android.util.DisplayMetrics
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.yomu.data.entities.Novel
import com.example.yomu.repository.NovelRepository
import com.example.yomu.data.preferences.LibraryPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.launch
import android.util.Log
import javax.inject.Inject

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val novelRepository: NovelRepository,
    @ApplicationContext private val context: Context,
    private val libraryPreferences: LibraryPreferences
) : ViewModel() {

    // Search state
    private val _searchQuery = MutableStateFlow("")
    private val _isSearchMode = MutableStateFlow(false)
    val isSearchMode: StateFlow<Boolean> = _isSearchMode.asStateFlow()

    // Filter states - initialize from preferences
    private val _showDownloaded = MutableStateFlow(libraryPreferences.showDownloaded)
    private val _showUnread = MutableStateFlow(libraryPreferences.showUnread)
    private val _showStarted = MutableStateFlow(libraryPreferences.showStarted)

    // Sort states - initialize from preferences
    private val _sortOption = MutableStateFlow(libraryPreferences.sortOption)
    private val _sortAscending = MutableStateFlow(libraryPreferences.sortAscending)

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
        libraryPreferences.showDownloaded = enabled
    }

    fun setUnreadFilter(enabled: Boolean) {
        _showUnread.value = enabled
        libraryPreferences.showUnread = enabled
    }

    fun setStartedFilter(enabled: Boolean) {
        _showStarted.value = enabled
        libraryPreferences.showStarted = enabled
    }

    // Sort methods
    fun setSortOption(option: SortOption) {
        _sortOption.value = option
        libraryPreferences.sortOption = option
    }

    fun setSortDirection(ascending: Boolean) {
        _sortAscending.value = ascending
        libraryPreferences.sortAscending = ascending
    }

    fun toggleSortDirection() {
        val newValue = !_sortAscending.value
        _sortAscending.value = newValue
        libraryPreferences.sortAscending = newValue
    }

    // Display settings - initialize from preferences
    private val _gridColumns = MutableStateFlow(libraryPreferences.gridColumns)
    val gridColumns: StateFlow<Int> = _gridColumns.asStateFlow()

    // Grid size slider settings (0 = default/auto, 1-10 = manual)
    private val _gridSizeSliderValue = MutableStateFlow(libraryPreferences.gridSizeSliderValue)
    val gridSizeSliderValue: StateFlow<Int> = _gridSizeSliderValue.asStateFlow()

    fun setGridColumns(columns: Int) {
        _gridColumns.value = columns
        lastGridColumns = columns
        libraryPreferences.gridColumns = columns
    }

    fun setGridSizeSliderValue(sliderValue: Int) {
        _gridSizeSliderValue.value = sliderValue
        libraryPreferences.gridSizeSliderValue = sliderValue
        
        if (sliderValue == 0) {
            // Default/auto mode - calculate optimal grid size
            val optimalColumns = calculateOptimalGridSize()
            _gridColumns.value = optimalColumns
            lastGridColumns = optimalColumns
            libraryPreferences.gridColumns = optimalColumns
        } else {
            // Manual mode - use slider value directly
            _gridColumns.value = sliderValue
            lastGridColumns = sliderValue
            libraryPreferences.gridColumns = sliderValue
        }
    }

    private fun calculateOptimalGridSize(): Int {
        return try {
            val displayMetrics = context.resources.displayMetrics
            val screenWidthDp = displayMetrics.widthPixels / displayMetrics.density
            
            // Calculate optimal columns based on screen width
            // Assuming each novel cover needs about 120dp minimum width
            val minItemWidthDp = 120f
            val maxColumns = 6 // Don't go beyond 6 columns even on very wide screens
            
            val calculatedColumns = (screenWidthDp / minItemWidthDp).toInt()
            
            // Clamp between 2 and maxColumns for reasonable range
            calculatedColumns.coerceIn(2, maxColumns)
        } catch (e: Exception) {
            // Fallback to 3 if calculation fails
            Log.w("LibraryViewModel", "Failed to calculate optimal grid size", e)
            3
        }
    }

    fun getGridSizeLabel(): String {
        return when (val sliderValue = _gridSizeSliderValue.value) {
            0 -> "Default"
            else -> "$sliderValue per row"
        }
    }

    // Display mode enum
    enum class DisplayMode {
        COMPACT_GRID,
        COMFORTABLE_GRID,
        COVER_ONLY_GRID,
        LIST
    }

    // Display mode settings - initialize from preferences
    private val _displayMode = MutableStateFlow(libraryPreferences.displayMode)
    val displayMode: StateFlow<DisplayMode> = _displayMode.asStateFlow()

    // Store the last grid columns for non-list modes
    private var lastGridColumns = 3

    fun setDisplayMode(mode: DisplayMode) {
        val previousMode = _displayMode.value
        _displayMode.value = mode
        libraryPreferences.displayMode = mode
        
        when (mode) {
            DisplayMode.LIST -> {
                // Save current grid columns before switching to list
                if (previousMode != DisplayMode.LIST) {
                    lastGridColumns = _gridColumns.value
                }
                _gridColumns.value = 1
            }
            else -> {
                // Restore previous grid columns when switching from list to grid mode
                if (previousMode == DisplayMode.LIST) {
                    _gridColumns.value = lastGridColumns
                }
                // Keep current grid columns for grid-to-grid switches
            }
        }
    }

    // Overlay settings - initialize from preferences
    private val _showUnreadBadges = MutableStateFlow(libraryPreferences.showUnreadBadges)
    val showUnreadBadges: StateFlow<Boolean> = _showUnreadBadges.asStateFlow()

    private val _showContinueReadingButton = MutableStateFlow(libraryPreferences.showContinueReadingButton)
    val showContinueReadingButton: StateFlow<Boolean> = _showContinueReadingButton.asStateFlow()

    private val _showSourceIcon = MutableStateFlow(libraryPreferences.showSourceIcon)
    val showSourceIcon: StateFlow<Boolean> = _showSourceIcon.asStateFlow()

    fun setShowUnreadBadges(show: Boolean) {
        _showUnreadBadges.value = show
        libraryPreferences.showUnreadBadges = show
    }

    fun setShowContinueReadingButton(show: Boolean) {
        _showContinueReadingButton.value = show
        libraryPreferences.showContinueReadingButton = show
    }

    fun setShowSourceIcon(show: Boolean) {
        _showSourceIcon.value = show
        libraryPreferences.showSourceIcon = show
    }

    // Tab settings - initialize from preferences
    private val _showItemCount = MutableStateFlow(libraryPreferences.showItemCount)
    val showItemCount: StateFlow<Boolean> = _showItemCount.asStateFlow()

    fun setShowItemCount(show: Boolean) {
        _showItemCount.value = show
        libraryPreferences.showItemCount = show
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