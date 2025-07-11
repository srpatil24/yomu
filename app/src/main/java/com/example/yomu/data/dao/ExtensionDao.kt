package com.example.yomu.data.dao

import androidx.room.*
import com.example.yomu.data.entities.Extension
import kotlinx.coroutines.flow.Flow

@Dao
interface ExtensionDao {
    
    @Query("SELECT * FROM extensions ORDER BY isPinned DESC, name ASC")
    fun getAllExtensions(): Flow<List<Extension>>
    
    @Query("SELECT * FROM extensions WHERE isActive = 1 ORDER BY isPinned DESC, name ASC")
    fun getEnabledExtensions(): Flow<List<Extension>>
    
    @Query("SELECT * FROM extensions WHERE isPinned = 1 ORDER BY name ASC")
    fun getPinnedExtensions(): Flow<List<Extension>>
    
    @Query("SELECT * FROM extensions WHERE id = :extensionId")
    suspend fun getExtensionById(extensionId: String): Extension?
    
    @Query("SELECT * FROM extensions WHERE id = :extensionId")
    fun getExtensionByIdFlow(extensionId: String): Flow<Extension?>
    
    @Query("SELECT * FROM extensions WHERE lang = :language ORDER BY name ASC")
    fun getExtensionsByLanguage(language: String): Flow<List<Extension>>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExtension(extension: Extension)
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExtensions(extensions: List<Extension>)
    
    @Update
    suspend fun updateExtension(extension: Extension)
    
    @Query("UPDATE extensions SET isActive = :isEnabled WHERE id = :extensionId")
    suspend fun updateExtensionStatus(extensionId: String, isEnabled: Boolean)
    
    @Query("UPDATE extensions SET isPinned = :isPinned WHERE id = :extensionId")
    suspend fun updateExtensionPinStatus(extensionId: String, isPinned: Boolean)
    
    @Query("UPDATE extensions SET version = :version WHERE id = :extensionId")
    suspend fun updateExtensionVersion(extensionId: String, version: String)
    
    @Delete
    suspend fun deleteExtension(extension: Extension)
    
    @Query("DELETE FROM extensions WHERE id = :extensionId")
    suspend fun deleteExtensionById(extensionId: String)
} 