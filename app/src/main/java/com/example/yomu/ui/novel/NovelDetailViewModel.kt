package com.example.yomu.ui.novel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.yomu.data.entities.Chapter
import com.example.yomu.data.entities.Novel
import com.example.yomu.repository.NovelRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class NovelDetailViewModel(
    private val novelRepository: NovelRepository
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
    
    fun loadNovelDetails(novelId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            
            try {
                // Load novel from database first
                novelRepository.getNovelById(novelId).collect { novelEntity ->
                    if (novelEntity != null) {
                        _novel.value = novelEntity
                        _isBookmarked.value = novelEntity.isBookmarked
                        
                        // Load chapters
                        loadChapters(novelId)
                    } else {
                        _error.value = "Novel not found"
                    }
                    _isLoading.value = false
                }
            } catch (e: Exception) {
                _isLoading.value = false
                _error.value = e.message ?: "An error occurred"
            }
        }
    }
    
    private fun loadChapters(novelId: String) {
        viewModelScope.launch {
            try {
                novelRepository.getChaptersByNovelId(novelId).collect { chapterList ->
                    _chapters.value = chapterList
                }
            } catch (e: Exception) {
                _error.value = e.message ?: "Failed to load chapters"
            }
        }
    }
    
    fun toggleBookmark() {
        val currentNovel = _novel.value ?: return
        
        viewModelScope.launch {
            try {
                val newBookmarkStatus = !_isBookmarked.value
                
                if (newBookmarkStatus) {
                    // Add to library - this will fetch full details and chapters
                    novelRepository.addNovelToLibrary(currentNovel)
                } else {
                    // Remove from library
                    novelRepository.updateBookmarkStatus(currentNovel.id, false)
                }
                
                _isBookmarked.value = newBookmarkStatus
            } catch (e: Exception) {
                _error.value = e.message ?: "Failed to update bookmark status"
            }
        }
    }
    
    fun downloadChapter(chapter: Chapter) {
        viewModelScope.launch {
            try {
                val novel = _novel.value ?: return@launch
                
                // Get chapter content from extension
                val content = novelRepository.getChapterContent(chapter.url, novel.sourceId)
                
                if (content.isNotEmpty()) {
                    // Update chapter with content
                    novelRepository.updateChapterContent(chapter.id, content)
                }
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
        val currentNovel = _novel.value ?: return
        loadNovelDetails(currentNovel.id)
    }
    
    fun clearError() {
        _error.value = null
    }
    
    class Factory(private val novelRepository: NovelRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(NovelDetailViewModel::class.java)) {
                return NovelDetailViewModel(novelRepository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
} 