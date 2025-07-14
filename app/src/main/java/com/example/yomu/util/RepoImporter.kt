package com.example.yomu.util

interface RepoImporter {
    data class ImportResult(val imported: Int, val conflicts: List<String>, val errors: List<String>)
    
    suspend fun importRepo(repoUrl: String, overwriteIfExists: Boolean = false): ImportResult
    fun supportsUrl(url: String): Boolean
}
