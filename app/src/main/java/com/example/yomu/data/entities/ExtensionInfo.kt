package com.example.yomu.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "extensions")
data class ExtensionInfo(
    @PrimaryKey
    val id: String,
    val name: String,
    val version: String,
    val author: String = "",
    val description: String = "",
    val baseUrl: String,
    val language: String = "en",
    val isEnabled: Boolean = true,
    val iconUrl: String = "",
    val sourceFile: String = "", // Path to the source file
    val lastUpdated: Long = System.currentTimeMillis(),
    val installDate: Long = System.currentTimeMillis()
) 