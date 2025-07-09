package com.example.yomu.ui.reader

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.yomu.data.entities.Chapter
import com.example.yomu.data.entities.Novel
import com.example.yomu.data.entities.ReadingHistory
import com.example.yomu.repository.NovelRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext

data class NavigationState(
    val hasPrevious: Boolean = false,
    val hasNext: Boolean = false,
    val currentChapterNumber: Int = 0,
    val totalChapters: Int = 0,
    val progressText: String = ""
)

@HiltViewModel
class ReaderViewModel @Inject constructor(
    private val novelRepository: NovelRepository,
    private val savedStateHandle: SavedStateHandle,
    @ApplicationContext private val appContext: Context
) : ViewModel() {

    private val novelId: String = savedStateHandle.get<String>(ReaderActivity.EXTRA_NOVEL_ID)!!
    private val chapterId: String = savedStateHandle.get<String>(ReaderActivity.EXTRA_CHAPTER_ID)!!

    private val _currentChapter = MutableStateFlow<Chapter?>(null)
    val currentChapter = _currentChapter.asStateFlow()

    private val _novel = MutableStateFlow<Novel?>(null)
    val novel: StateFlow<Novel?> = _novel

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    private val _navigationState = MutableStateFlow(NavigationState())
    val navigationState = _navigationState.asStateFlow()

    private val _chapterList = MutableStateFlow<List<Chapter>>(emptyList())
    val chapterList: StateFlow<List<Chapter>> = _chapterList

    private var allChapters: List<Chapter> = emptyList()
    private var currentChapterIndex: Int = 0
    private var readingStartTime: Long = 0
    private var lastScrollPos: Int = 0
    private var readMarked: Boolean = false
    private var lastProgressPercent: Int = 0

    // Font zoom percentage (WebView textZoom).
    private val prefs = appContext.getSharedPreferences("reader_prefs", Context.MODE_PRIVATE)
    private val _fontZoom = MutableStateFlow(prefs.getInt("font_zoom", 100))
    val fontZoom: StateFlow<Int> = _fontZoom.asStateFlow()

    init {
        loadNovelAndChapter()
    }

    private fun loadNovelAndChapter() {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null

            try {
                // Load novel
                val novel = novelRepository.getNovelByIdOnce(novelId)
                if (novel == null) {
                    _error.value = "Novel not found"
                    return@launch
                }
                _novel.value = novel

                // Load all chapters for navigation
                novelRepository.getChaptersByNovelId(novelId).collect { chapters ->
                    allChapters = chapters.sortedBy { it.chapterNumber }
                    _chapterList.value = allChapters
                    // Find current chapter
                    val chapterIndex = allChapters.indexOfFirst { it.id == chapterId }
                    if (chapterIndex >= 0) {
                        currentChapterIndex = chapterIndex
                        val chapter = allChapters[chapterIndex]
                        // Load chapter content if empty
                        if (chapter.content.isEmpty()) {
                            loadChapterContent(chapter)
                        } else {
                            _currentChapter.value = chapter
                        }
                        updateNavigationState()
                        recordReadingSession(chapter)
                        readMarked = chapter.isRead
                    } else {
                        _error.value = "Chapter not found"
                    }
                    _isLoading.value = false
                }
            } catch (e: Exception) {
                _isLoading.value = false
                _error.value = e.message ?: "Failed to load chapter"
            }
        }
    }

    private suspend fun loadChapterContent(chapter: Chapter) {
        try {
            val novel = _novel.value ?: return
            // Only load content if it's empty
            if (chapter.content.isEmpty()) {
                val content = novelRepository.getChapterContent(chapter.url, novel.sourceId)
                
                if (content.isNotEmpty()) {
                    novelRepository.updateChapterContent(chapter.id, content)
                    _currentChapter.value = chapter.copy(content = content)
                } else {
                    _error.value = "Failed to load chapter content"
                }
            } else {
                _currentChapter.value = chapter
            }
        } catch (e: Exception) {
            _error.value = e.message ?: "Failed to load chapter content"
        }
    }

    fun navigateNextChapter() {
        if (currentChapterIndex < allChapters.size - 1) {
            saveCurrentProgress()
            currentChapterIndex++
            val nextChapter = allChapters[currentChapterIndex]
            
            viewModelScope.launch {
                if (nextChapter.content.isEmpty()) {
                    loadChapterContent(nextChapter)
                } else {
                    _currentChapter.value = nextChapter
                }
                updateNavigationState()
                recordReadingSession(nextChapter)
            }
        }
    }

    fun navigatePreviousChapter() {
        if (currentChapterIndex > 0) {
            saveCurrentProgress()
            currentChapterIndex--
            val prevChapter = allChapters[currentChapterIndex]
            
            viewModelScope.launch {
                if (prevChapter.content.isEmpty()) {
                    loadChapterContent(prevChapter)
                } else {
                    _currentChapter.value = prevChapter
                }
                updateNavigationState()
                recordReadingSession(prevChapter)
            }
        }
    }

    fun updateScrollPosition(scrollY: Int, progressPercent: Int) {
        val currentChapter = _currentChapter.value ?: return

        lastScrollPos = scrollY

        // We intentionally avoid mutating _currentChapter or _chapterList here to prevent constant
        // emissions that would cause the WebView to reload (jitter). Scroll position is preserved in
        // memory via lastScrollPos and persisted when the reader pauses/exits.

        // Update progress in navigation state
        lastProgressPercent = progressPercent

        val updatedState = _navigationState.value.copy(
            progressText = "Chapter ${currentChapter.chapterNumber} • ${progressPercent}%"
        )
        _navigationState.value = updatedState

        // Mark as read if near the bottom (>=95%) and not already marked.
        if (!readMarked && progressPercent >= 95) {
            readMarked = true
            viewModelScope.launch {
                novelRepository.setChapterReadStatus(currentChapter.id, true)
            }
        }
    }

    fun saveReadingProgress() {
        saveCurrentProgress()
    }

    private fun saveCurrentProgress() {
        val chapter = _currentChapter.value ?: return
        val novel = _novel.value ?: return
        
        val scrollPos = lastScrollPos
        viewModelScope.launch {
            // Update novel's last read chapter and scroll position in DB
            novelRepository.updateReadingProgress(novel.id, chapter.chapterNumber)
            novelRepository.updateScrollPosition(chapter.id, scrollPos)

            // Mark as read if user read most of the chapter (>90%)
            if (lastProgressPercent >= 90 && !readMarked) {
                readMarked = true
                novelRepository.setChapterReadStatus(chapter.id, true)
            }
            
            // Save detailed reading history
            val readingTime = System.currentTimeMillis() - readingStartTime
            val history = ReadingHistory(
                novelId = novel.id,
                chapterId = chapter.id,
                chapterNumber = chapter.chapterNumber,
                scrollPosition = scrollPos,
                totalProgress = calculateTotalProgress().toFloat(),
                readingTime = readingTime,
                timestamp = System.currentTimeMillis()
            )
            
            novelRepository.insertReadingHistory(history)
        }
    }

    private fun recordReadingSession(chapter: Chapter) {
        readingStartTime = System.currentTimeMillis()
        lastScrollPos = chapter.scrollPosition
        lastProgressPercent = 0
        readMarked = chapter.isRead
        
        viewModelScope.launch {
            // Update novel's last read timestamp
            val novel = _novel.value ?: return@launch
            novelRepository.updateReadingProgress(novel.id, chapter.chapterNumber)
        }
    }

    private fun updateNavigationState() {
        val state = NavigationState(
            hasPrevious = currentChapterIndex > 0,
            hasNext = currentChapterIndex < allChapters.size - 1,
            currentChapterNumber = _currentChapter.value?.chapterNumber ?: 0,
            totalChapters = allChapters.size,
            progressText = "Chapter ${_currentChapter.value?.chapterNumber ?: 0} of ${allChapters.size}"
        )
        _navigationState.value = state
    }

    private fun calculateTotalProgress(): Int {
        if (allChapters.isEmpty()) return 0
        return ((currentChapterIndex + 1).toFloat() / allChapters.size.toFloat() * 100).toInt()
    }

    fun clearError() {
        _error.value = null
    }

    fun getCurrentChapterIndex(): Int = currentChapterIndex

    fun onPageSelected(position: Int) {
        if (position in allChapters.indices) {
            currentChapterIndex = position
            val chapter = allChapters[position]
            viewModelScope.launch {
                _isLoading.value = true
                loadChapterContent(chapter)
                _isLoading.value = false
                updateNavigationState()
                recordReadingSession(chapter)
                readMarked = chapter.isRead
            }
        }
    }

    fun changeFontZoom(increase: Boolean) {
        val current = _fontZoom.value
        val newZoom = (current + if (increase) 10 else -10).coerceIn(50, 200)
        _fontZoom.value = newZoom
        prefs.edit().putInt("font_zoom", newZoom).apply()
    }
} 