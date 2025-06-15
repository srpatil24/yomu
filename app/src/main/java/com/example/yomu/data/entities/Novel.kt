package com.example.yomu.data.entities

import android.os.Parcelable
import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.parcelize.Parcelize

@Parcelize
@Entity(tableName = "novels")
data class Novel(
    @PrimaryKey
    val id: String,
    val title: String,
    val author: String,
    val description: String = "",
    val coverUrl: String = "",
    val sourceId: String,
    val url: String,
    val status: String = "Unknown", // Ongoing, Completed, Hiatus, etc.
    val genres: List<String> = emptyList(),
    val lastChapterRead: Int = 0,
    val totalChapters: Int = 0,
    val isBookmarked: Boolean = false,
    val lastReadTimestamp: Long = 0L,
    val dateAdded: Long = System.currentTimeMillis()
) : Parcelable 