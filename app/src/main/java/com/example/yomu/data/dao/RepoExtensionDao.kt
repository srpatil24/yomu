package com.example.yomu.data.dao

import androidx.room.*
import com.example.yomu.data.entities.RepoExtensionCrossRef

@Dao
interface RepoExtensionDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(ref: RepoExtensionCrossRef)

    @Query("DELETE FROM repo_extension WHERE repoUrl = :repoUrl")
    suspend fun deleteByRepo(repoUrl: String)

    @Query("DELETE FROM repo_extension WHERE extensionId = :extensionId")
    suspend fun deleteByExtension(extensionId: String)

    @Query("SELECT extensionId FROM repo_extension WHERE repoUrl = :repoUrl")
    suspend fun getExtensionIdsForRepo(repoUrl: String): List<String>
} 