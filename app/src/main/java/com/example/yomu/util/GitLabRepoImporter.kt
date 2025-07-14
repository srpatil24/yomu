package com.example.yomu.util

import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Singleton
class GitLabRepoImporter @Inject constructor(
    private val client: OkHttpClient,
    private val extensionManager: com.example.yomu.extensions.ExtensionManager,
    private val repoExtensionDao: com.example.yomu.data.dao.RepoExtensionDao
) : RepoImporter {

    override suspend fun importRepo(repoUrl: String, overwriteIfExists: Boolean): RepoImporter.ImportResult = withContext(Dispatchers.IO) {
        val (projectPath, projectId) = parseRepo(repoUrl) 
            ?: return@withContext RepoImporter.ImportResult(0, emptyList(), listOf("Invalid GitLab repo URL"))
        
        // GitLab API URL for repository tree
        val apiUrl = "https://gitlab.com/api/v4/projects/${projectId.replace("/", "%2F")}/repository/tree"
        val request = Request.Builder().url(apiUrl).build()
        val response = client.newCall(request).execute()
        
        if (!response.isSuccessful) {
            return@withContext RepoImporter.ImportResult(0, emptyList(), listOf("GitLab API error ${response.code}"))
        }
        
        val body = response.body?.string() ?: return@withContext RepoImporter.ImportResult(0, emptyList(), listOf("Empty response"))
        val arr = JSONArray(body)
        var imported = 0
        val conflicts = mutableListOf<String>()
        val errors = mutableListOf<String>()
        
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            if (obj.getString("type") != "blob") continue
            val name = obj.getString("name")
            if (!name.endsWith(".json")) continue
            
            // Get raw file URL
            val rawUrl = "https://gitlab.com/$projectPath/-/raw/main/$name"
            
            try {
                val fileReq = Request.Builder().url(rawUrl).build()
                val fileResp = client.newCall(fileReq).execute()
                if (!fileResp.isSuccessful) {
                    errors.add("Failed to download $name")
                    continue
                }
                
                val json = fileResp.body?.string() ?: ""
                val result = extensionManager.installExtension(json.trim())
                if (result.isSuccess) {
                    imported++
                    repoExtensionDao.insert(com.example.yomu.data.entities.RepoExtensionCrossRef(repoUrl, result.getOrNull()!!.id))
                } else {
                    if (result.exceptionOrNull()?.message?.contains("already") == true) {
                        if (overwriteIfExists) {
                            // Overwrite by re-installing
                            extensionManager.installExtension(json.trim())
                            imported++
                        } else {
                            conflicts.add(name)
                        }
                    } else {
                        errors.add(result.exceptionOrNull()?.message ?: "Unknown error for $name")
                    }
                }
            } catch (e: Exception) {
                errors.add("Error processing $name: ${e.message}")
            }
        }
        
        return@withContext RepoImporter.ImportResult(imported, conflicts, errors)
    }

    override fun supportsUrl(url: String): Boolean {
        return url.contains("gitlab.com")
    }

    private fun parseRepo(url: String): Pair<String, String>? {
        // Support both gitlab.com/user/repo and gitlab.com/user/repo.git formats
        val regex = Regex("https://gitlab\\.com/([^/]+/[^/]+?)(?:\\.git)?/?$")
        val match = regex.find(url) ?: return null
        val projectPath = match.groupValues[1]
        return projectPath to projectPath
    }
} 
