package com.smartmediatimer.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.WorkManager

class BootReceiver : BroadcastReceiver() {
    
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            // Check for existing timer work and restore if needed
            val workManager = WorkManager.getInstance(context)
            workManager.getWorkInfosForUniqueWork("timer_work")
                .get()
                .firstOrNull()
                ?.let { workInfo ->
                    if (workInfo.state == androidx.work.WorkInfo.State.RUNNING) {
                        // Timer was active, restore it
                        // This will be handled by TimerService when the app starts
                    }
                }
        }
    }
} 