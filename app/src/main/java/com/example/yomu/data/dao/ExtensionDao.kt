package com.example.yomu.data.dao

import androidx.room.*
import com.example.yomu.data.entities.ExtensionInfo
import kotlinx.coroutines.flow.Flow

@Dao
interface ExtensionDao {
    
    @Query("SELECT * FROM extensions ORDER BY name ASC")
    fun getAllExtensions(): Flow<List<ExtensionInfo>>
    
    @Query("SELECT * FROM extensions WHERE isEnabled = 1 ORDER BY name ASC")
    fun getEnabledExtensions(): Flow<List<ExtensionInfo>>
    
    @Query("SELECT * FROM extensions WHERE id = :extensionId")
    suspend fun getExtensionById(extensionId: String): ExtensionInfo?
    
    @Query("SELECT * FROM extensions WHERE id = :extensionId")
    fun getExtensionByIdFlow(extensionId: String): Flow<ExtensionInfo?>
    
    @Query("SELECT * FROM extensions WHERE language = :language ORDER BY name ASC")
    fun getExtensionsByLanguage(language: String): Flow<List<ExtensionInfo>>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExtension(extension: ExtensionInfo)
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExtensions(extensions: List<ExtensionInfo>)
    
    @Update
    suspend fun updateExtension(extension: ExtensionInfo)
    
    @Query("UPDATE extensions SET isEnabled = :isEnabled WHERE id = :extensionId")
    suspend fun updateExtensionStatus(extensionId: String, isEnabled: Boolean)
    
    @Query("UPDATE extensions SET version = :version, lastUpdated = :timestamp WHERE id = :extensionId")
    suspend fun updateExtensionVersion(extensionId: String, version: String, timestamp: Long)
    
    @Delete
    suspend fun deleteExtension(extension: ExtensionInfo)
    
    @Query("DELETE FROM extensions WHERE id = :extensionId")
    suspend fun deleteExtensionById(extensionId: String)
} 