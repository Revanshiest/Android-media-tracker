package com.smartmediatimer.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "media_files")
data class MediaFile(
    @PrimaryKey val id: Long,
    val path: String,
    val name: String,
    val artist: String?,
    val album: String?,
    val duration: Long,
    val size: Long,
    val mimeType: String,
    val dateAdded: Long,
    val isVideo: Boolean = false
) {
    fun getDisplayName(): String {
        return if (artist != null && artist.isNotEmpty()) {
            "$artist - $name"
        } else {
            name
        }
    }
    
    fun getFormattedDuration(): String {
        val minutes = duration / 60000
        val seconds = (duration % 60000) / 1000
        return String.format("%02d:%02d", minutes, seconds)
    }
} 