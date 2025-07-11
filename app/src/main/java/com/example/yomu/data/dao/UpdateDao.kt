package com.example.yomu.data.dao

import androidx.room.*
import com.example.yomu.data.entities.UpdateEntry
import kotlinx.coroutines.flow.Flow

@Dao
interface UpdateDao {
    
    @Query("SELECT * FROM update_entries ORDER BY dateFound DESC")
    fun getAllUpdates(): Flow<List<UpdateEntry>>
    
    @Query("SELECT * FROM update_entries WHERE dateFound >= :cutoffDate ORDER BY dateFound DESC")
    fun getRecentUpdates(cutoffDate: Long): Flow<List<UpdateEntry>>
    
    @Query("SELECT MAX(dateFound) FROM update_entries")
    suspend fun getLastUpdateTimestamp(): Long?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUpdate(updateEntry: UpdateEntry)
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUpdates(updateEntries: List<UpdateEntry>)
    
    @Query("DELETE FROM update_entries WHERE dateFound < :cutoffDate")
    suspend fun deleteOldUpdates(cutoffDate: Long)
    
    @Query("DELETE FROM update_entries WHERE novelId = :novelId")
    suspend fun deleteUpdatesByNovel(novelId: String)
    
    @Query("DELETE FROM update_entries")
    suspend fun clearAllUpdates()
    
    @Query("SELECT COUNT(*) FROM update_entries WHERE dateFound >= :cutoffDate")
    suspend fun getUpdateCountSince(cutoffDate: Long): Int
} 