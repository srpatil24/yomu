package com.example.yomu.workers

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.*
import com.example.yomu.data.dao.ChapterDao
import com.example.yomu.data.dao.NovelDao
import com.example.yomu.extensions.ExtensionManager
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.delay
import java.util.concurrent.TimeUnit

@HiltWorker
class ChapterDownloadWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val novelDao: NovelDao,
    private val chapterDao: ChapterDao,
    private val extensionManager: ExtensionManager
) : CoroutineWorker(context, workerParams) {
    
    companion object {
        const val WORK_NAME = "chapter_download_work"
        const val KEY_NOVEL_ID = "novel_id"
        const val KEY_CHAPTERS_TO_DOWNLOAD = "chapters_to_download"
        const val KEY_FROM_CHAPTER = "from_chapter"
        
        fun enqueueDownload(
            context: Context,
            novelId: String,
            chaptersToDownload: Int = 5,
            fromChapter: Int = 0
        ) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.UNMETERED) // Wi-Fi only
                .setRequiresBatteryNotLow(true)
                .build()
            
            val inputData = Data.Builder()
                .putString(KEY_NOVEL_ID, novelId)
                .putInt(KEY_CHAPTERS_TO_DOWNLOAD, chaptersToDownload)
                .putInt(KEY_FROM_CHAPTER, fromChapter)
                .build()
            
            val downloadWork = OneTimeWorkRequestBuilder<ChapterDownloadWorker>()
                .setConstraints(constraints)
                .setInputData(inputData)
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    30,
                    TimeUnit.SECONDS
                )
                .build()
            
            WorkManager.getInstance(context)
                .enqueueUniqueWork(
                    "$WORK_NAME-$novelId",
                    ExistingWorkPolicy.REPLACE,
                    downloadWork
                )
        }
    }
    
    override suspend fun doWork(): Result {
        return try {
            val novelId = inputData.getString(KEY_NOVEL_ID) ?: return Result.failure()
            val chaptersToDownload = inputData.getInt(KEY_CHAPTERS_TO_DOWNLOAD, 5)
            val fromChapter = inputData.getInt(KEY_FROM_CHAPTER, 0)
            
            val novel = novelDao.getNovelById(novelId) ?: return Result.failure()
            
            // Get chapters that need to be downloaded
            val chaptersToDownloadList = chapterDao.getChaptersToDownload(
                novelId = novelId,
                fromChapter = fromChapter,
                limit = chaptersToDownload
            )
            
            if (chaptersToDownloadList.isEmpty()) {
                return Result.success()
            }
            
            val extensionSource = extensionManager.getExtensionSource(novel.sourceId)
                ?: return Result.failure()
            
            var downloadedCount = 0
            var failedCount = 0
            
            for (chapter in chaptersToDownloadList) {
                try {
                    if (isStopped) {
                        break
                    }
                    
                    // Update progress
                    setProgressAsync(
                        Data.Builder()
                            .putInt("downloaded", downloadedCount)
                            .putInt("total", chaptersToDownloadList.size)
                            .putString("current_chapter", chapter.title)
                            .build()
                    )
                    
                    // Download chapter content
                    val content = extensionSource.getChapterContent(chapter.url)
                    
                    if (content.isNotEmpty()) {
                        val wordCount = content.split("\\s+".toRegex()).size
                        chapterDao.updateChapterContent(
                            chapterId = chapter.id,
                            content = content,
                            downloadDate = System.currentTimeMillis(),
                            wordCount = wordCount
                        )
                        downloadedCount++
                    } else {
                        failedCount++
                    }
                    
                    // Throttle requests to avoid being blocked
                    delay(3000) // 3 seconds between downloads
                    
                } catch (e: Exception) {
                    e.printStackTrace()
                    failedCount++
                    
                    // If too many failures, stop the work
                    if (failedCount > chaptersToDownloadList.size / 2) {
                        break
                    }
                }
            }
            
            // Update novel's last chapter read if we downloaded from current position
            if (fromChapter == novel.lastChapterRead && downloadedCount > 0) {
                novelDao.updateReadingProgress(
                    novelId = novelId,
                    chapterNumber = novel.lastChapterRead,
                    timestamp = System.currentTimeMillis()
                )
            }
            
            if (downloadedCount > 0) {
                Result.success()
            } else {
                Result.retry()
            }
            
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure()
        }
    }
}

/**
 * Manager for scheduling and controlling chapter downloads
 */
class DownloadManager @AssistedInject constructor(
    private val context: Context,
    private val novelDao: NovelDao,
    private val chapterDao: ChapterDao
) {
    
    fun schedulePeriodicDownloads() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.UNMETERED)
            .setRequiresBatteryNotLow(true)
            .setRequiresDeviceIdle(true)
            .build()
        
        val periodicWork = PeriodicWorkRequestBuilder<PeriodicDownloadWorker>(
            repeatInterval = 6,
            repeatIntervalTimeUnit = TimeUnit.HOURS
        )
            .setConstraints(constraints)
            .build()
        
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(
                "periodic_downloads",
                ExistingPeriodicWorkPolicy.UPDATE,
                periodicWork
            )
    }
    
    fun downloadChaptersForNovel(novelId: String, count: Int = 5) {
        ChapterDownloadWorker.enqueueDownload(
            context = context,
            novelId = novelId,
            chaptersToDownload = count
        )
    }
    
    fun cancelDownloads(novelId: String) {
        WorkManager.getInstance(context)
            .cancelUniqueWork("${ChapterDownloadWorker.WORK_NAME}-$novelId")
    }
    
    fun cancelAllDownloads() {
        WorkManager.getInstance(context)
            .cancelAllWorkByTag(ChapterDownloadWorker.WORK_NAME)
    }
}

@HiltWorker
class PeriodicDownloadWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val novelDao: NovelDao,
    private val chapterDao: ChapterDao
) : CoroutineWorker(context, workerParams) {
    
    override suspend fun doWork(): Result {
        return try {
            // Get bookmarked novels
            val bookmarkedNovels = novelDao.getBookmarkedNovels()
            
            // For each novel, check if we need to download more chapters
            // This is a simplified implementation - you might want to add more logic
            // based on user preferences, reading progress, etc.
            
            Result.success()
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure()
        }
    }
} 