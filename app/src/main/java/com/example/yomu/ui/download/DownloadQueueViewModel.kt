package com.example.yomu.ui.download

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.yomu.data.dao.DownloadTaskDao
import com.example.yomu.data.entities.DownloadTask
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.map

@HiltViewModel
class DownloadQueueViewModel @Inject constructor(
    private val downloadTaskDao: DownloadTaskDao,
    private val repository: com.example.yomu.repository.NovelRepository
) : ViewModel() {
    val tasks: StateFlow<List<DownloadTask>> = downloadTaskDao.getAllTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // True when every task is paused (and at least one task exists)
    val isPaused: StateFlow<Boolean> = tasks
        .map { list -> list.isNotEmpty() && list.all { it.status == DownloadTask.STATUS_PAUSED } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    fun clearQueue() {
        viewModelScope.launch {
            downloadTaskDao.clearQueue()
        }
    }

    fun pauseDownloads() {
        viewModelScope.launch {
            downloadTaskDao.pauseAll()
        }
    }

    fun resumeDownloads() {
        viewModelScope.launch {
            downloadTaskDao.resumeAll()
            // schedule workers for extensions that now have queued tasks
            val extIds = downloadTaskDao.getExtensionIdsWithQueuedTasks()
            extIds.forEach { repository.scheduleWorkerForExtension(it) }
        }
    }
} 