package com.example.yomu.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.yomu.data.entities.Novel
import com.example.yomu.repository.NovelRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val repository: NovelRepository
) : ViewModel() {

    private val _items = MutableStateFlow<List<HistoryItem>>(emptyList())
    val items: StateFlow<List<HistoryItem>> = _items.asStateFlow()

    init {
        loadHistory()
    }

    private fun loadHistory() {
        viewModelScope.launch {
            repository.getRecentHistory().collectLatest { list ->
                // map to most recent per novelId
                val map = linkedMapOf<String, HistoryItem>()
                for (history in list.sortedByDescending { it.timestamp }) {
                    if (!map.containsKey(history.novelId)) {
                        val novel = repository.getNovelByIdOnce(history.novelId)
                        if (novel != null) {
                            map[history.novelId] = HistoryItem(novel, history.chapterNumber)
                        }
                    }
                }
                _items.value = map.values.toList()
            }
        }
    }

    fun deleteEntry(novelId: String) {
        viewModelScope.launch {
            repository.deleteHistoryByNovelId(novelId)
        }
    }

    fun clearAll() {
        viewModelScope.launch {
            repository.clearAllHistory()
        }
    }
}

data class HistoryItem(val novel: Novel, val lastChapter: Int) 