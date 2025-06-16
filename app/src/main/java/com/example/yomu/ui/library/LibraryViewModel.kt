package com.example.yomu.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.yomu.data.entities.Novel
import com.example.yomu.repository.NovelRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val novelRepository: NovelRepository
) : ViewModel() {

    private val _libraryNovels = MutableStateFlow<List<Novel>>(emptyList())
    val libraryNovels = _libraryNovels.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    init {
        fetchLibraryNovels()
    }

    private fun fetchLibraryNovels() {
        viewModelScope.launch {
            _isLoading.value = true
            novelRepository.getBookmarkedNovels().collectLatest {
                _libraryNovels.value = it
                _isLoading.value = false
            }
        }
    }

    fun refreshLibrary() {
        fetchLibraryNovels()
    }

    fun removeFromLibrary(novel: Novel) {
        viewModelScope.launch {
            novelRepository.updateNovel(novel.copy(isBookmarked = false))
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