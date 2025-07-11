package com.example.yomu.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "extensions")
data class Extension(
    @PrimaryKey
    val id: String,
    val name: String,
    val sourceUrl: String,
    val lang: String,
    val version: String,
    val isActive: Boolean,
    val isSystem: Boolean,
    val isPinned: Boolean = false,
    val filePath: String? = null
) 