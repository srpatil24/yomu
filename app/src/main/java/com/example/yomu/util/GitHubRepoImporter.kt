package com.example.yomu.util

import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Singleton
class GitHubRepoImporter @Inject constructor(
    private val client: OkHttpClient,
    private val extensionManager: com.example.yomu.extensions.ExtensionManager,
    private val repoExtensionDao: com.example.yomu.data.dao.RepoExtensionDao
) : RepoImporter {

    override suspend fun importRepo(repoUrl: String, overwriteIfExists: Boolean): RepoImporter.ImportResult = withContext(Dispatchers.IO) {
        val (owner, repo) = parseRepo(repoUrl) ?: return@withContext RepoImporter.ImportResult(0, emptyList(), listOf("Invalid repo URL"))
        val apiUrl = "https://api.github.com/repos/$owner/$repo/contents"
        val request = Request.Builder().url(apiUrl).build()
        val response = client.newCall(request).execute()
        if (!response.isSuccessful) return@withContext RepoImporter.ImportResult(0, emptyList(), listOf("GitHub API error ${response.code}"))
        val body = response.body?.string() ?: return@withContext RepoImporter.ImportResult(0, emptyList(), listOf("Empty body"))
        val arr = JSONArray(body)
        var imported = 0
        val conflicts = mutableListOf<String>()
        val errors = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            if (obj.getString("type") != "file") continue
            val name = obj.getString("name")
            if (!name.endsWith(".json")) continue
            val downloadUrl = obj.getString("download_url")
            try {
                val fileReq = Request.Builder().url(downloadUrl).build()
                val fileResp = client.newCall(fileReq).execute()
                if (!fileResp.isSuccessful) {
                    errors.add("Failed ${name}")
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
                            // Overwrite by re-installing (ExtensionManager currently replaces file if exists)
                            extensionManager.installExtension(json.trim())
                            imported++
                        } else conflicts.add(name)
                    } else {
                        errors.add(result.exceptionOrNull()?.message ?: "Unknown error")
                    }
                }
            } catch (e: Exception) {
                errors.add(e.message ?: "error")
            }
        }
        return@withContext RepoImporter.ImportResult(imported, conflicts, errors)
    }

    override fun supportsUrl(url: String): Boolean {
        return url.contains("github.com")
    }

    private fun parseRepo(url: String): Pair<String, String>? {
        val regex = Regex("https://github.com/([^/]+)/([^/]+)/?")
        val match = regex.find(url) ?: return null
        return match.groupValues[1] to match.groupValues[2]
    }
} 