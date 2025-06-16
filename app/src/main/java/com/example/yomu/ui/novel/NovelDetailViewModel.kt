package com.example.yomu.ui.novel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.yomu.data.entities.Chapter
import com.example.yomu.data.entities.Novel
import com.example.yomu.repository.NovelRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class NovelDetailViewModel @Inject constructor(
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
                        // This case can happen if the novel is not in the library yet.
                        // We should use the initial novel data passed to the activity.
                        // The activity now calls this, but we should also handle the case where the novel is passed directly.
                    }
                    _isLoading.value = false
                }
            } catch (e: Exception) {
                _isLoading.value = false
                _error.value = e.message ?: "An error occurred"
            }
        }
    }
    
    // This method is called from the activity with the novel from the intent.
    // It allows the UI to show initial data while we check the database.
    fun setInitialNovel(novel: Novel) {
        _novel.value = novel
        loadNovelDetails(novel.id)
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
                    novelRepository.addNovelToLibrary(currentNovel)
                } else {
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
                
                val content = novelRepository.getChapterContent(chapter.url, novel.sourceId)
                
                if (content.isNotEmpty()) {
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
} 