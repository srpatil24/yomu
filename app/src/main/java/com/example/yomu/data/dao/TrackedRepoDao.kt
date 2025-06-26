package com.example.yomu.data.dao

import androidx.room.*
import com.example.yomu.data.entities.TrackedRepo
import kotlinx.coroutines.flow.Flow

@Dao
interface TrackedRepoDao {
    @Query("SELECT * FROM tracked_repo")
    fun getAll(): Flow<List<TrackedRepo>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(repo: TrackedRepo)

    @Delete
    suspend fun delete(repo: TrackedRepo)
} 