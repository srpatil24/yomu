package com.example.yomu.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.yomu.data.dao.DownloadTaskDao
import com.example.yomu.data.entities.DownloadTask
import com.example.yomu.repository.NovelRepository
import com.example.yomu.util.DownloadSettings
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.delay
import kotlin.random.Random

@HiltWorker
class DownloadWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val downloadTaskDao: DownloadTaskDao,
    private val repository: NovelRepository,
    private val downloadSettingsManager: com.example.yomu.util.DownloadSettingsManager
) : CoroutineWorker(appContext, params) {

    companion object {
        const val KEY_EXTENSION_ID = "extension_id"
    }

    override suspend fun doWork(): Result {
        val extId = inputData.getString(KEY_EXTENSION_ID) ?: return Result.success()
        
        // Check if downloads are paused or restricted by WiFi-only setting
        if (DownloadSettings.isPaused(applicationContext) || !downloadSettingsManager.isDownloadAllowed()) {
            return Result.success()
        }

        while (true) {
            val task = downloadTaskDao.getNextQueued(extId) ?: break
            task.status = DownloadTask.STATUS_DOWNLOADING
            downloadTaskDao.update(task)
            try {
                // Random human delay 1-3 seconds
                delay(Random.nextLong(1000, 3000))
                val chapter = repository.getChapterById(task.chapterId)
                val novel = repository.getNovelByIdOnce(task.novelId)
                val chapterContent = if (chapter != null && novel != null) {
                    repository.getChapterContent(chapter.url, novel.sourceId)
                } else ""
                if (chapterContent.isNotEmpty()) {
                    repository.updateChapterContent(task.chapterId, chapterContent)
                    // mark success then remove from queue
                    task.status = DownloadTask.STATUS_SUCCESS
                    downloadTaskDao.update(task)
                    downloadTaskDao.delete(task)
                } else throw Exception("Empty content")
            } catch (e: Exception) {
                // Block / error handling
                task.status = DownloadTask.STATUS_PAUSED
                downloadTaskDao.update(task)
                // wait 2 minutes and retry later
                return Result.retry()
            }
        }
        return Result.success()
    }
} 