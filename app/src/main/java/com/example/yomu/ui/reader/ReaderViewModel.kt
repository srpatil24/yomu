package com.example.yomu.ui.reader

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.yomu.data.entities.Chapter
import com.example.yomu.data.entities.Novel
import com.example.yomu.data.entities.ReadingHistory
import com.example.yomu.repository.NovelRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class NavigationState(
    val hasPrevious: Boolean = false,
    val hasNext: Boolean = false,
    val currentChapterNumber: Int = 0,
    val totalChapters: Int = 0,
    val progressText: String = ""
)

class ReaderViewModel(
    private val repository: NovelRepository
) : ViewModel() {

    private val _currentChapter = MutableStateFlow<Chapter?>(null)
    val currentChapter: StateFlow<Chapter?> = _currentChapter.asStateFlow()

    private val _novel = MutableStateFlow<Novel?>(null)
    val novel: StateFlow<Novel?> = _novel.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _navigationState = MutableStateFlow(NavigationState())
    val navigationState: StateFlow<NavigationState> = _navigationState.asStateFlow()

    private var allChapters: List<Chapter> = emptyList()
    private var currentChapterIndex: Int = 0
    private var readingStartTime: Long = 0

    fun loadChapter(novelId: String, chapterId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null

            try {
                // Load novel
                val novel = repository.getNovelByIdOnce(novelId)
                if (novel == null) {
                    _error.value = "Novel not found"
                    return@launch
                }
                _novel.value = novel

                // Load all chapters for navigation
                repository.getChaptersByNovelId(novelId).collect { chapters ->
                    allChapters = chapters.sortedBy { it.chapterNumber }
                    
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
            val content = repository.getChapterContent(chapter.url, novel.sourceId)
            
            if (content.isNotEmpty()) {
                repository.updateChapterContent(chapter.id, content)
                _currentChapter.value = chapter.copy(content = content)
            } else {
                _error.value = "Failed to load chapter content"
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
        
        viewModelScope.launch {
            repository.updateScrollPosition(currentChapter.id, scrollY)
        }
        
        // Update progress in navigation state
        val updatedState = _navigationState.value.copy(
            progressText = "Chapter ${currentChapter.chapterNumber} • ${progressPercent}%"
        )
        _navigationState.value = updatedState
    }

    fun saveReadingProgress() {
        saveCurrentProgress()
    }

    private fun saveCurrentProgress() {
        val chapter = _currentChapter.value ?: return
        val novel = _novel.value ?: return
        
        viewModelScope.launch {
            // Update novel's last read chapter
            repository.updateReadingProgress(novel.id, chapter.chapterNumber)
            
            // Save detailed reading history
            val readingTime = System.currentTimeMillis() - readingStartTime
            val history = ReadingHistory(
                novelId = novel.id,
                chapterId = chapter.id,
                chapterNumber = chapter.chapterNumber,
                scrollPosition = chapter.scrollPosition ?: 0,
                totalProgress = calculateTotalProgress().toFloat(),
                readingTime = readingTime,
                timestamp = System.currentTimeMillis()
            )
            
            repository.insertReadingHistory(history)
        }
    }

    private fun recordReadingSession(chapter: Chapter) {
        readingStartTime = System.currentTimeMillis()
        
        viewModelScope.launch {
            // Update novel's last read timestamp
            val novel = _novel.value ?: return@launch
            repository.updateReadingProgress(novel.id, chapter.chapterNumber)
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

    class Factory(private val repository: NovelRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(ReaderViewModel::class.java)) {
                return ReaderViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
} 