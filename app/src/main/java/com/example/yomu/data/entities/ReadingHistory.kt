package com.example.yomu.data.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "reading_history",
    foreignKeys = [
        ForeignKey(
            entity = Novel::class,
            parentColumns = ["id"],
            childColumns = ["novelId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Chapter::class,
            parentColumns = ["id"],
            childColumns = ["chapterId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["novelId"]), Index(value = ["chapterId"])]
)
data class ReadingHistory(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val novelId: String,
    val chapterId: String,
    val chapterNumber: Int,
    val scrollPosition: Int = 0,
    val totalProgress: Float = 0f, // Percentage of chapter read
    val readingTime: Long = 0L, // Time spent reading in milliseconds
    val timestamp: Long = System.currentTimeMillis()
) 