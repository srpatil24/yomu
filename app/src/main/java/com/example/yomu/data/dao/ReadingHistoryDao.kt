package com.example.yomu.data.dao

import androidx.room.*
import com.example.yomu.data.entities.ReadingHistory
import kotlinx.coroutines.flow.Flow

@Dao
interface ReadingHistoryDao {
    
    @Query("SELECT * FROM reading_history ORDER BY timestamp DESC")
    fun getAllHistory(): Flow<List<ReadingHistory>>
    
    @Query("SELECT * FROM reading_history WHERE novelId = :novelId ORDER BY timestamp DESC")
    fun getHistoryByNovelId(novelId: String): Flow<List<ReadingHistory>>
    
    @Query("SELECT * FROM reading_history WHERE novelId = :novelId ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLastReadingSession(novelId: String): ReadingHistory?
    
    @Query("SELECT * FROM reading_history ORDER BY timestamp DESC LIMIT 50")
    fun getRecentHistory(): Flow<List<ReadingHistory>>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(history: ReadingHistory)
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistoryList(historyList: List<ReadingHistory>)
    
    @Update
    suspend fun updateHistory(history: ReadingHistory)
    
    @Delete
    suspend fun deleteHistory(history: ReadingHistory)
    
    @Query("DELETE FROM reading_history WHERE novelId = :novelId")
    suspend fun deleteHistoryByNovelId(novelId: String)
    
    @Query("DELETE FROM reading_history WHERE timestamp < :cutoffTime")
    suspend fun deleteOldHistory(cutoffTime: Long)
    
    @Query("DELETE FROM reading_history")
    suspend fun clearAllHistory()
} 