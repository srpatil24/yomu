package com.example.yomu.data.dao

import androidx.lifecycle.LiveData
import androidx.room.*
import com.example.yomu.data.entities.Novel
import kotlinx.coroutines.flow.Flow

@Dao
interface NovelDao {
    
    @Query("SELECT * FROM novels ORDER BY dateAdded DESC")
    fun getAllNovels(): Flow<List<Novel>>
    
    @Query("SELECT * FROM novels WHERE isBookmarked = 1 ORDER BY lastReadTimestamp DESC")
    fun getBookmarkedNovels(): Flow<List<Novel>>
    
    @Query("SELECT * FROM novels WHERE lastReadTimestamp > 0 ORDER BY lastReadTimestamp DESC LIMIT 20")
    fun getRecentlyReadNovels(): Flow<List<Novel>>
    
    @Query("SELECT * FROM novels WHERE id = :novelId")
    suspend fun getNovelById(novelId: String): Novel?
    
    @Query("SELECT * FROM novels WHERE id = :novelId")
    fun getNovelByIdFlow(novelId: String): Flow<Novel?>
    
    @Query("SELECT * FROM novels WHERE sourceId = :sourceId")
    fun getNovelsBySource(sourceId: String): Flow<List<Novel>>
    
    @Query("SELECT * FROM novels WHERE title LIKE '%' || :query || '%' OR author LIKE '%' || :query || '%'")
    fun searchNovels(query: String): Flow<List<Novel>>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNovel(novel: Novel)
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNovels(novels: List<Novel>)
    
    @Update
    suspend fun updateNovel(novel: Novel)
    
    @Query("UPDATE novels SET isBookmarked = :isBookmarked WHERE id = :novelId")
    suspend fun updateBookmarkStatus(novelId: String, isBookmarked: Boolean)
    
    @Query("UPDATE novels SET lastChapterRead = :chapterNumber, lastReadTimestamp = :timestamp WHERE id = :novelId")
    suspend fun updateReadingProgress(novelId: String, chapterNumber: Int, timestamp: Long)
    
    @Query("UPDATE novels SET totalChapters = :totalChapters WHERE id = :novelId")
    suspend fun updateTotalChapters(novelId: String, totalChapters: Int)
    
    @Delete
    suspend fun deleteNovel(novel: Novel)
    
    @Query("DELETE FROM novels WHERE id = :novelId")
    suspend fun deleteNovelById(novelId: String)
    
    @Query("DELETE FROM novels WHERE isBookmarked = 0 AND lastReadTimestamp = 0")
    suspend fun deleteUnreadNovels()
    
    @Query("SELECT * FROM novels WHERE url = :novelUrl LIMIT 1")
    suspend fun getNovelByUrl(novelUrl: String): Novel?

    @Query("SELECT * FROM novels WHERE isBookmarked = 1")
    suspend fun getAllBookmarkedOnce(): List<Novel>

    @Query("SELECT * FROM novels WHERE isBookmarked = 1")
    suspend fun getBookmarkedNovelsOnce(): List<Novel>

    @Query("DELETE FROM novels WHERE sourceId = :sourceId")
    suspend fun deleteNovelsBySource(sourceId: String)
} 