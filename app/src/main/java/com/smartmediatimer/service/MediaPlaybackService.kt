package com.smartmediatimer.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.smartmediatimer.app.MainActivity
import com.smartmediatimer.app.R
import com.smartmediatimer.data.MediaFile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class MediaPlaybackService : MediaSessionService() {
    
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    
    private var mediaSession: MediaSession? = null
    private var player: ExoPlayer? = null
    
    private val _currentMediaFile = MutableStateFlow<MediaFile?>(null)
    val currentMediaFile: StateFlow<MediaFile?> = _currentMediaFile
    
    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying
    
    private val _currentPosition = MutableStateFlow(0L)
    val currentPosition: StateFlow<Long> = _currentPosition
    
    private val _duration = MutableStateFlow(0L)
    val duration: StateFlow<Long> = _duration
    
    private val _playlist = MutableStateFlow<List<MediaFile>>(emptyList())
    val playlist: StateFlow<List<MediaFile>> = _playlist
    
    private val _currentIndex = MutableStateFlow(0)
    val currentIndex: StateFlow<Int> = _currentIndex
    
    private val _repeatMode = MutableStateFlow(RepeatMode.NONE)
    val repeatMode: StateFlow<RepeatMode> = _repeatMode
    
    private val _shuffleMode = MutableStateFlow(false)
    val shuffleMode: StateFlow<Boolean> = _shuffleMode
    
    private var originalPlaylist = listOf<MediaFile>()
    private var shuffledIndices = listOf<Int>()
    
    companion object {
        private const val NOTIFICATION_ID = 1
        private const val CHANNEL_ID = "media_playback"
    }
    
    override fun onCreate() {
        super.onCreate()
        initializePlayer()
        createNotificationChannel()
    }
    
    private fun initializePlayer() {
        player = ExoPlayer.Builder(this).build().apply {
            addListener(object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    _isPlaying.value = isPlaying
                    updateNotification()
                }
                
                override fun onPlaybackStateChanged(playbackState: Int) {
                    when (playbackState) {
                        Player.STATE_READY -> {
                            _duration.value = duration
                        }
                        Player.STATE_ENDED -> {
                            handlePlaybackEnded()
                        }
                    }
                }
            })
        }
        
        mediaSession = MediaSession.Builder(this, player!!).build()
        
        // Start position tracking
        serviceScope.launch {
            while (true) {
                kotlinx.coroutines.delay(1000)
                player?.let { player ->
                    if (player.isPlaying && player.currentPosition > 0) {
                        _currentPosition.value = player.currentPosition
                    }
                }
            }
        }
    }
    
    private fun handlePlaybackEnded() {
        when (_repeatMode.value) {
            RepeatMode.ONE -> {
                player?.seekTo(0)
                player?.play()
            }
            RepeatMode.ALL -> {
                playNext()
            }
            RepeatMode.NONE -> {
                playNext()
            }
        }
    }
    
    fun playMediaFiles(files: List<MediaFile>, startIndex: Int = 0) {
        originalPlaylist = files
        _playlist.value = files
        _currentIndex.value = startIndex
        
        if (files.isNotEmpty()) {
            val mediaItems = files.map { file ->
                MediaItem.fromUri(file.path)
            }
            
            player?.setMediaItems(mediaItems)
            player?.seekTo(startIndex, 0)
            player?.prepare()
            player?.play()
            
            _currentMediaFile.value = files[startIndex]
        }
    }
    
    fun play() {
        player?.play()
    }
    
    fun pause() {
        player?.pause()
    }
    
    fun playNext() {
        val currentIndex = _currentIndex.value
        val playlist = _playlist.value
        
        if (playlist.isNotEmpty()) {
            val nextIndex = if (currentIndex < playlist.size - 1) currentIndex + 1 else 0
            if (nextIndex == 0 && _repeatMode.value == RepeatMode.NONE) {
                // Stop playback if we're at the end and not repeating
                stop()
                return
            }
            
            _currentIndex.value = nextIndex
            player?.seekTo(nextIndex, 0)
            _currentMediaFile.value = playlist[nextIndex]
        }
    }
    
    fun playPrevious() {
        val currentIndex = _currentIndex.value
        val playlist = _playlist.value
        
        if (playlist.isNotEmpty()) {
            val prevIndex = if (currentIndex > 0) currentIndex - 1 else playlist.size - 1
            _currentIndex.value = prevIndex
            player?.seekTo(prevIndex, 0)
            _currentMediaFile.value = playlist[prevIndex]
        }
    }
    
    fun seekTo(position: Long) {
        player?.seekTo(position)
    }
    
    fun setRepeatMode(mode: RepeatMode) {
        _repeatMode.value = mode
        when (mode) {
            RepeatMode.NONE -> player?.repeatMode = Player.REPEAT_MODE_OFF
            RepeatMode.ONE -> player?.repeatMode = Player.REPEAT_MODE_ONE
            RepeatMode.ALL -> player?.repeatMode = Player.REPEAT_MODE_ALL
        }
    }
    
    fun setShuffleMode(enabled: Boolean) {
        _shuffleMode.value = enabled
        if (enabled) {
            // Create shuffled indices
            shuffledIndices = (0 until originalPlaylist.size).shuffled()
            val shuffledPlaylist = shuffledIndices.map { originalPlaylist[it] }
            _playlist.value = shuffledPlaylist
            
            // Find current track in shuffled playlist
            val currentFile = _currentMediaFile.value
            val newIndex = shuffledPlaylist.indexOfFirst { it.id == currentFile?.id }
            if (newIndex != -1) {
                _currentIndex.value = newIndex
                player?.seekTo(newIndex, 0)
            }
        } else {
            // Restore original playlist
            _playlist.value = originalPlaylist
            val currentFile = _currentMediaFile.value
            val newIndex = originalPlaylist.indexOfFirst { it.id == currentFile?.id }
            if (newIndex != -1) {
                _currentIndex.value = newIndex
                player?.seekTo(newIndex, 0)
            }
        }
    }
    
    fun stop() {
        player?.stop()
        _isPlaying.value = false
        _currentMediaFile.value = null
        _currentPosition.value = 0
        _duration.value = 0
        stopForeground(true)
        stopSelf()
    }
    
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_media),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Media playback controls"
                setShowBadge(false)
            }
            
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }
    
    private fun updateNotification() {
        val notification = createNotification()
        startForeground(NOTIFICATION_ID, notification)
    }
    
    private fun createNotification(): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(_currentMediaFile.value?.getDisplayName() ?: "Smart Media Timer")
            .setContentText(getString(R.string.notification_media_playing))
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }
    
    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession
    
    override fun onDestroy() {
        mediaSession?.release()
        mediaSession = null
        player?.release()
        player = null
        super.onDestroy()
    }
    
    enum class RepeatMode {
        NONE, ONE, ALL
    }
} 