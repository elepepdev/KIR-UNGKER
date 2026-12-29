package com.ungker.ungkeh

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action == Intent.ACTION_BOOT_COMPLETED || 
            action == Intent.ACTION_USER_PRESENT || 
            action == "UNGKER_KEEP_ALIVE") {
            
            // Jadwalkan dulu, supaya tetap ada percobaan berikutnya kalau start di bawah ditolak
            UngkerService.scheduleKeepAlive(context)

            if (!UngkerService.isServiceRunning(context)) {
                try {
                    ContextCompat.startForegroundService(context, Intent(context, UngkerService::class.java))
                } catch (e: Exception) {
                    // Android 12+ bisa menolak start foreground service dari background
                    Log.w("BootReceiver", "Gagal memulai UngkerService: ${e.message}")
                }
            }
        }
    }
}
