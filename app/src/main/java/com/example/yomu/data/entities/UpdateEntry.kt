package com.example.yomu.data.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "update_entries",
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
    indices = [
        Index(value = ["novelId"]),
        Index(value = ["chapterId"]),
        Index(value = ["dateFound"])
    ]
)
data class UpdateEntry(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val novelId: String,
    val chapterId: String,
    val chapterNumber: Int,
    val chapterTitle: String,
    val novelTitle: String,
    val novelAuthor: String,
    val novelCoverUrl: String,
    val dateFound: Long = System.currentTimeMillis()
) 