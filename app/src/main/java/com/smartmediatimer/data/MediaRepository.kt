package com.smartmediatimer.data

import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MediaRepository @Inject constructor(
    private val mediaFileDao: MediaFileDao,
    private val playlistDao: PlaylistDao,
    private val playlistTrackDao: PlaylistTrackDao
) {
    // Media Files
    fun getAllMediaFiles(): Flow<List<MediaFile>> = mediaFileDao.getAllMediaFiles()
    
    fun getAllAudioFiles(): Flow<List<MediaFile>> = mediaFileDao.getAllAudioFiles()
    
    fun getAllVideoFiles(): Flow<List<MediaFile>> = mediaFileDao.getAllVideoFiles()
    
    suspend fun getMediaFileById(id: Long): MediaFile? = mediaFileDao.getMediaFileById(id)
    
    suspend fun getMediaFileByPath(path: String): MediaFile? = mediaFileDao.getMediaFileByPath(path)
    
    suspend fun insertMediaFile(mediaFile: MediaFile) = mediaFileDao.insertMediaFile(mediaFile)
    
    suspend fun insertMediaFiles(mediaFiles: List<MediaFile>) = mediaFileDao.insertMediaFiles(mediaFiles)
    
    suspend fun deleteMediaFile(mediaFile: MediaFile) = mediaFileDao.deleteMediaFile(mediaFile)
    
    suspend fun getMediaFileCount(): Int = mediaFileDao.getMediaFileCount()
    
    suspend fun getAudioFileCount(): Int = mediaFileDao.getAudioFileCount()
    
    suspend fun getVideoFileCount(): Int = mediaFileDao.getVideoFileCount()

    // Playlists
    fun getAllPlaylists(): Flow<List<Playlist>> = playlistDao.getAllPlaylists()
    
    suspend fun getPlaylistById(id: Long): Playlist? = playlistDao.getPlaylistById(id)
    
    suspend fun insertPlaylist(playlist: Playlist): Long = playlistDao.insertPlaylist(playlist)
    
    suspend fun updatePlaylist(playlist: Playlist) = playlistDao.updatePlaylist(playlist)
    
    suspend fun deletePlaylist(playlist: Playlist) = playlistDao.deletePlaylist(playlist)
    
    suspend fun getPlaylistCount(): Int = playlistDao.getPlaylistCount()

    // Playlist Tracks
    fun getTracksForPlaylist(playlistId: Long): Flow<List<MediaFile>> = 
        playlistTrackDao.getTracksForPlaylist(playlistId)
    
    suspend fun getTrackCountForPlaylist(playlistId: Long): Int = 
        playlistTrackDao.getTrackCountForPlaylist(playlistId)
    
    suspend fun addTrackToPlaylist(playlistId: Long, mediaFileId: Long) {
        val maxPosition = playlistTrackDao.getMaxPositionForPlaylist(playlistId) ?: -1
        val newPosition = maxPosition + 1
        val playlistTrack = PlaylistTrack(playlistId, mediaFileId, newPosition)
        playlistTrackDao.insertPlaylistTrack(playlistTrack)
        
        // Update playlist track count
        val trackCount = playlistTrackDao.getTrackCountForPlaylist(playlistId)
        val playlist = playlistDao.getPlaylistById(playlistId)
        playlist?.let {
            playlistDao.updatePlaylist(it.copy(trackCount = trackCount))
        }
    }
    
    suspend fun removeTrackFromPlaylist(playlistId: Long, mediaFileId: Long) {
        playlistTrackDao.deleteTrackFromPlaylist(playlistId, mediaFileId)
        
        // Update playlist track count
        val trackCount = playlistTrackDao.getTrackCountForPlaylist(playlistId)
        val playlist = playlistDao.getPlaylistById(playlistId)
        playlist?.let {
            playlistDao.updatePlaylist(it.copy(trackCount = trackCount))
        }
    }
    
    suspend fun deleteAllTracksFromPlaylist(playlistId: Long) {
        playlistTrackDao.deleteAllTracksFromPlaylist(playlistId)
        
        // Update playlist track count
        val playlist = playlistDao.getPlaylistById(playlistId)
        playlist?.let {
            playlistDao.updatePlaylist(it.copy(trackCount = 0))
        }
    }
} 