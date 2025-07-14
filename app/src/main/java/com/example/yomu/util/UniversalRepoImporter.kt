package com.example.yomu.util

import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UniversalRepoImporter @Inject constructor(
    private val githubImporter: GitHubRepoImporter,
    private val gitlabImporter: GitLabRepoImporter
) : RepoImporter {

    override suspend fun importRepo(repoUrl: String, overwriteIfExists: Boolean): RepoImporter.ImportResult {
        return when {
            githubImporter.supportsUrl(repoUrl) -> githubImporter.importRepo(repoUrl, overwriteIfExists)
            gitlabImporter.supportsUrl(repoUrl) -> gitlabImporter.importRepo(repoUrl, overwriteIfExists)
            else -> RepoImporter.ImportResult(0, emptyList(), listOf("Unsupported repository URL. Only GitHub and GitLab are supported."))
        }
    }

    override fun supportsUrl(url: String): Boolean {
        return githubImporter.supportsUrl(url) || gitlabImporter.supportsUrl(url)
    }
} 
