package com.example.yomu.workers

import android.content.Context
import android.util.Log
import androidx.work.*
import com.example.yomu.data.entities.Chapter
import com.example.yomu.data.entities.Novel
import com.example.yomu.repository.NovelRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class ChapterDownloadWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val novelRepository: NovelRepository
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val novelId = inputData.getString(KEY_NOVEL_ID) ?: return@withContext Result.failure()
        val chapterIds = inputData.getStringArray(KEY_CHAPTER_IDS) ?: return@withContext Result.failure()
        
        try {
            val novel = novelRepository.getNovelByIdOnce(novelId) ?: return@withContext Result.failure()
            
            var successCount = 0
            for (chapterId in chapterIds) {
                try {
                    val chapter = novelRepository.getChapterById(chapterId)
                    if (chapter != null && chapter.content.isEmpty()) {
                        val content = novelRepository.getChapterContent(chapter.url, novel.sourceId)
                        if (content.isNotEmpty()) {
                            novelRepository.updateChapterContent(chapter.id, content)
                            successCount++
                            
                            // Update progress
                            setProgress(workDataOf(
                                PROGRESS_CURRENT to successCount,
                                PROGRESS_TOTAL to chapterIds.size
                            ))
                        }
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to download chapter $chapterId", e)
                }
            }
            
            if (successCount > 0) {
                Result.success()
            } else {
                Result.failure()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Chapter download failed", e)
            Result.failure()
        }
    }

    companion object {
        private const val TAG = "ChapterDownloadWorker"
        const val KEY_NOVEL_ID = "novel_id"
        const val KEY_CHAPTER_IDS = "chapter_ids"
        const val PROGRESS_CURRENT = "progress_current"
        const val PROGRESS_TOTAL = "progress_total"
        
        fun startDownload(context: Context, novelId: String, chapterIds: List<String>): String {
            val workRequest = OneTimeWorkRequestBuilder<ChapterDownloadWorker>()
                .setInputData(workDataOf(
                    KEY_NOVEL_ID to novelId,
                    KEY_CHAPTER_IDS to chapterIds.toTypedArray()
                ))
                .build()
                
            WorkManager.getInstance(context).enqueue(workRequest)
            return workRequest.id.toString()
        }
    }
}

/**
 * Manager for scheduling and controlling chapter downloads
 */
class DownloadManager(
    private val context: Context,
    private val repository: NovelRepository
) {
    
    private val workManager = WorkManager.getInstance(context)
    
    fun downloadChaptersForNovel(novelId: String, chapterIds: List<String>) {
        ChapterDownloadWorker.startDownload(
            context = context,
            novelId = novelId,
            chapterIds = chapterIds
        )
    }
    
    fun cancelDownload(workId: String) {
        workManager.cancelWorkById(java.util.UUID.fromString(workId))
    }
    
    fun getDownloadProgress(workId: String) = 
        workManager.getWorkInfoByIdLiveData(java.util.UUID.fromString(workId))
} 