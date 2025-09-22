package com.smartmediatimer.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartmediatimer.data.MediaFile
import com.smartmediatimer.data.MediaRepository
import com.smartmediatimer.data.Playlist
import com.smartmediatimer.service.MediaPlaybackService
import com.smartmediatimer.service.TimerService
import com.smartmediatimer.util.MediaScanner
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

class MainViewModel @Inject constructor(
    private val mediaRepository: MediaRepository,
    private val timerService: TimerService
) : ViewModel() {
    
    // Media Library State
    private val _mediaFiles = MutableStateFlow<List<MediaFile>>(emptyList())
    val mediaFiles: StateFlow<List<MediaFile>> = _mediaFiles.asStateFlow()
    
    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()
    
    // Playlists State
    private val _playlists = MutableStateFlow<List<Playlist>>(emptyList())
    val playlists: StateFlow<List<Playlist>> = _playlists.asStateFlow()
    
    // Player State
    private val _currentMediaFile = MutableStateFlow<MediaFile?>(null)
    val currentMediaFile: StateFlow<MediaFile?> = _currentMediaFile.asStateFlow()
    
    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()
    
    private val _currentPosition = MutableStateFlow(0L)
    val currentPosition: StateFlow<Long> = _currentPosition.asStateFlow()
    
    private val _duration = MutableStateFlow(0L)
    val duration: StateFlow<Long> = _duration.asStateFlow()
    
    private val _repeatMode = MutableStateFlow(MediaPlaybackService.RepeatMode.NONE)
    val repeatMode: StateFlow<MediaPlaybackService.RepeatMode> = _repeatMode.asStateFlow()
    
    private val _shuffleMode = MutableStateFlow(false)
    val shuffleMode: StateFlow<Boolean> = _shuffleMode.asStateFlow()
    
    // Timer State
    private val _isTimerActive = MutableStateFlow(false)
    val isTimerActive: StateFlow<Boolean> = _isTimerActive.asStateFlow()
    
    private val _remainingTime = MutableStateFlow(0L)
    val remainingTime: StateFlow<Long> = _remainingTime.asStateFlow()
    
    // UI State
    private val _selectedTab = MutableStateFlow(0)
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()
    
    init {
        loadMediaFiles()
        loadPlaylists()
        observeTimerState()
    }
    
    private fun loadMediaFiles() {
        viewModelScope.launch {
            mediaRepository.getAllMediaFiles().collect { files ->
                _mediaFiles.value = files
            }
        }
    }
    
    private fun loadPlaylists() {
        viewModelScope.launch {
            mediaRepository.getAllPlaylists().collect { playlists ->
                _playlists.value = playlists
            }
        }
    }
    
    private fun observeTimerState() {
        viewModelScope.launch {
            timerService.isTimerActive.collect { isActive ->
                _isTimerActive.value = isActive
            }
        }
        
        viewModelScope.launch {
            timerService.remainingTime.collect { time ->
                _remainingTime.value = time
            }
        }
    }
    
    fun scanMediaFiles(context: Context) {
        viewModelScope.launch {
            _isScanning.value = true
            try {
                val mediaScanner = MediaScanner(context)
                val files = mediaScanner.scanMediaFiles()
                mediaRepository.insertMediaFiles(files)
            } finally {
                _isScanning.value = false
            }
        }
    }
    
    fun createPlaylist(name: String) {
        viewModelScope.launch {
            val playlist = Playlist(name = name)
            mediaRepository.insertPlaylist(playlist)
        }
    }
    
    fun deletePlaylist(playlist: Playlist) {
        viewModelScope.launch {
            mediaRepository.deletePlaylist(playlist)
        }
    }
    
    fun addToPlaylist(playlistId: Long, mediaFileId: Long) {
        viewModelScope.launch {
            mediaRepository.addTrackToPlaylist(playlistId, mediaFileId)
        }
    }
    
    fun removeFromPlaylist(playlistId: Long, mediaFileId: Long) {
        viewModelScope.launch {
            mediaRepository.removeTrackFromPlaylist(playlistId, mediaFileId)
        }
    }
    
    // Media playback functions - these will be implemented when MediaPlaybackService integration is complete
    fun playMediaFiles(files: List<MediaFile>, startIndex: Int = 0) {
        if (files.isNotEmpty()) {
            _currentMediaFile.value = files[startIndex]
        }
    }
    
    fun play() {
        _isPlaying.value = true
    }
    
    fun pause() {
        _isPlaying.value = false
    }
    
    fun playNext() {
        // Will be implemented with MediaPlaybackService integration
    }
    
    fun playPrevious() {
        // Will be implemented with MediaPlaybackService integration
    }
    
    fun seekTo(position: Long) {
        _currentPosition.value = position
    }
    
    fun setRepeatMode(mode: MediaPlaybackService.RepeatMode) {
        _repeatMode.value = mode
    }
    
    fun setShuffleMode(enabled: Boolean) {
        _shuffleMode.value = enabled
    }
    
    fun startTimer(durationMinutes: Long) {
        timerService.startTimer(durationMinutes)
    }
    
    fun stopTimer() {
        timerService.stopTimer()
    }
    
    fun setSelectedTab(index: Int) {
        _selectedTab.value = index
    }
    
    fun getFormattedRemainingTime(): String {
        return timerService.getFormattedRemainingTime()
    }
} 