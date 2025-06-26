package com.example.yomu.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tracked_repo")
data class TrackedRepo(
    @PrimaryKey val url: String,
    val lastSynced: Long = 0L
) 