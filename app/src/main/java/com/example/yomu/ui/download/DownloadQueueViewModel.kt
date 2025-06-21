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

@HiltViewModel
class DownloadQueueViewModel @Inject constructor(
    private val downloadTaskDao: DownloadTaskDao
) : ViewModel() {
    val tasks: StateFlow<List<DownloadTask>> = downloadTaskDao.getAllTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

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
} 