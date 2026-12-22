package com.akshay.musicplayer.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "listening_history",
    indices = [Index(value = ["playedAtMs"]), Index(value = ["trackId"])]
)
data class ListeningHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trackId: String,
    val videoId: String?,
    val title: String,
    val artist: String,
    val album: String,
    val artworkUrl: String?,
    val durationMs: Long,
    val playedMs: Long,
    val isOnline: Boolean,
    val completed: Boolean,
    val skippedEarly: Boolean,
    val playedAtMs: Long,
    val filePath: String?
)
