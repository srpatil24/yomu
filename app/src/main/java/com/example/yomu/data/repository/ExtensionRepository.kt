package com.example.yomu.data.repository

import com.example.yomu.data.dao.ExtensionDao
import com.example.yomu.data.entities.Extension
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ExtensionRepository @Inject constructor(
    private val extensionDao: ExtensionDao
) {
    
    fun getAllExtensions(): Flow<List<Extension>> = extensionDao.getAllExtensions()
    
    fun getEnabledExtensions(): Flow<List<Extension>> = extensionDao.getEnabledExtensions()
    
    suspend fun getExtensionById(extensionId: String): Extension? = 
        extensionDao.getExtensionById(extensionId)
    
    fun getExtensionByIdFlow(extensionId: String): Flow<Extension?> = 
        extensionDao.getExtensionByIdFlow(extensionId)
    
    fun getExtensionsByLanguage(language: String): Flow<List<Extension>> = 
        extensionDao.getExtensionsByLanguage(language)
    
    suspend fun insertExtension(extension: Extension) = 
        extensionDao.insertExtension(extension)
    
    suspend fun insertExtensions(extensions: List<Extension>) = 
        extensionDao.insertExtensions(extensions)
    
    suspend fun updateExtension(extension: Extension) = 
        extensionDao.updateExtension(extension)
    
    suspend fun updateExtensionStatus(extensionId: String, isEnabled: Boolean) = 
        extensionDao.updateExtensionStatus(extensionId, isEnabled)
    
    suspend fun updateExtensionVersion(extensionId: String, version: String) = 
        extensionDao.updateExtensionVersion(extensionId, version)
    
    suspend fun deleteExtension(extension: Extension) = 
        extensionDao.deleteExtension(extension)
    
    suspend fun deleteExtensionById(extensionId: String) = 
        extensionDao.deleteExtensionById(extensionId)
} 