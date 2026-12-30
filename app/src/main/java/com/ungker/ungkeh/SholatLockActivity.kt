package com.ungker.ungkeh

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.app.KeyguardManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import java.util.Calendar
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ─── Konstanta ──────────────────────────────────────────────────────────────

const val PLEDGE_CREDIT_MS    = 2L * 60 * 1000
const val SHOLAT_WINDOW_MS     = 10L * 60 * 1000
const val PLEDGE_PREFS         = "UNGKER_PREF"
const val GRACE_DISMISS_MS     = 8_000L
const val SHOLAT_CHECK_DELAY   = 5_000L
const val PLEDGE_CHECK_DELAY   = 2_000L
const val WINDOW_UPDATE_DELAY  = 1_000L
const val UNLOCK_DELAY_MS      = 800L

fun isWithinPrayerWindow(context: Context): Pair<Boolean, String> {
    val sp = context.getSharedPreferences(PLEDGE_PREFS, Context.MODE_PRIVATE)
    if (!sp.contains("sholat_city_name")) return false to ""

    val lat = sp.getFloat("sholat_lat", -6.2088f).toDouble()
    val lng = sp.getFloat("sholat_lng", 106.8456f).toDouble()
    val tz  = sp.getInt("sholat_tz", 7)
    
    val tzId = if (tz >= 0) "GMT+$tz" else "GMT$tz"
    val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone(tzId))
    
    val pt  = try { hitungWaktuSholat(cal.get(java.util.Calendar.YEAR), cal.get(java.util.Calendar.MONTH) + 1, cal.get(java.util.Calendar.DAY_OF_MONTH), lat, lng, tz) } catch (_: Exception) { return false to "" }
    
    val nowSec = getNowSecInTz(tz)
    val prayers = mapOf(
        "Subuh"   to pt.subuhSec,
        "Dzuhur"  to pt.dzuhurSec,
        "Ashar"   to pt.asharSec,
        "Maghrib" to pt.maghribSec,
        "Isya"    to pt.isyaSec
    )
    val name = checkPrayerWindow(prayers, nowSec, 600.0)
    return (name != null) to (name ?: "")
}

fun hasPledgeCredit(context: Context): Boolean {
    val sp = context.getSharedPreferences(PLEDGE_PREFS, Context.MODE_PRIVATE)
    return System.currentTimeMillis() < sp.getLong("sholat_pledge_credit_expiry", 0L)
}

fun pledgeWasUsedAndExpired(context: Context): Boolean {
    val sp = context.getSharedPreferences(PLEDGE_PREFS, Context.MODE_PRIVATE)
    val expiry = sp.getLong("sholat_pledge_credit_expiry", 0L)
    val sessionKey = sp.getString("sholat_pledge_session_key", "") ?: ""
    if (expiry == 0L || sessionKey.isEmpty()) return false
    if (System.currentTimeMillis() < expiry) return false
    return sessionKey == getCurrentPrayerSessionKey(context)
}

fun getCurrentPrayerSessionKey(context: Context): String {
    val sp  = context.getSharedPreferences(PLEDGE_PREFS, Context.MODE_PRIVATE)
    if (!sp.contains("sholat_city_name")) return ""

    val lat = sp.getFloat("sholat_lat", -6.2088f).toDouble()
    val lng = sp.getFloat("sholat_lng", 106.8456f).toDouble()
    val tz  = sp.getInt("sholat_tz", 7)
    
    val tzId = if (tz >= 0) "GMT+$tz" else "GMT$tz"
    val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone(tzId))
    
    val pt  = try { hitungWaktuSholat(cal.get(java.util.Calendar.YEAR), cal.get(java.util.Calendar.MONTH) + 1, cal.get(java.util.Calendar.DAY_OF_MONTH), lat, lng, tz) } catch (_: Exception) { return "" }
    
    val nowSec = getNowSecInTz(tz)
    val prayers = mapOf(
        "Subuh"   to pt.subuhSec,
        "Dzuhur"  to pt.dzuhurSec,
        "Ashar"   to pt.asharSec,
        "Maghrib" to pt.maghribSec,
        "Isya"    to pt.isyaSec
    )
    val name = checkPrayerWindow(prayers, nowSec, 600.0)
    val dateStr = "%04d-%02d-%02d".format(cal.get(java.util.Calendar.YEAR), cal.get(java.util.Calendar.MONTH) + 1, cal.get(java.util.Calendar.DAY_OF_MONTH))
    
    return if (name != null) "${dateStr}_$name" else ""
}

fun savePledgeCredit(context: Context) {
    val sp = context.getSharedPreferences(PLEDGE_PREFS, Context.MODE_PRIVATE)
    val now = System.currentTimeMillis()
    sp.edit(commit = true) {
        putLong("sholat_pledge_credit_expiry", now + PLEDGE_CREDIT_MS)
        putString("sholat_pledge_session_key", getCurrentPrayerSessionKey(context))
        putLong("lock_dismissed_at", now)
    }
}

class SholatLockActivity : ComponentActivity() {
    private var targetPackage: String? = null
    private var activePrayerFromIntent: String? = null
    private val scope = CoroutineScope(Dispatchers.Main + Job())
    private var dndApplied = false
    private var originalDndFilter = NotificationManager.INTERRUPTION_FILTER_ALL
    private var fullOverlay: View? = null

    override fun onResume() {
        super.onResume()
        UngkerService.isLockActivityVisible = true
        moveTaskToFront()
    }

    private fun moveTaskToFront() {
        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        try { am.moveTaskToFront(taskId, 0) } catch (_: Exception) {}
    }

    override fun onPause() {
        super.onPause()
        if (!isFinishing) checkAndRelaunch()
    }

    private fun checkAndRelaunch() {
        scope.launch {
            delay(300)
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            val isInteractive = pm.isInteractive

            if (isInteractive && !isFinishing && isWithinPrayerWindow(this@SholatLockActivity).first && !hasPledgeCredit(this@SholatLockActivity)) {
                val intent = Intent(this@SholatLockActivity, SholatLockActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_NO_ANIMATION)
                    targetPackage?.let { putExtra("target_package", it) }
                    activePrayerFromIntent?.let { putExtra("active_prayer", it) }
                }
                startActivity(intent)
            }
        }
    }

    private fun excludeGestures() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val rootView = window.decorView.findViewById<View>(android.R.id.content)
            rootView.post {
                val rects = mutableListOf<android.graphics.Rect>()
                // Exclude bottom area for Home gesture (usually ~200px)
                rects.add(android.graphics.Rect(0, rootView.height - 200, rootView.width, rootView.height))
                // Exclude side areas for Back gesture
                rects.add(android.graphics.Rect(0, 0, 100, rootView.height))
                rects.add(android.graphics.Rect(rootView.width - 100, 0, rootView.width, rootView.height))
                rootView.systemGestureExclusionRects = rects
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra("target_package")?.let { targetPackage = it }
        intent.getStringExtra("active_prayer")?.let { activePrayerFromIntent = it }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        targetPackage = intent.getStringExtra("target_package")
        activePrayerFromIntent = intent.getStringExtra("active_prayer")
        UngkerService.isLockActivityVisible = true
        applyDndBlock()
        setupLockFlags()
        addTotalLockOverlay()
        excludeGestures()
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) { override fun handleOnBackPressed() {} })
        val isExpiredMode = pledgeWasUsedAndExpired(this)
        scope.launch {
            while (true) { // Changed from while(isActive) to a safer while(true) with try-catch for CancellationException
                try {
                    delay(SHOLAT_CHECK_DELAY)
                    if (!isWithinPrayerWindow(this@SholatLockActivity).first) { finish(); break }
                } catch (e: CancellationException) {
                    // Coroutine was cancelled, exit loop gracefully
                    break
                }
            }
        }
        setContent { SideEffect { applyImmersiveMode() }; SholatLockScreen(isExpiredMode = isExpiredMode, initialPrayerName = activePrayerFromIntent ?: "", onUnlocked = { launchTargetAndFinish() }) }
    }

    @Suppress("DEPRECATION")
    private fun setupLockFlags() {
        window.addFlags(
            WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
            WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
        )
        // Build debug boleh ditangkap layarnya untuk pemeriksaan visual
        if (applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE == 0) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as android.app.KeyguardManager
            keyguardManager.requestDismissKeyguard(this, null)
        }
    }

    private fun applyImmersiveMode() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }

    private fun addTotalLockOverlay() {
        if (!android.provider.Settings.canDrawOverlays(this)) return
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_SYSTEM_ERROR,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT
        )
        params.gravity = Gravity.TOP
        val overlay = View(this).apply { setBackgroundColor(android.graphics.Color.TRANSPARENT) }
        try { wm.addView(overlay, params); fullOverlay = overlay } catch (e: Exception) {}
    }

    private fun removeTotalLockOverlay() {
        fullOverlay?.let { val wm = getSystemService(WINDOW_SERVICE) as WindowManager; try { wm.removeView(it) } catch (_: Exception) {}; fullOverlay = null }
    }

    override fun onUserLeaveHint() { super.onUserLeaveHint(); if (!hasPledgeCredit(this)) checkAndRelaunch() }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) { UngkerService.isLockActivityVisible = true; applyImmersiveMode() }
        else { if (!isFinishing) checkAndRelaunch() }
    }

    private fun applyDndBlock() {
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        if (nm.isNotificationPolicyAccessGranted && !dndApplied) {
            originalDndFilter = nm.currentInterruptionFilter
            nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_NONE)
            dndApplied = true
        }
    }

    private fun launchTargetAndFinish() {
        scope.launch {
            UngkerService.isLockActivityVisible = false
            removeTotalLockOverlay()
            delay(300L)
            val intentBack = targetPackage?.let { packageManager.getLaunchIntentForPackage(it) }
            intentBack?.let { it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(it) }
            finish()
        }
    }

    // Added dispatchKeyEvent to intercept Home and Recents buttons
    @SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        // Block Home button
        if (event.keyCode == KeyEvent.KEYCODE_HOME) {
            if (event.action == KeyEvent.ACTION_DOWN) {
                return true // Consume the event
            }
        }
        // Block Recents (App Switch) button
        if (event.keyCode == KeyEvent.KEYCODE_APP_SWITCH) {
            if (event.action == KeyEvent.ACTION_DOWN) {
                return true // Consume the event
            }
        }
        // Allow other key events to be handled normally
        return super.dispatchKeyEvent(event)
    }

    override fun onDestroy() {
        if (dndApplied) {
            val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            try {
                nm.setInterruptionFilter(originalDndFilter)
            } catch (_: Exception) {}
        }
        super.onDestroy()
        UngkerService.isLockActivityVisible = false
        removeTotalLockOverlay()
        scope.cancel()
    }
}

@Composable
fun SholatLockScreen(isExpiredMode: Boolean, initialPrayerName: String, onUnlocked: () -> Unit) {
    val context = LocalContext.current
    val sp = remember { context.getSharedPreferences(PLEDGE_PREFS, Context.MODE_PRIVATE) }
    val isDarkMode = remember { sp.getBoolean("dark_mode", false) }
    var creditExpiredNow by remember { mutableStateOf(isExpiredMode) }
    var remainingWindowSec by remember { mutableLongStateOf(0L) }
    var activePrayerName by remember { mutableStateOf(initialPrayerName) }

    LaunchedEffect(Unit) {
        while (!creditExpiredNow) {
            delay(PLEDGE_CHECK_DELAY)
            if (pledgeWasUsedAndExpired(context)) creditExpiredNow = true
        }
    }

    // Auto refresh location if GPS mode is on
    LaunchedEffect(Unit) {
        if (sp.getBoolean("sholat_gps_mode", false)) {
            getGpsLocation(context, onSuccess = { lat, lng, tz, label ->
                sp.edit(commit = true) {
                    putFloat("sholat_lat", lat.toFloat())
                    putFloat("sholat_lng", lng.toFloat())
                    putInt("sholat_tz", tz)
                    putString("sholat_city_name", label)
                }
            }, onFail = {})
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            val (inWindow, name) = isWithinPrayerWindow(context)
            if (inWindow) {
                activePrayerName = name
                val lat = sp.getFloat("sholat_lat", -6.2088f).toDouble()
                val lng = sp.getFloat("sholat_lng", 106.8456f).toDouble()
                val tz = sp.getInt("sholat_tz", 7)

                val tzId = if (tz >= 0) "GMT+$tz" else "GMT$tz"
                val cal = Calendar.getInstance(java.util.TimeZone.getTimeZone(tzId))

                val pt = hitungWaktuSholat(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH), lat, lng, tz)

                val pSec = when (name) {
                    "Subuh" -> pt.subuhSec
                    "Dzuhur" -> pt.dzuhurSec
                    "Ashar" -> pt.asharSec
                    "Maghrib" -> pt.maghribSec
                    else -> pt.isyaSec
                }
                remainingWindowSec = maxOf(0L, (pSec + 600.0 - getNowSecInTz(tz)).toLong())
            }
            delay(WINDOW_UPDATE_DELAY)
        }
    }

    UngkerTheme(isDarkMode) {
        KerangkaKunci(
            judul = LocaleManager.LF("sholat_time_of", LocaleManager.prayerLabel(activePrayerName)),
            keterangan = if (remainingWindowSec > 0) LocaleManager.LF("sholat_remaining", remainingWindowSec / 60, remainingWindowSec % 60) else null,
            penuh = true,
            aksi = { Ganti(creditExpiredNow) { habis -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (habis) {
                    Text(LocaleManager.L("sholat_final_desc"), style = MaterialTheme.typography.bodyLarge)
                } else if (remember { sp.getString("user_role", "personal") } == "parent") {
                    ParentPasswordInputField(savedPassword = remember { sp.getString("parent_password", "") ?: "" }, onUnlocked = onUnlocked)
                } else {
                    PledgeInputField(onUnlocked = onUnlocked)
                }
            } } }
        ) {
            AnimatedVisibility(creditExpiredNow) {
                Text(LocaleManager.L("sholat_lock_desc"), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(bottom = 16.dp))
            }
            Text(
                "إِنَّ الصَّلَاةَ كَانَتْ عَلَى الْمُؤْمِنِينَ كِتَابًا مَّوْقُوتًا",
                style = AyatStyle.copy(fontSize = 25.sp, lineHeight = 52.sp, textAlign = TextAlign.Right),
                modifier = Modifier.fillMaxWidth()
            )
            Text(LocaleManager.L("sholat_quote"), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** Kolom isian putih, supaya terbaca di atas kelima warna langit. */
@Composable
private fun warnaKolom() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = LightTheme.textPrimary, unfocusedTextColor = LightTheme.textPrimary,
    disabledTextColor = LightTheme.textPrimary, errorTextColor = LightTheme.textPrimary,
    focusedContainerColor = Color.White, unfocusedContainerColor = Color.White,
    disabledContainerColor = Color.White, errorContainerColor = Color.White,
    focusedPlaceholderColor = LightTheme.textMuted, unfocusedPlaceholderColor = LightTheme.textMuted,
    errorPlaceholderColor = LightTheme.textMuted,
    cursorColor = LightTheme.green, errorCursorColor = LightTheme.red,
    focusedBorderColor = LightTheme.green, unfocusedBorderColor = Color.Transparent,
    disabledBorderColor = Color.Transparent, errorBorderColor = LightTheme.red,
)

/** Pesan di atas warna langit; ikon membedakan benar dan salah karena merah/hijau tidak terbaca di sana. */
@Composable
private fun PesanKolom(kunci: String?, benar: Boolean) = Ganti(kunci to benar) { (kunci, benar) ->
    if (kunci != null) Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
        Icon(if (benar) Icons.Default.CheckCircle else Icons.Default.Error, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(LocaleManager.L(kunci), style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun ParentPasswordInputField(savedPassword: String, onUnlocked: () -> Unit) {
    var input by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }
    var success by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        delay(600)
        try { focus.requestFocus() } catch (_: Exception) {}
    }

    Text(LocaleManager.L("sholat_password_title"), style = MaterialTheme.typography.titleMedium)
    OutlinedTextField(
        value = input,
        onValueChange = {
            if (success) return@OutlinedTextField
            input = it
            isError = false
            if (it == savedPassword) {
                success = true
                savePledgeCredit(context)
                scope.launch {
                    delay(UNLOCK_DELAY_MS)
                    onUnlocked()
                }
            }
        },
        modifier = Modifier.fillMaxWidth().focusRequester(focus),
        placeholder = { Text(LocaleManager.L("sholat_parent_password_placeholder")) },
        singleLine = true,
        enabled = !success,
        isError = isError,
        shape = MaterialTheme.shapes.medium,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done, keyboardType = KeyboardType.Password),
        keyboardActions = KeyboardActions(onDone = { if (!success) isError = input != savedPassword }),
        colors = warnaKolom()
    )
    PesanKolom(if (success) "sholat_unlock_password" else if (isError) "sholat_password_error" else null, benar = success)
}

@Composable
private fun PledgeInputField(onUnlocked: () -> Unit) {
    var input by remember { mutableStateOf("") }
    var success by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        delay(600)
        try { focus.requestFocus() } catch (_: Exception) {}
    }

    val pledgeText = LocaleManager.getPledgeText()
    val cocok = pledgeText.commonPrefixWith(input.trimStart(), ignoreCase = true).length
    val salah = input.trim().length > cocok

    // Bagian yang sudah diketik benar digarisbawahi, jadi kalimat ini sekaligus penunjuk kemajuan
    Text(
        buildAnnotatedString {
            append(pledgeText)
            addStyle(SpanStyle(textDecoration = TextDecoration.Underline), 0, cocok)
        },
        style = MaterialTheme.typography.titleMedium
    )
    OutlinedTextField(
        value = input,
        onValueChange = { new ->
            if (success) return@OutlinedTextField
            input = new
            if (new.trim().equals(pledgeText, ignoreCase = true)) {
                success = true
                savePledgeCredit(context)
                scope.launch {
                    delay(UNLOCK_DELAY_MS)
                    onUnlocked()
                }
            }
        },
        modifier = Modifier.fillMaxWidth().focusRequester(focus),
        placeholder = { Text(LocaleManager.L("sholat_pledge_placeholder")) },
        minLines = 2,
        maxLines = 3,
        enabled = !success,
        isError = salah,
        shape = MaterialTheme.shapes.medium,
        keyboardOptions = KeyboardOptions(
            imeAction = ImeAction.Done,
            capitalization = KeyboardCapitalization.Sentences,
            keyboardType = KeyboardType.Text
        ),
        colors = warnaKolom()
    )
    PesanKolom(if (success) "sholat_unlock_pledge" else if (salah) "sholat_pledge_mismatch" else null, benar = success)
}
