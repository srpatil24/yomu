package com.example.yomu.data.entities

import androidx.room.Entity

@Entity(tableName = "repo_extension", primaryKeys = ["repoUrl", "extensionId"])
data class RepoExtensionCrossRef(
    val repoUrl: String,
    val extensionId: String
) 