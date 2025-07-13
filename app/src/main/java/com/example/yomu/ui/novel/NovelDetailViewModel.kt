package com.example.yomu.ui.novel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.yomu.data.entities.Chapter
import com.example.yomu.data.entities.Novel
import com.example.yomu.repository.NovelRepository
import com.example.yomu.repository.OfflineModeException
import com.example.yomu.util.AppModeManager
import com.example.yomu.util.LibraryUpdateManager
import com.example.yomu.util.ReadingProgressManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import android.content.Context

@HiltViewModel
class NovelDetailViewModel @Inject constructor(
    private val novelRepository: NovelRepository,
    private val appModeManager: AppModeManager,
    private val libraryUpdateManager: LibraryUpdateManager,
    private val readingProgressManager: ReadingProgressManager,
    @dagger.hilt.android.qualifiers.ApplicationContext private val appContext: Context
) : ViewModel() {
    
    private val _novel = MutableStateFlow<Novel?>(null)
    val novel: StateFlow<Novel?> = _novel.asStateFlow()
    
    private val _chapters = MutableStateFlow<List<Chapter>>(emptyList())
    val chapters: StateFlow<List<Chapter>> = _chapters.asStateFlow()
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    private val _isBookmarked = MutableStateFlow(false)
    val isBookmarked: StateFlow<Boolean> = _isBookmarked.asStateFlow()
    
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing
    
    // Store initial novel data
    private var initialNovel: Novel? = null
    
    // Sorting: true = ascending
    private val _sortAscending = MutableStateFlow(true)
    val sortAscending = _sortAscending.asStateFlow()
    
    // Flow of queued chapter IDs for this novel
    val queuedChapterIds: StateFlow<Set<String>> = novel
        .flatMapLatest { nv ->
            if (nv == null) kotlinx.coroutines.flow.flowOf(emptySet<String>())
            else novelRepository.getQueuedChapterIdsByNovel(nv.id).map { it.toSet() }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())
    
    fun setInitialNovel(novel: Novel) {
        initialNovel = novel
        _novel.value = novel
        loadNovelDetails(novel.id)
    }
    
    fun loadNovelDetails(novelId: String) = viewModelScope.launch {
        _isLoading.value = true
        val dbNovel = novelRepository.getNovelByIdOnce(novelId) ?: novelRepository.getNovelByUrlOnce(initialNovel?.url ?: "")
        if (dbNovel != null) {
            _novel.value = dbNovel
            _isBookmarked.value = dbNovel.isBookmarked
            loadChapters(dbNovel.id)
        } else {
            // Use initial novel data for scraping
            val novel = initialNovel ?: return@launch
            
            // Check if network operations are allowed
            if (!appModeManager.isNetworkAllowed()) {
                _error.value = "Cannot load novel details in offline mode"
                _isLoading.value = false
                return@launch
            }
            
            try {
                val scraped = novelRepository.getNovelDetails(novel.url, novel.sourceId)
                val chapters = novelRepository.getChapterList(novel.url, novel.sourceId)
                
                // Preserve initial data while adding scraped details
                val updatedNovel = scraped?.copy(
                    title = novel.title,  // Keep original title
                    author = scraped.author.ifEmpty { novel.author }, // Keep original author if scraped is empty
                    coverUrl = scraped.coverUrl.ifEmpty { novel.coverUrl }, // Keep original cover if scraped is empty
                    description = scraped.description,
                    status = scraped.status,
                    genres = scraped.genres,
                    isBookmarked = false
                ) ?: novel

                novelRepository.insertNovel(updatedNovel)
                if (chapters.isNotEmpty()) {
                    novelRepository.insertChapters(chapters)
                    _chapters.value = chapters
                }
                _novel.value = updatedNovel
            } catch (e: OfflineModeException) {
                _error.value = e.message
            } catch (e: Exception) {
                _error.value = e.message ?: "Failed to load novel details"
            }
        }
        _isLoading.value = false
    }
    
    private fun loadChapters(novelId: String) {
        viewModelScope.launch {
            try {
                novelRepository.getChaptersByNovelId(novelId).collect { chapterList ->
                    val sorted = if (_sortAscending.value) {
                        chapterList.sortedBy { it.chapterNumber }
                    } else {
                        chapterList.sortedByDescending { it.chapterNumber }
                    }
                    _chapters.value = sorted
                }
            } catch (e: Exception) {
                _error.value = e.message ?: "Failed to load chapters"
            }
        }
    }
    
    fun toggleBookmark() = viewModelScope.launch {
        val novel = _novel.value ?: return@launch

        _isLoading.value = true
        try {
            if (_isBookmarked.value) {
                // Remove from library → full cleanup
                novelRepository.removeFromLibrary(novel.id)
                _isBookmarked.value = false
            } else {
                // Add to library. If chapters already cached we can just flip the flag.
                if (_chapters.value.isNotEmpty()) {
                    val updated = novel.copy(isBookmarked = true, dateAdded = System.currentTimeMillis())
                    novelRepository.updateNovel(updated)
                    
                    // Trigger library update for auto-download
                    libraryUpdateManager.handleNovelAddedToLibrary(novel.id)
                } else {
                    // Check if network operations are allowed for loading chapters
                    if (!appModeManager.isNetworkAllowed()) {
                        _error.value = "Cannot add novel to library in offline mode - chapter list not available"
                        return@launch
                    }
                    novelRepository.addNovelToLibrary(novel)
                    
                    // Trigger library update for auto-download
                    libraryUpdateManager.handleNovelAddedToLibrary(novel.id)
                }
                _isBookmarked.value = true
            }
        } catch (e: Exception) {
            _error.value = e.message ?: "Bookmark action failed"
        } finally {
            _isLoading.value = false
        }
    }
    
    fun downloadChapter(chapter: Chapter) {
        viewModelScope.launch {
            try {
                // Check if downloads are allowed
                if (!appModeManager.isNetworkAllowed()) {
                    _error.value = "Downloads are not available in offline mode"
                    return@launch
                }
                
                val novel = _novel.value ?: return@launch
                val content = novelRepository.getChapterContent(chapter.url, novel.sourceId)

                if (content.isNotEmpty()) {
                    novelRepository.updateChapterContent(chapter.id, content)
                }
            } catch (e: OfflineModeException) {
                _error.value = e.message
            } catch (e: Exception) {
                _error.value = e.message ?: "Failed to download chapter"
            }
        }
    }
    
    fun downloadNextChapters(count: Int = 5) {
        val chapterList = _chapters.value
        val undownloadedChapters = chapterList.filter { it.content.isEmpty() }.take(count)
        
        undownloadedChapters.forEach { chapter ->
            downloadChapter(chapter)
        }
    }
    
    fun refreshNovelDetails() {
        val novel = _novel.value ?: return
        
        // Schedule background update
        novelRepository.scheduleNovelUpdate(novel.id, novel.title)
        
        // Set a flag to show success message
        _error.value = "Update queued for ${novel.title}"
    }
    
    fun refreshNovelDetailsImmediate() {
        if (_isRefreshing.value) {
            _error.value = "Update already in progress"
            return
        }
        val novelId = _novel.value?.id ?: return
        viewModelScope.launch {
            _isRefreshing.value = true
            val res = novelRepository.refreshNovel(novelId)
            if (res.isFailure) {
                _error.value = res.exceptionOrNull()?.message ?: "Refresh failed"
            }
            _isRefreshing.value = false
        }
    }
    
    fun clearError() {
        _error.value = null
    }
    
    fun toggleSortOrder() {
        _sortAscending.value = !_sortAscending.value
        // Re-sort current list
        val sorted = if (_sortAscending.value) {
            _chapters.value.sortedBy { it.chapterNumber }
        } else {
            _chapters.value.sortedByDescending { it.chapterNumber }
        }
        _chapters.value = sorted
    }
    
    fun toggleChapterDownload(chapter: Chapter) {
        viewModelScope.launch {
            try {
                if (!_isBookmarked.value) return@launch // ignore if not bookmarked

                if (chapter.isDownloaded) {
                    novelRepository.removeChapterDownload(chapter.id)
                } else {
                    // Check if downloads are allowed
                    if (!appModeManager.isNetworkAllowed()) {
                        _error.value = "Downloads are not available in offline mode"
                        return@launch
                    }
                    
                    // If download queue is NOT paused and this is a single chapter, download immediately for faster UX
                    if (!com.example.yomu.util.DownloadSettings.isPaused(appContext)) {
                        try {
                            novelRepository.downloadSingleChapter(chapter.id)
                            return@launch
                        } catch (e: Exception) {
                            // fall-through – if immediate download fails we enqueue instead
                        }
                    }
                    
                    val novel = _novel.value ?: return@launch
                    novelRepository.enqueueChaptersForDownload(novel, listOf(chapter))
                }
            } catch (e: OfflineModeException) {
                _error.value = e.message
            } catch (e: Exception) {
                _error.value = e.message ?: "Download toggle failed"
            }
        }
    }
    
    suspend fun getLastReadChapterId(): String? {
        val novelId = _novel.value?.id ?: return null
        return novelRepository.getLastReadingSession(novelId)?.chapterId
    }
    
    // --- Batch download helpers ---
    suspend fun enqueueDownloadAll() {
        // Check if downloads are allowed
        if (!appModeManager.isNetworkAllowed()) {
            _error.value = "Downloads are not available in offline mode"
            return
        }
        
        val novel = _novel.value ?: return
        val chapters = _chapters.value
        if (chapters.isEmpty()) return
        
        try {
            novelRepository.enqueueChaptersForDownload(novel, chapters)
        } catch (e: OfflineModeException) {
            _error.value = e.message
        } catch (e: Exception) {
            _error.value = e.message ?: "Download failed"
        }
    }

    fun enqueueDownloadSelected(chapterIds: List<String>) {
        viewModelScope.launch {
            // Check if downloads are allowed
            if (!appModeManager.isNetworkAllowed()) {
                _error.value = "Downloads are not available in offline mode"
                return@launch
            }
            
            val novel = _novel.value ?: return@launch
            val chapters = _chapters.value.filter { it.id in chapterIds }
            if (chapters.isNotEmpty()) {
                try {
                    novelRepository.enqueueChaptersForDownload(novel, chapters)
                } catch (e: OfflineModeException) {
                    _error.value = e.message
                } catch (e: Exception) {
                    _error.value = e.message ?: "Download failed"
                }
            }
        }
    }

    suspend fun deleteAllDownloads() {
        val novel = _novel.value ?: return
        novelRepository.removeAllChapterDownloads(novel.id)
    }

    // --- Read status helpers ---
    fun setChaptersReadStatus(chapterIds: List<String>, isRead: Boolean) {
        viewModelScope.launch {
            novelRepository.setChaptersReadStatus(chapterIds, isRead)
            
            // Handle delete after manual read marking if setting is enabled
            if (isRead) {
                readingProgressManager.handleChaptersMarkedAsRead(chapterIds)
            }
        }
    }
} 