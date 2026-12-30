package com.ungker.ungkeh

import android.app.*
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.graphics.Color
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationCompat
import androidx.core.content.edit
import kotlinx.coroutines.*
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

import com.ungker.ungkeh.data.PreferenceManager
import android.util.Log

class UngkerService : Service() {
    private val serviceScope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private var monitorJob: Job? = null
    private lateinit var prefs: SharedPreferences

    private val TAG = "UngkerService"

    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { p, key ->
        key?.let { onPrefsChanged(it) }
    }

    private var cachedBlockedApps: Set<String> = emptySet()
    @Volatile private var cachedRemainingCredit = 0L
    @Volatile private var cachedPledgeExpiry = 0L

    // ── Variabel untuk timestamp-based credit deduction ──────────────
    @Volatile private var lastKnownForeground  = ""
    @Volatile private var creditSessionStart   = 0L
    @Volatile private var creditAtSessionStart = 0L
    @Volatile private var lastCreditWriteMs    = 0L

    private var cachedPrayerTimes: Map<String, Double>? = null
    private var lastPrayerUpdateDay = -1
    private var lastGpsUpdateMs = 0L
    private val GPS_UPDATE_INTERVAL = 4 * 3600 * 1000L // 4 jam sekali

    // Caching untuk stabilitas foreground app detection
    @Volatile private var cachedForegroundApp: String? = null
    @Volatile private var lastForegroundAppUpdateTime = 0L

    // deepFrictionPending flag untuk prevent race condition
    @Volatile private var isDeepFrictionPending = false
    @Volatile private var pendingTargetPackage: String? = null
    @Volatile private var deepFrictionPendingStartTime = 0L

    // Social Media Time Tracking
    private var cachedSocialMediaLimitMinutes: Long = 60L
    private var socialMediaTimeUsedMs: Long = 0L
    private var lastSocialMediaWriteMs: Long = 0L
    private var socialMediaLockShownAt: Long = 0L
    private var tempSocialMediaUnlockExpiryMs: Long = 0L // Timestamp when temp unlock expires
    private var cachedIsHardLocked: Boolean = false
    private var cachedHardLockDate: String = ""
    private var lastUnblockedWarnShownAt: Long = 0L

    private fun checkHasPledgeCredit(): Boolean {
        return System.currentTimeMillis() < cachedPledgeExpiry
    }

    private fun onPrefsChanged(key: String) {
        when (key) {
            "blocked_apps" -> cachedBlockedApps = prefs.getStringSet("blocked_apps", emptySet()) ?: emptySet()
            "remaining_credit" -> {
                val spValue = prefs.getLong("remaining_credit", 0L)
                if (spValue > cachedRemainingCredit) {
                    cachedRemainingCredit = spValue
                    creditAtSessionStart  = spValue
                    creditSessionStart    = System.currentTimeMillis()
                }
            }
            "social_media_limit_minutes" -> {
                cachedSocialMediaLimitMinutes = prefs.getLong("social_media_limit_minutes", 60L)
            }
            "social_media_temp_unlock_expiry_ms" -> {
                tempSocialMediaUnlockExpiryMs = prefs.getLong("social_media_temp_unlock_expiry_ms", 0L)
                // SYNC: Ambil nilai terbaru yang mungkin sudah diubah oleh SocialMediaLockActivity
                socialMediaTimeUsedMs = prefs.getLong("social_media_time_used_ms", 0L)
            }
            "sholat_pledge_credit_expiry" -> cachedPledgeExpiry = prefs.getLong("sholat_pledge_credit_expiry", 0L)
            "is_hard_locked_until_tomorrow" -> cachedIsHardLocked = prefs.getBoolean("is_hard_locked_until_tomorrow", false)
            "hard_lock_date" -> cachedHardLockDate = prefs.getString("hard_lock_date", "") ?: ""
            "sholat_lat", "sholat_lng", "sholat_tz" -> {
                updatePrayerTimesCache()
                schedulePrayerNotifications()
            }
            "feature_prayer_notification_enabled", "prayer_notification_minutes_before" -> schedulePrayerNotifications()
            "app_language" -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) setupNotificationChannels()
                (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
                    .notify(NOTIF_ID_GUARDIAN, buildGuardianNotification())
            }
        }
    }

    companion object {
        private const val CHANNEL_GUARDIAN   = "UNGKER_NOTIF"
        private const val CHANNEL_LOCK       = "UNGKER_LOCK"
        private const val CHANNEL_PERMISSION = "UNGKER_PERMISSION"
        private const val CHANNEL_WARNING = "UNGKER_WARNING_V3"
        private const val CHANNEL_PRAYER_REMINDER = "UNGKER_PRAYER_REMINDER"
        private const val NOTIF_ID_GUARDIAN  = 1
        private const val NOTIF_ID_LOCK      = 2
        private const val NOTIF_ID_PERMISSION = 3
        private const val NOTIF_ID_UNBLOCKED_WARN = 100
        private const val NOTIF_ID_PRAYER_REMINDER = 50
        const val SHOLAT_WINDOW_SEC = 600.0
        const val LOCK_SHOW_COOLDOWN = 3_000L
        private const val UNBLOCKED_NOTIF_COOLDOWN = 60_000L // 60 detik
        
        // Monitoring intervals for battery optimization
        private const val MONITOR_INTERVAL_ACTIVE = 500L
        private const val MONITOR_INTERVAL_SCREEN_OFF = 5000L

        @Volatile var isLockActivityVisible = false

        fun scheduleKeepAlive(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
            val intent = Intent(context, BootReceiver::class.java).apply { action = "UNGKER_KEEP_ALIVE" }
            val pendingIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                android.app.PendingIntent.getBroadcast(context, 99, intent, android.app.PendingIntent.FLAG_IMMUTABLE)
            } else {
                android.app.PendingIntent.getBroadcast(context, 99, intent, android.app.PendingIntent.FLAG_UPDATE_CURRENT)
            }

            // Trigger tiap 15 menit menggunakan set (Inexact) agar tidak crash di Android 12+
            // setExactAndAllowWhileIdle dilarang kecuali ada izin khusus yang sulit didapat di Play Store.
            val triggerAt = System.currentTimeMillis() + 15 * 60 * 1000L
            alarmManager.setAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        }

        fun isServiceRunning(context: Context): Boolean {
            val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
            @Suppress("DEPRECATION")
            val runningServices = manager.getRunningServices(Int.MAX_VALUE)
            for (service in runningServices) {
                if (UngkerService::class.java.name == service.service.className) return true
            }
            return false
        }
    }

    private fun hasUsageStatsPermission(): Boolean {
        val appOps = getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        @Suppress("DEPRECATION")
        val mode = appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), packageName)
        return mode == AppOpsManager.MODE_ALLOWED
    }

    private fun showPermissionRequiredNotification() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val settingsIntent = Intent(android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val pendingFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        else
            PendingIntent.FLAG_UPDATE_CURRENT
        val pendingIntent = PendingIntent.getActivity(this, 0, settingsIntent, pendingFlags)
        val notification = NotificationCompat.Builder(this, CHANNEL_PERMISSION)
            .setSmallIcon(R.drawable.ic_notif)
            .setColor(LightTheme.green.toArgb())
            .setContentTitle(LocaleManager.L("service_permission_required"))
            .setContentText(LocaleManager.L("service_usage_perm_click"))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()
        nm.notify(NOTIF_ID_PERMISSION, notification)
    }

    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            setupNotificationChannels()
        }
        prefs = getSharedPreferences("UNGKER_PREF", Context.MODE_PRIVATE)
        val prefManager = PreferenceManager(this)

        prefs.registerOnSharedPreferenceChangeListener(prefListener)
        cachedBlockedApps = prefs.getStringSet("blocked_apps", emptySet()) ?: emptySet()
        cachedRemainingCredit = prefs.getLong("remaining_credit", 0L)
        cachedPledgeExpiry = prefs.getLong("sholat_pledge_credit_expiry", 0L)
        cachedIsHardLocked = prefs.getBoolean("is_hard_locked_until_tomorrow", false)
        cachedHardLockDate = prefs.getString("hard_lock_date", "") ?: ""
        cachedSocialMediaLimitMinutes = prefs.getLong("social_media_limit_minutes", 60L)
        tempSocialMediaUnlockExpiryMs = prefs.getLong("social_media_temp_unlock_expiry_ms", 0L)
        
        // Initialize social media tracking for today
        UnlockManager.resetDailyUnlockStates(prefManager)
        cachedIsHardLocked = prefManager.isHardLockedUntilTomorrow()
        cachedHardLockDate = prefManager.getHardLockDate()

        // Load the current usage time from preferences
        socialMediaTimeUsedMs = prefManager.getSocialMediaTimeUsedMs()

        // Handle cases where the limit is already exceeded when the service starts
        // Set socialMediaLockShownAt = current time MINUS cooldown agar langsung bisa trigger lock
        val initLimitMs = cachedSocialMediaLimitMinutes * 60 * 1000L
        val initTempUnlockActive = System.currentTimeMillis() < tempSocialMediaUnlockExpiryMs
        if ((socialMediaTimeUsedMs >= initLimitMs || cachedIsHardLocked) && !initTempUnlockActive) {
            socialMediaLockShownAt = System.currentTimeMillis() - LOCK_SHOW_COOLDOWN - 1_000L
        }

        updatePrayerTimesCache()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(NOTIF_ID_GUARDIAN, buildGuardianNotification())

        scheduleKeepAlive(this)
        // Loop tetap jalan tanpa izin, supaya langsung bekerja begitu izinnya diberikan
        if (!hasUsageStatsPermission()) showPermissionRequiredNotification()

        startMonitorLoop()
        return START_STICKY
    }

    private fun buildGuardianNotification() = NotificationCompat.Builder(this, CHANNEL_GUARDIAN)
        .setContentTitle(LocaleManager.L("service_active"))
        .setContentText(LocaleManager.L("service_protecting"))
        .setSmallIcon(R.drawable.ic_notif)
            .setColor(LightTheme.green.toArgb())
        .setPriority(NotificationCompat.PRIORITY_LOW)
        .setOngoing(true)
        .build()

    private fun startMonitorLoop() {
        monitorJob?.cancel()
        monitorJob = serviceScope.launch {
            val prefManager = PreferenceManager(this@UngkerService)
            var regularLockShownAt  = 0L
            var sozalatLockShownAt  = 0L
            var deepFrictionShownAt = 0L
            var iterations          = 0
            var isFirstIteration    = true
            var lastUsageCalcMs     = 0L
            var distractionExitStartTime = 0L // Timer untuk mendeteksi kapan user benar-benar keluar
            val POST_LOCK_GRACE_MS  = 5_000L
            val launcherPkg         = getLauncherPackageName()

            while (isActive) {
                val currentTime = System.currentTimeMillis()
                if (iterations % 150 == 0) { checkAndUpdateBadges(this@UngkerService) }
                iterations++

                if (isFirstIteration) {
                    cachedBlockedApps = prefs.getStringSet("blocked_apps", emptySet()) ?: emptySet()
                    isFirstIteration = false
                }

                val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                if ((cachedHardLockDate != "" && cachedHardLockDate != todayStr) ||
                    (prefManager.getSocialMediaDate() != "" && prefManager.getSocialMediaDate() != todayStr)) {
                    UnlockManager.resetDailyUnlockStates(prefManager)
                    cachedIsHardLocked = prefManager.isHardLockedUntilTomorrow()
                    cachedHardLockDate = prefManager.getHardLockDate()
                    lastUsageCalcMs = 0L // total kemarin tidak boleh mengunci hari ini
                }

                val today = java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_YEAR)
                val shouldUpdateGps = (today != lastPrayerUpdateDay || currentTime - lastGpsUpdateMs > GPS_UPDATE_INTERVAL) && 
                                      prefs.getBoolean("sholat_gps_mode", false)

                if (shouldUpdateGps) {
                    lastGpsUpdateMs = currentTime
                    getGpsLocation(this@UngkerService, onSuccess = { lat, lng, tz, label ->
                        prefs.edit {
                            putFloat("sholat_lat", lat.toFloat())
                            putFloat("sholat_lng", lng.toFloat())
                            putInt("sholat_tz", tz)
                            putString("sholat_city_name", label)
                        }
                        updatePrayerTimesCache()
                    }, onFail = {
                        // Silent fail
                    })
                }

                if (today != lastPrayerUpdateDay) { 
                    updatePrayerTimesCache(); 
                    lastPrayerUpdateDay = today 
                    schedulePrayerNotifications()
                }

                val lockDismissedAt = prefs.getLong("lock_dismissed_at", 0L)
                val inGracePeriod   = (currentTime - lockDismissedAt) < POST_LOCK_GRACE_MS

                if (isScreenOn()) {
                    val foregroundApp = getForegroundApp(this@UngkerService)
                    val dfManager = DeepFrictionManager(this@UngkerService)

                    // Identifikasi apakah ini aplikasi distraksi
                    val category = if (foregroundApp != null) dfManager.getCategory(foregroundApp) else null
                    val isDistractionApp = category != null

                    val tzPref = prefs.getInt("sholat_tz", 7)
                    val nowSec = getNowSecInTz(tzPref)
                    val activePrayer = cachedPrayerTimes?.let { checkPrayerWindow(it, nowSec, SHOLAT_WINDOW_SEC) }
                    val sholatLockEnabled = prefs.getBoolean("feature_sholat_lock_enabled", true)
                    val inPrayerWindow = activePrayer != null && prefs.contains("sholat_city_name") && sholatLockEnabled

                    if (inPrayerWindow && !checkHasPledgeCredit() && !inGracePeriod && !isLockActivityVisible) {
                        if (currentTime - sozalatLockShownAt > LOCK_SHOW_COOLDOWN) {
                            val target = if (foregroundApp != null && foregroundApp != packageName && foregroundApp != launcherPkg) foregroundApp else packageName
                            showLockScreen(SholatLockActivity::class.java, target, LocaleManager.LF("sholat_time_of", LocaleManager.prayerLabel(activePrayer)), LocaleManager.L("sholat_lock_desc"), NOTIF_ID_LOCK, activePrayer)
                            sozalatLockShownAt = currentTime
                            lastKnownForeground = ""
                        }
                    } else if (foregroundApp != null && foregroundApp != packageName && foregroundApp != launcherPkg) {
                        distractionExitStartTime = 0L

                        // 1. DETEKSI APP HOPPING & CLEAR SESI LAMA
                        val currentActive = dfManager.getCurrentlyActiveApp()
                        if (isDistractionApp && currentActive != null && currentActive != foregroundApp) {
                            Log.d("UngkerService", "App Hopping Detected: $currentActive -> $foregroundApp. Clearing session.")
                            dfManager.clearCurrentlyActiveApp()
                        }

                        // 1b. NOTIFIKASI JIKA MEDSOS BELUM DIBLOKIR
                        if (!isLockActivityVisible) {
                            val isCommApp = dfManager.isCommunicationApp(foregroundApp)
                            val isSocialMedia = dfManager.isSocialMediaApp(foregroundApp)
                            val isBlocked = dfManager.isAppBlocked(foregroundApp)
                            
                            if (isSocialMedia && !isBlocked && !isCommApp) {
                                showUnblockedSocialMediaNotification(foregroundApp)
                            }
                        }

                        // 2. ENFORCE DEEP FRICTION
                        if (isDistractionApp && dfManager.shouldShowFriction(foregroundApp)) {
                            if (currentTime - deepFrictionShownAt > 3000L && !isLockActivityVisible) {
                                if (isDeepFrictionPending && pendingTargetPackage == foregroundApp) {
                                    val pendingElapsed = currentTime - deepFrictionPendingStartTime
                                    if (pendingElapsed < 5000L) {
                                        // Still waiting for resolution, skip this check
                                        delay(MONITOR_INTERVAL_ACTIVE)
                                        continue
                                    }
                                }
                                if (isDeepFrictionPending && dfManager.getCurrentlyActiveApp() == foregroundApp) {
                                    isDeepFrictionPending = false
                                    pendingTargetPackage = null
                                }
                                showLockScreen(DeepFrictionActivity::class.java, foregroundApp, LocaleManager.L("settings_deep_friction_title"), LocaleManager.LF("notif_friction_text", appLabel(foregroundApp)), NOTIF_ID_LOCK)
                                isDeepFrictionPending = true
                                pendingTargetPackage = foregroundApp
                                deepFrictionPendingStartTime = currentTime
                                deepFrictionShownAt = currentTime
                            }
                            lastKnownForeground = ""
                            delay(MONITOR_INTERVAL_ACTIVE)
                            continue
                        }

                        // 3. LOGIKA NORMAL (Kredit & Limit)
                        if (foregroundApp != lastKnownForeground) {
                            lastKnownForeground = foregroundApp
                            creditSessionStart = currentTime
                            creditAtSessionStart = cachedRemainingCredit
                        }

                        val locked = checkAndApplyLock(foregroundApp, currentTime, regularLockShownAt, inGracePeriod)
                        if (locked) {
                            regularLockShownAt = currentTime
                        }

                        if (!isLockActivityVisible) {
                            val limitMs = cachedSocialMediaLimitMinutes * 60 * 1000L
                            val hardLockThresholdMs = limitMs + (30 * 60 * 1000L)
                            
                            // Membaca ulang event sehari penuh itu mahal, cukup tiap 5 detik
                            if (currentTime - lastUsageCalcMs >= 5_000L) {
                                socialMediaTimeUsedMs = getDistractionTodayMs(this@UngkerService)
                                lastUsageCalcMs = currentTime
                            }
                            val totalUsageAllDistractions = socialMediaTimeUsedMs
                            val isTempUnlockActive = currentTime < tempSocialMediaUnlockExpiryMs
                            if (totalUsageAllDistractions >= hardLockThresholdMs && !cachedIsHardLocked && !isTempUnlockActive) {
                                UnlockManager.activateHardLockUntilTomorrow(prefManager, "limit_exceeded")
                                cachedIsHardLocked = true
                                cachedHardLockDate = prefManager.getHardLockDate()
                            }

                            val isExceeded = (totalUsageAllDistractions >= limitMs && !isTempUnlockActive) || cachedIsHardLocked
                            if (!inGracePeriod && isExceeded && cachedBlockedApps.contains(foregroundApp) && currentTime - socialMediaLockShownAt > LOCK_SHOW_COOLDOWN) {
                                prefManager.setSocialMediaTimeUsedMs(totalUsageAllDistractions)
                                showLockScreen(SocialMediaLockActivity::class.java, foregroundApp, LocaleManager.L(if (cachedIsHardLocked) "social_lock_hard" else "social_lock_title"), LocaleManager.L(if (cachedIsHardLocked) "social_lock_hard_desc" else "social_lock_desc"), NOTIF_ID_LOCK, null)
                                socialMediaLockShownAt = currentTime
                            }

                            if (currentTime - lastSocialMediaWriteMs >= 5_000L) {
                                prefManager.setSocialMediaTimeUsedMs(totalUsageAllDistractions)
                                lastSocialMediaWriteMs = currentTime
                            }
                        }
                    } else {
                        // User keluar dari aplikasi atau ke Home
                        if (distractionExitStartTime == 0L) distractionExitStartTime = currentTime
                        val activeApp = dfManager.getCurrentlyActiveApp()

                        if (lastKnownForeground != "" && lastKnownForeground != activeApp) {
                            if (dfManager.getCategory(lastKnownForeground) != null && !isLockActivityVisible) {
                                // Tunggu 2 detik sebelum benar-benar menganggap user keluar
                                // agar tidak sering reset session jika UsageStats flicker
                                if (currentTime - distractionExitStartTime > 2000L) {
                                    lastKnownForeground = ""
                                    creditSessionStart = 0L 
                                    isDeepFrictionPending = false
                                    pendingTargetPackage = null
                                }
                            } else {
                                lastKnownForeground = ""
                                creditSessionStart = 0L
                            }
                        }

                        if (currentTime - distractionExitStartTime > 60000L) {
                            if (activeApp != null) {
                                dfManager.clearCurrentlyActiveApp()
                                lastKnownForeground = ""
                                isDeepFrictionPending = false
                                pendingTargetPackage = null
                            }
                            distractionExitStartTime = 0L
                        }
                    }
                } else {
                    val dfManager = DeepFrictionManager(this@UngkerService)
                    if (dfManager.getCurrentlyActiveApp() != null) { dfManager.clearCurrentlyActiveApp() }
                    lastKnownForeground = ""
                    distractionExitStartTime = 0L
                    creditSessionStart = 0L
                    isDeepFrictionPending = false
                    pendingTargetPackage = null
                }

                val interval = if (isScreenOn()) MONITOR_INTERVAL_ACTIVE else MONITOR_INTERVAL_SCREEN_OFF
                delay(interval)
            }
        }
    }

    private fun updatePrayerTimesCache() {
        val tz  = prefs.getInt("sholat_tz", 7)
        val tzId = if (tz >= 0) "GMT+$tz" else "GMT$tz"
        val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone(tzId))
        
        try {
            val lat = prefs.getFloat("sholat_lat", -6.2088f).toDouble()
            val lng = prefs.getFloat("sholat_lng", 106.8456f).toDouble()
            
            val pt = hitungWaktuSholat(
                cal.get(java.util.Calendar.YEAR), cal.get(java.util.Calendar.MONTH) + 1, cal.get(java.util.Calendar.DAY_OF_MONTH),
                lat, lng, tz
            )
            
            cachedPrayerTimes = mapOf(
                "Subuh"   to pt.subuhSec,
                "Dzuhur"  to pt.dzuhurSec,
                "Ashar"   to pt.asharSec,
                "Maghrib" to pt.maghribSec,
                "Isya"    to pt.isyaSec
            )
        } catch (e: Exception) { cachedPrayerTimes = null }
    }
    
    private fun schedulePrayerNotifications() {
        if (!prefs.getBoolean("feature_prayer_notification_enabled", true)) return
        val prayerTimes = cachedPrayerTimes ?: return
        val minutesBefore = prefs.getInt("prayer_notification_minutes_before", 10)
        val nowMs = System.currentTimeMillis()
        val nowSec = getNowSecInTz(prefs.getInt("sholat_tz", 7))
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager

        for ((prayerName, prayerSec) in prayerTimes) {
            val delaySec = prayerSec - minutesBefore * 60 - nowSec
            if (delaySec > 0) scheduleExactAlarm(prayerName, nowMs + (delaySec * 1000).toLong(), minutesBefore, alarmManager)
        }
    }

    private fun scheduleExactAlarm(prayerName: String, triggerAtMillis: Long, minutesBefore: Int, alarmManager: android.app.AlarmManager) {
        val intent = Intent(this, PrayerNotificationReceiver::class.java).apply {
            putExtra(PrayerNotificationReceiver.EXTRA_PRAYER_NAME, prayerName)
            putExtra(PrayerNotificationReceiver.EXTRA_MINUTES_BEFORE, minutesBefore)
        }
        
        val pendingIntent = PendingIntent.getBroadcast(
            this,
            prayerName.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        // Android 14+ tidak memberi izin alarm tepat secara default: pakai alarm biasa
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            alarmManager.setAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        } else {
            alarmManager.setExactAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    private fun checkAndApplyLock(
        foregroundApp: String,
        currentTime: Long,
        regularLockShownAt: Long,
        inGracePeriod: Boolean
    ): Boolean {
        // Izin khusus: isLockActivityVisible dan inGracePeriod menghentikan UI Lock, 
        // tapi TIDAK menghentikan pengurangan kredit jika di bawah.
        if (isLockActivityVisible) return false

        if (!cachedBlockedApps.contains(foregroundApp)) return false

        // Start session if not started
        if (creditSessionStart == 0L) {
            creditSessionStart   = currentTime
            creditAtSessionStart = cachedRemainingCredit
        }

        val elapsed = currentTime - creditSessionStart
        val currentEffectiveCredit = maxOf(0L, creditAtSessionStart - elapsed)
        
        // Update local cache untuk sinkronisasi UI/Notif
        cachedRemainingCredit = currentEffectiveCredit

        // Sync ke SharedPreferences setiap 2 detik (lebih jarang agar hemat IO)
        if (currentTime - lastCreditWriteMs >= 2000L) {
            prefs.edit { putLong("remaining_credit", currentEffectiveCredit) }
            lastCreditWriteMs = currentTime
        }

        // Tampilkan Lock Screen jika kredit habis DAN tidak dalam grace period
        if (currentEffectiveCredit <= 0 && !inGracePeriod && !checkHasPledgeCredit()) {
            if (currentTime - regularLockShownAt > 3_000L || regularLockShownAt == 0L) {
                showLockScreen(
                    LockActivity::class.java, foregroundApp,
                    LocaleManager.L("lock_title"), LocaleManager.L("lock_desc"),
                    NOTIF_ID_LOCK, null
                )
                return true
            }
        }
        
        return false
    }

    private fun showLockScreen(targetClass: Class<*>, targetPackage: String, notifTitle: String, notifText: String, notifId: Int, activePrayer: String? = null) {
        // ── STEP 1: WakeLock untuk memastikan sistem tetap terjaga saat memproses intent ──
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            @Suppress("DEPRECATION")
            val wakeLock = pm.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "Ungker:LockWakeup"
            )
            wakeLock.acquire(3_000L)
        } catch (_: Exception) {}

        // ── STEP 2: Intent dengan semua flag yang dibutuhkan ──────────────────────
        val lockIntent = Intent(this, targetClass).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                        Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
            )
            putExtra("target_package", targetPackage)
            activePrayer?.let { putExtra("active_prayer", it) }
        }

        // ── STEP 3: Priority 1 — Coba AccessibilityService (best for Oppo/Xiaomi/Vivo) ──
        UngkerAccessibilityService.instance?.let { service ->
            try {
                service.startActivity(lockIntent)
                // Accessibility Service started successfully, no need for notification fallback
                return
            } catch (e: Exception) {
                // Fall through to next fallback
            }
        }

        // ── STEP 4: Fallback — Direct startActivity dari Service ─────────────────────
        // Ini bekerja jika SYSTEM_ALERT_WINDOW (overlay) sudah diberikan
        try {
            lockIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(lockIntent)
            return
        } catch (e: Exception) {
            Log.w("UngkerService", "Direct startActivity gagal: ${e.message}")
            // Lanjut ke notification fallback
        }

        // ── STEP 5: Fallback — FullScreenIntent notification ───────────────────
        // Ini hanya needed jika Accessibility belum di-enable
        val pendingFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        else
            PendingIntent.FLAG_UPDATE_CURRENT

        val fullScreenPendingIntent = PendingIntent.getActivity(this, notifId, lockIntent, pendingFlags)

        val notification = NotificationCompat.Builder(this, CHANNEL_LOCK)
            .setSmallIcon(R.drawable.ic_notif)
            .setColor(LightTheme.green.toArgb())
            .setContentTitle(notifTitle)
            .setContentText(notifText)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setVibrate(longArrayOf(0, 400, 200, 400))
            .build()

        @Suppress("DEPRECATION")
        notification.flags = notification.flags or Notification.FLAG_SHOW_LIGHTS

        try {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(notifId, notification)
        } catch (_: Exception) {}
    }

    private fun appLabel(pkg: String): String = namaAplikasi(pkg) ?: pkg

    private fun showUnblockedSocialMediaNotification(packageName: String) {
        val currentTime = System.currentTimeMillis()
        if (currentTime - lastUnblockedWarnShownAt < UNBLOCKED_NOTIF_COOLDOWN) return
        lastUnblockedWarnShownAt = currentTime

        try {
            val appName = appLabel(packageName)

            // Intent untuk Activity yang akan muncul di depan (Lock Screen)
            val lockIntent = Intent(this, SocialMediaLockActivity::class.java).apply {
                putExtra("target_package", packageName) // Kunci harus sesuai dengan Activity
                putExtra("is_warning", true)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }

            val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            val fullScreenPendingIntent = PendingIntent.getActivity(this, NOTIF_ID_UNBLOCKED_WARN, lockIntent, pendingFlags)

            val notification = NotificationCompat.Builder(this, CHANNEL_WARNING)
                .setSmallIcon(R.drawable.ic_notif)
            .setColor(LightTheme.green.toArgb())
                .setContentTitle(LocaleManager.LF("service_not_secured", appName))
                .setContentText(LocaleManager.L("service_app_not_enabled"))
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setFullScreenIntent(fullScreenPendingIntent, true) // Muncul di depan layar
                .setContentIntent(fullScreenPendingIntent)
                .setAutoCancel(true)
                .setDefaults(Notification.DEFAULT_VIBRATE or Notification.DEFAULT_LIGHTS)
                .setVibrate(longArrayOf(0, 500, 200, 500))
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setLights(Color.RED, 3000, 3000)
                .build()

            // Tampilkan Notifikasi
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(NOTIF_ID_UNBLOCKED_WARN, notification)

            // Wake up screen secara paksa
            try {
                val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
                @Suppress("DEPRECATION")
                val wakeLock = pm.newWakeLock(PowerManager.FULL_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP or PowerManager.ON_AFTER_RELEASE, "Ungker:UnblockWarn")
                wakeLock.acquire(10_000L)
            } catch (e: Exception) {
                Log.e("UngkerService", "WakeLock error: ${e.message}")
            }

        } catch (e: Exception) {
            Log.e("UngkerService", "Failed to show unblocked warning: ${e.message}")
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun setupNotificationChannels() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Channel Guardian: low importance, cukup untuk foreground service
        // (membuat ulang channel yang sudah ada hanya memperbarui nama & deskripsinya sesuai bahasa)
        nm.createNotificationChannel(NotificationChannel(CHANNEL_GUARDIAN, LocaleManager.L("channel_guardian"), NotificationManager.IMPORTANCE_LOW))

        // Channel Warning: IMPORTANCE_HIGH agar popup di layar dan berdering
        NotificationChannel(CHANNEL_WARNING, LocaleManager.L("channel_warning"), NotificationManager.IMPORTANCE_HIGH).apply {
            description = LocaleManager.L("channel_warning_desc")
            setShowBadge(true)
            enableLights(true)
            lightColor = Color.RED
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 500, 200, 500)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setBypassDnd(true)
            // Hapus suara (hanya getar)
            setSound(null, null)
        }.also { nm.createNotificationChannel(it) }

        // Channel Lock: IMPORTANCE_HIGH wajib agar fullScreenIntent bisa ditrigger
        // Jika channel sudah ada dengan importance berbeda, user perlu clear app data
        NotificationChannel(CHANNEL_LOCK, LocaleManager.L("channel_lock"), NotificationManager.IMPORTANCE_HIGH).apply {
            description = LocaleManager.L("channel_lock_desc")
            setShowBadge(true)
            enableLights(true)
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 400, 200, 400)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setBypassDnd(true)   // Bypass Do Not Disturb agar lock selalu tampil
        }.also { nm.createNotificationChannel(it) }

        // Channel Permission
        NotificationChannel(CHANNEL_PERMISSION, LocaleManager.L("service_permission_required"), NotificationManager.IMPORTANCE_HIGH).also {
            nm.createNotificationChannel(it)
        }
        
        // Channel Prayer Reminder - Vibration only, no sound
        NotificationChannel(CHANNEL_PRAYER_REMINDER, LocaleManager.L("sholat_card_title"), NotificationManager.IMPORTANCE_HIGH).apply {
            description = LocaleManager.L("settings_prayer_notif_desc")
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 500, 200, 500, 200, 500, 200, 500, 200, 500)
            setShowBadge(false)
            setSound(null, null)
        }.also { nm.createNotificationChannel(it) }
    }

    private fun getForegroundApp(context: Context): String? {
        return try {
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val now = System.currentTimeMillis()

            // Cek transisi ACTIVITY_RESUMED dalam 2 detik terakhir (Sangat Cepat)
            val events = usm.queryEvents(now - 2000, now)
            val event  = android.app.usage.UsageEvents.Event()
            var lastApp: String? = null
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                if (event.eventType == android.app.usage.UsageEvents.Event.ACTIVITY_RESUMED) {
                    lastApp = event.packageName
                }
            }

            if (lastApp != null) {
                return if (lastApp == context.packageName) null else lastApp
            }

            // Fallback: Cek via queryUsageStats jika queryEvents gagal (lebih "sticky")
            val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, now - 5000, now)
            var lastTime = 0L

            if (stats != null && stats.isNotEmpty()) {
                for (s in stats) {
                    if (s.lastTimeUsed > lastTime) {
                        lastTime = s.lastTimeUsed
                        lastApp = s.packageName
                    }
                }
            }

            if (lastApp == context.packageName) null else lastApp
        } catch (e: Exception) { null }
    }

    private fun getLauncherPackageName(): String {
        return try {
            val intent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_HOME) }
            val resolveInfo = packageManager.resolveActivity(intent, android.content.pm.PackageManager.MATCH_DEFAULT_ONLY)
            resolveInfo?.activityInfo?.packageName ?: ""
        } catch (e: Exception) { "" }
    }

    private fun isScreenOn(): Boolean {
        val pm = getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
        return try {
            pm.isInteractive
        } catch (e: Exception) { true }
    }

    override fun onDestroy() {
        super.onDestroy()
        prefs.unregisterOnSharedPreferenceChangeListener(prefListener)
        serviceScope.cancel()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}