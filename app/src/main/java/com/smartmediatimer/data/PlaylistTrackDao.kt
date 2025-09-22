package com.smartmediatimer.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface PlaylistTrackDao {
    @Query("SELECT mf.* FROM media_files mf " +
           "INNER JOIN playlist_tracks pt ON mf.id = pt.mediaFileId " +
           "WHERE pt.playlistId = :playlistId " +
           "ORDER BY pt.position ASC")
    fun getTracksForPlaylist(playlistId: Long): Flow<List<MediaFile>>

    @Query("SELECT COUNT(*) FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun getTrackCountForPlaylist(playlistId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylistTrack(playlistTrack: PlaylistTrack)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylistTracks(playlistTracks: List<PlaylistTrack>)

    @Delete
    suspend fun deletePlaylistTrack(playlistTrack: PlaylistTrack)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun deleteAllTracksFromPlaylist(playlistId: Long)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND mediaFileId = :mediaFileId")
    suspend fun deleteTrackFromPlaylist(playlistId: Long, mediaFileId: Long)

    @Query("SELECT MAX(position) FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun getMaxPositionForPlaylist(playlistId: Long): Int?
} 