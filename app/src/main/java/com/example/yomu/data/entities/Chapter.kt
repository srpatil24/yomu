package com.example.yomu.data.entities

import android.os.Parcelable
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.parcelize.Parcelize

@Parcelize
@Entity(
    tableName = "chapters",
    foreignKeys = [
        ForeignKey(
            entity = Novel::class,
            parentColumns = ["id"],
            childColumns = ["novelId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["novelId", "chapterNumber"], unique = true)]
)
data class Chapter(
    @PrimaryKey
    val id: String,
    val novelId: String,
    val chapterNumber: Int,
    val title: String,
    val url: String,
    val content: String = "",
    val isDownloaded: Boolean = false,
    val dateUploaded: Long = 0L,
    val dateDownloaded: Long = 0L,
    val wordCount: Int = 0,
    val scrollPosition: Int = 0,
    val isRead: Boolean = false
) : Parcelable 