package com.example.yomu.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "download_queue")
data class DownloadTask(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val extensionId: String,
    val novelId: String,
    val chapterId: String,
    val chapterNumber: Int,
    val novelTitle: String,
    val novelAuthor: String,
    var status: Int = STATUS_QUEUED,
    val addedAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val STATUS_QUEUED = 0
        const val STATUS_DOWNLOADING = 1
        const val STATUS_SUCCESS = 2
        const val STATUS_FAILED = 3
        const val STATUS_PAUSED = 4
    }
} 