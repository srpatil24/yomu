package com.example.yomu.data.dao

import androidx.room.*
import com.example.yomu.data.entities.DownloadTask
import kotlinx.coroutines.flow.Flow

@Dao
interface DownloadTaskDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: DownloadTask)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tasks: List<DownloadTask>)

    @Query("SELECT * FROM download_queue ORDER BY addedAt ASC")
    fun getAllTasks(): Flow<List<DownloadTask>>

    @Query("SELECT * FROM download_queue WHERE extensionId = :extId AND status = :status ORDER BY addedAt ASC LIMIT 1")
    suspend fun getNextQueued(extId: String, status: Int = DownloadTask.STATUS_QUEUED): DownloadTask?

    @Update
    suspend fun update(task: DownloadTask)

    @Delete
    suspend fun delete(task: DownloadTask)

    @Query("DELETE FROM download_queue WHERE novelId = :novelId")
    suspend fun deleteByNovel(novelId: String)

    @Query("DELETE FROM download_queue")
    suspend fun clearQueue()

    // --- Helpers ---

    @Query("SELECT chapterId FROM download_queue")
    suspend fun getAllQueuedChapterIds(): List<String>

    @Query("SELECT COUNT(*) FROM download_queue WHERE chapterId = :chapterId AND status IN (:queued, :downloading, :paused)")
    suspend fun countActiveByChapter(
        chapterId: String,
        queued: Int = DownloadTask.STATUS_QUEUED,
        downloading: Int = DownloadTask.STATUS_DOWNLOADING,
        paused: Int = DownloadTask.STATUS_PAUSED
    ): Int

    @Query("SELECT chapterId FROM download_queue WHERE novelId = :novelId")
    fun getChapterIdsByNovel(novelId: String): Flow<List<String>>

    @Query("UPDATE download_queue SET status = :pausedStatus WHERE status = :queuedStatus")
    suspend fun pauseAll(
        queuedStatus: Int = DownloadTask.STATUS_QUEUED,
        pausedStatus: Int = DownloadTask.STATUS_PAUSED
    )

    @Query("UPDATE download_queue SET status = :queuedStatus WHERE status = :pausedStatus")
    suspend fun resumeAll(
        pausedStatus: Int = DownloadTask.STATUS_PAUSED,
        queuedStatus: Int = DownloadTask.STATUS_QUEUED
    )

    @Query("SELECT DISTINCT extensionId FROM download_queue WHERE status = :queuedStatus")
    suspend fun getExtensionIdsWithQueuedTasks(queuedStatus: Int = DownloadTask.STATUS_QUEUED): List<String>
} 