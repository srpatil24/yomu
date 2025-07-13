package com.example.yomu.data.dao

import androidx.room.*
import com.example.yomu.data.entities.Chapter
import kotlinx.coroutines.flow.Flow

@Dao
interface ChapterDao {
    
    @Query("SELECT * FROM chapters WHERE novelId = :novelId ORDER BY chapterNumber ASC")
    fun getChaptersByNovelId(novelId: String): Flow<List<Chapter>>
    
    @Query("SELECT * FROM chapters WHERE novelId = :novelId ORDER BY chapterNumber ASC")
    suspend fun getChaptersByNovelIdOnce(novelId: String): List<Chapter>
    
    @Query("SELECT * FROM chapters WHERE id = :chapterId")
    suspend fun getChapterById(chapterId: String): Chapter?
    
    @Query("SELECT * FROM chapters WHERE novelId = :novelId AND chapterNumber = :chapterNumber")
    suspend fun getChapterByNumber(novelId: String, chapterNumber: Int): Chapter?
    
    @Query("SELECT * FROM chapters WHERE novelId = :novelId AND content != '' ORDER BY chapterNumber ASC")
    fun getDownloadedChapters(novelId: String): Flow<List<Chapter>>
    
    @Query("SELECT * FROM chapters WHERE isDownloaded = 1")
    fun getAllDownloadedChapters(): Flow<List<Chapter>>
    
    @Query("SELECT COUNT(*) FROM chapters WHERE novelId = :novelId")
    suspend fun getChapterCount(novelId: String): Int
    
    @Query("SELECT COUNT(*) FROM chapters WHERE novelId = :novelId AND isDownloaded = 1")
    suspend fun getDownloadedChapterCount(novelId: String): Int
    
    @Query("SELECT COUNT(*) FROM chapters WHERE novelId = :novelId AND isRead = 0")
    suspend fun getUnreadChapterCount(novelId: String): Int
    
    @Query("SELECT * FROM chapters WHERE novelId = :novelId AND chapterNumber > :fromChapter ORDER BY chapterNumber ASC LIMIT :limit")
    suspend fun getChaptersToDownload(novelId: String, fromChapter: Int, limit: Int): List<Chapter>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChapter(chapter: Chapter)
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChapters(chapters: List<Chapter>)
    
    @Update
    suspend fun updateChapter(chapter: Chapter)
    
    @Query("UPDATE chapters SET content = :content WHERE id = :chapterId")
    suspend fun updateChapterContent(chapterId: String, content: String)
    
    @Query("UPDATE chapters SET scrollPosition = :scrollPosition WHERE id = :chapterId")
    suspend fun updateScrollPosition(chapterId: String, scrollPosition: Int)
    
    @Query("UPDATE chapters SET isDownloaded = 0, content = '' WHERE id = :chapterId")
    suspend fun removeChapterContent(chapterId: String)
    
    @Query("UPDATE chapters SET isDownloaded = 0, content = '' WHERE novelId = :novelId AND isDownloaded = 1")
    suspend fun clearDownloadsByNovel(novelId: String)

    // --- Read status helpers ---
    @Query("UPDATE chapters SET isRead = :isRead WHERE id = :chapterId")
    suspend fun setChapterReadStatus(chapterId: String, isRead: Boolean)

    @Query("UPDATE chapters SET isRead = :isRead WHERE id IN (:chapterIds)")
    suspend fun setChaptersReadStatus(chapterIds: List<String>, isRead: Boolean)
    
    @Delete
    suspend fun deleteChapter(chapter: Chapter)
    
    @Query("DELETE FROM chapters WHERE novelId = :novelId")
    suspend fun deleteChaptersByNovelId(novelId: String)
    
    @Query("DELETE FROM chapters WHERE novelId = :novelId AND isDownloaded = 0")
    suspend fun deleteUndownloadedChapters(novelId: String)

    @Query("UPDATE chapters SET content = :content, isDownloaded = 1, dateDownloaded = :timestamp WHERE id = :chapterId")
    suspend fun markChapterDownloaded(chapterId: String, content: String, timestamp: Long)
    
    @Query("UPDATE chapters SET content = :content WHERE id = :chapterId")
    suspend fun updateChapterContentWithoutDownload(chapterId: String, content: String)
} 