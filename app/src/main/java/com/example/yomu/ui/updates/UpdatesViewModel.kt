package com.example.yomu.ui.updates

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.yomu.data.entities.UpdateEntry
import com.example.yomu.repository.NovelRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

@HiltViewModel
class UpdatesViewModel @Inject constructor(
    private val novelRepository: NovelRepository
) : ViewModel() {

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    // Get all recent updates
    val recentUpdates: StateFlow<List<UpdateEntry>> = novelRepository.getRecentUpdates()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Last library update timestamp
    private val _lastUpdateTimestamp = MutableStateFlow<Long?>(null)
    val lastUpdateTimestamp: StateFlow<Long?> = _lastUpdateTimestamp.asStateFlow()

    // Formatted last update string
    val lastUpdateText: StateFlow<String> = lastUpdateTimestamp.map { timestamp ->
        if (timestamp != null) {
            val dateFormat = SimpleDateFormat("MMM dd, yyyy 'at' HH:mm", Locale.getDefault())
            "Library last updated: ${dateFormat.format(Date(timestamp))}"
        } else {
            "Library has not been updated yet"
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "Loading...")

    // Grouped updates by date
    val groupedUpdates: StateFlow<Map<String, List<UpdateEntry>>> = recentUpdates.map { updates ->
        if (updates.isEmpty()) {
            emptyMap()
        } else {
            val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
            updates.groupBy { update ->
                dateFormat.format(Date(update.dateFound))
            }.toSortedMap { date1, date2 ->
                // Sort dates in descending order (newest first)
                val format = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
                val d1 = format.parse(date1) ?: Date(0)
                val d2 = format.parse(date2) ?: Date(0)
                d2.compareTo(d1)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    init {
        loadLastUpdateTimestamp()
    }

    private fun loadLastUpdateTimestamp() {
        viewModelScope.launch {
            try {
                val timestamp = novelRepository.getLastLibraryUpdateTimestamp()
                _lastUpdateTimestamp.value = timestamp
            } catch (e: Exception) {
                _error.value = "Failed to load last update timestamp"
            }
        }
    }

    fun refreshLibrary() {
        if (_isRefreshing.value) {
            _error.value = "Library update already in progress"
            return
        }

        viewModelScope.launch {
            _isRefreshing.value = true
            _error.value = null

            try {
                val result = novelRepository.refreshLibrary { processed, total ->
                    // Progress callback - we could update UI here if needed
                }

                if (result.isFailure) {
                    _error.value = result.exceptionOrNull()?.message ?: "Library update failed"
                } else {
                    _error.value = null
                    // Reload last update timestamp
                    loadLastUpdateTimestamp()
                }
            } catch (e: Exception) {
                _error.value = e.message ?: "Library update failed"
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    fun downloadChapter(chapterId: String) {
        viewModelScope.launch {
            try {
                novelRepository.downloadSingleChapter(chapterId)
            } catch (e: Exception) {
                _error.value = "Failed to download chapter: ${e.message}"
            }
        }
    }

    suspend fun isChapterDownloaded(chapterId: String): Boolean {
        return try {
            val chapter = novelRepository.getChapterById(chapterId)
            chapter?.isDownloaded == true
        } catch (e: Exception) {
            false
        }
    }

    fun deleteChapterDownload(chapterId: String) {
        viewModelScope.launch {
            try {
                novelRepository.removeChapterDownload(chapterId)
            } catch (e: Exception) {
                _error.value = "Failed to delete chapter: ${e.message}"
            }
        }
    }

    fun clearError() {
        _error.value = null
    }
} 