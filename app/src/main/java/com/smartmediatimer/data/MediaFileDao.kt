package com.smartmediatimer.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface MediaFileDao {
    @Query("SELECT * FROM media_files ORDER BY name ASC")
    fun getAllMediaFiles(): Flow<List<MediaFile>>

    @Query("SELECT * FROM media_files WHERE isVideo = 0 ORDER BY name ASC")
    fun getAllAudioFiles(): Flow<List<MediaFile>>

    @Query("SELECT * FROM media_files WHERE isVideo = 1 ORDER BY name ASC")
    fun getAllVideoFiles(): Flow<List<MediaFile>>

    @Query("SELECT * FROM media_files WHERE id = :id")
    suspend fun getMediaFileById(id: Long): MediaFile?

    @Query("SELECT * FROM media_files WHERE path = :path")
    suspend fun getMediaFileByPath(path: String): MediaFile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMediaFile(mediaFile: MediaFile)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMediaFiles(mediaFiles: List<MediaFile>)

    @Delete
    suspend fun deleteMediaFile(mediaFile: MediaFile)

    @Query("DELETE FROM media_files")
    suspend fun deleteAllMediaFiles()

    @Query("SELECT COUNT(*) FROM media_files")
    suspend fun getMediaFileCount(): Int

    @Query("SELECT COUNT(*) FROM media_files WHERE isVideo = 0")
    suspend fun getAudioFileCount(): Int

    @Query("SELECT COUNT(*) FROM media_files WHERE isVideo = 1")
    suspend fun getVideoFileCount(): Int
} 