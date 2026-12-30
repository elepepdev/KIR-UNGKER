package com.ungker.ungkeh

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationCompat

class PrayerNotificationReceiver : BroadcastReceiver() {
    
    companion object {
        const val CHANNEL_PRAYER_REMINDER = "UNGKER_PRAYER_REMINDER"
        const val PRAYER_NOTIF_ID = 50
        const val EXTRA_PRAYER_NAME = "prayer_name"
        const val EXTRA_MINUTES_BEFORE = "minutes_before"
    }
    
    override fun onReceive(context: Context, intent: Intent) {
        // Alarm yang sudah terjadwal tetap menyala setelah fitur dimatikan
        val prefs = context.getSharedPreferences("UNGKER_PREF", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("feature_prayer_notification_enabled", true)) return

        val prayerName = LocaleManager.prayerLabel(intent.getStringExtra(EXTRA_PRAYER_NAME).orEmpty())
        val minutesBefore = intent.getIntExtra(EXTRA_MINUTES_BEFORE, 10)
        
        showPrayerReminderNotification(context, prayerName, minutesBefore)
    }
    
    private fun showPrayerReminderNotification(
        context: Context,
        prayerName: String,
        minutesBefore: Int
    ) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        
        val contentTitle = LocaleManager.LF("notif_prayer_title", prayerName)
        val contentText = LocaleManager.LF("notif_prayer_text", minutesBefore)
        
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            putExtra("initial_tab", TAB_QURAN)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        
        val pendingIntent = PendingIntent.getActivity(
            context,
            PRAYER_NOTIF_ID,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        // Vibration pattern: 500ms on, 200ms off, repeat 5 times (total 5 pulses)
        val vibrationPattern = longArrayOf(0, 500, 200, 500, 200, 500, 200, 500, 200, 500)
        
        val notification = NotificationCompat.Builder(context, CHANNEL_PRAYER_REMINDER)
            .setSmallIcon(R.drawable.ic_notif)
            .setColor(LightTheme.green.toArgb())
            .setContentTitle(contentTitle)
            .setContentText(contentText)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setVibrate(vibrationPattern)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()
        
        try {
            nm.notify(PRAYER_NOTIF_ID, notification)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
