package com.smartmediatimer.service

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import androidx.work.*
import com.smartmediatimer.data.MediaRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TimerService @Inject constructor(
    private val context: Context,
    private val mediaRepository: MediaRepository
) {
    
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val workManager = WorkManager.getInstance(context)
    
    private val _isTimerActive = MutableStateFlow(false)
    val isTimerActive: StateFlow<Boolean> = _isTimerActive
    
    private val _remainingTime = MutableStateFlow(0L)
    val remainingTime: StateFlow<Long> = _remainingTime
    
    private val _timerDuration = MutableStateFlow(0L)
    val timerDuration: StateFlow<Long> = _timerDuration
    
    private var currentWorkId: String? = null
    
    init {
        // Check for existing timer on app start
        checkExistingTimer()
    }
    
    fun startTimer(durationMinutes: Long) {
        val durationMillis = durationMinutes * 60 * 1000
        
        // Cancel existing timer if any
        stopTimer()
        
        // Create timer work
        val timerWork = OneTimeWorkRequestBuilder<TimerWorker>()
            .setInputData(workDataOf("duration" to durationMillis))
            .setBackoffCriteria(BackoffPolicy.LINEAR, 1, TimeUnit.MINUTES)
            .build()
        
        currentWorkId = timerWork.id.toString()
        
        // Enqueue the work
        workManager.enqueueUniqueWork(
            "timer_work",
            ExistingWorkPolicy.REPLACE,
            timerWork
        )
        
        _isTimerActive.value = true
        _timerDuration.value = durationMillis
        _remainingTime.value = durationMillis
        
        // Start monitoring timer progress
        startTimerMonitoring()
    }
    
    fun stopTimer() {
        currentWorkId?.let { workId ->
            workManager.cancelWorkById(workId)
        }
        
        _isTimerActive.value = false
        _remainingTime.value = 0
        _timerDuration.value = 0
        currentWorkId = null
    }
    
    private fun checkExistingTimer() {
        serviceScope.launch {
            val workInfos = workManager.getWorkInfosForUniqueWork("timer_work")
            val workInfo = workInfos.firstOrNull()
            
            if (workInfo?.state == WorkInfo.State.RUNNING) {
                _isTimerActive.value = true
                // Extract remaining time from work info
                val remainingTime = workInfo.progress.getLong("remaining_time", 0)
                _remainingTime.value = remainingTime
                _timerDuration.value = remainingTime
                currentWorkId = workInfo.id.toString()
                startTimerMonitoring()
            }
        }
    }
    
    private fun startTimerMonitoring() {
        serviceScope.launch {
            while (_isTimerActive.value) {
                kotlinx.coroutines.delay(1000)
                val currentRemaining = _remainingTime.value
                if (currentRemaining > 0) {
                    _remainingTime.value = currentRemaining - 1000
                } else {
                    _isTimerActive.value = false
                    break
                }
            }
        }
    }
    
    fun getFormattedRemainingTime(): String {
        val totalSeconds = _remainingTime.value / 1000
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return String.format("%02d:%02d", minutes, seconds)
    }
    
    class TimerWorker(
        context: Context,
        params: WorkerParameters
    ) : CoroutineWorker(context, params) {
        
        override suspend fun doWork(): Result {
            val duration = inputData.getLong("duration", 0)
            val startTime = System.currentTimeMillis()
            
            while (System.currentTimeMillis() - startTime < duration) {
                // Update progress
                val elapsed = System.currentTimeMillis() - startTime
                val remaining = duration - elapsed
                
                setProgress(workDataOf("remaining_time" to remaining))
                
                kotlinx.coroutines.delay(1000)
                
                // Check if work was cancelled
                if (isStopped) {
                    return Result.success()
                }
            }
            
            // Timer completed - perform shutdown actions
            performShutdownActions()
            
            return Result.success()
        }
        
        private fun performShutdownActions() {
            try {
                // Stop media playback
                val mediaServiceIntent = Intent(applicationContext, MediaPlaybackService::class.java)
                applicationContext.stopService(mediaServiceIntent)
                
                // Turn off Bluetooth
                val bluetoothManager = applicationContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
                bluetoothManager?.adapter?.let { adapter ->
                    if (adapter.isEnabled) {
                        adapter.disable()
                    }
                }
                
                // Lower volume to minimum
                val audioManager = applicationContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, 0, 0)
            } catch (e: Exception) {
                // Log error but don't crash
                android.util.Log.e("TimerService", "Error during shutdown actions", e)
            }
        }
    }
} 