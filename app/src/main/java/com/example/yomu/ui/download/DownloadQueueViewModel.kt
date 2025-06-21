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
import com.example.yomu.util.DownloadSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow

@HiltViewModel
class DownloadQueueViewModel @Inject constructor(
    private val downloadTaskDao: DownloadTaskDao,
    private val repository: com.example.yomu.repository.NovelRepository,
    @ApplicationContext private val appContext: Context
) : ViewModel() {
    val tasks: StateFlow<List<DownloadTask>> = downloadTaskDao.getAllTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _paused = MutableStateFlow(DownloadSettings.isPaused(appContext))
    val isPaused: StateFlow<Boolean> = _paused

    fun clearQueue() {
        viewModelScope.launch {
            downloadTaskDao.clearQueue()
        }
    }

    fun pauseDownloads() {
        viewModelScope.launch {
            _paused.value = true
            DownloadSettings.setPaused(appContext, true)
            downloadTaskDao.pauseAll()
        }
    }

    fun resumeDownloads() {
        viewModelScope.launch {
            _paused.value = false
            DownloadSettings.setPaused(appContext, false)
            downloadTaskDao.resumeAll()
            // schedule workers for extensions that now have queued tasks
            val extIds = downloadTaskDao.getExtensionIdsWithQueuedTasks()
            extIds.forEach { repository.scheduleWorkerForExtension(it) }
        }
    }
} 