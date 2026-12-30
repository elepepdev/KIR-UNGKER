package com.ungker.ungkeh

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import com.ungker.ungkeh.data.PreferenceManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay

class SocialMediaLockActivity : ComponentActivity() {

    private var targetPackage by mutableStateOf<String?>(null)
    private var isWarning by mutableStateOf(false)
    private val serviceScope = CoroutineScope(Dispatchers.Main + Job())

    override fun onRestart() {
        super.onRestart()
        UngkerService.isLockActivityVisible = true
    }

    override fun onStop() {
        super.onStop()
        UngkerService.isLockActivityVisible = false
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        targetPackage = intent.getStringExtra("target_package")
        isWarning = intent.getBooleanExtra("is_warning", false)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)

        targetPackage = intent.getStringExtra("target_package")
        isWarning = intent.getBooleanExtra("is_warning", false)

        setupLockScreenFlags()

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (targetPackage == null) {
                    finish()
                } else {
                    // Keluar ke Home agar aplikasi terlarang ditinggalkan
                    val intent = Intent(Intent.ACTION_MAIN)
                    intent.addCategory(Intent.CATEGORY_HOME)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    startActivity(intent)
                    
                    // Beri jeda waktu agar tidak langsung dikunci oleh kunci lainnya (Grace Period)
                    val sp = getSharedPreferences("UNGKER_PREF", Context.MODE_PRIVATE)
                    sp.edit { putLong("lock_dismissed_at", System.currentTimeMillis()) }
                    
                    finish()
                }
            }
        })

        UngkerService.isLockActivityVisible = true

        setContent {
            val sp = remember { getSharedPreferences("UNGKER_PREF", Context.MODE_PRIVATE) }
            val isDarkMode = remember { sp.getBoolean("dark_mode", false) }
            UngkerTheme(isDarkMode) {
                key(targetPackage, isWarning) {
                    SocialMediaLockScreen(
                        targetPackage = targetPackage,
                        isWarning = isWarning,
                        onDismiss = { finish() }
                    )
                }
            }
        }
    }

    private fun setupLockScreenFlags() {
        @Suppress("DEPRECATION")
        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
            WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
            WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as android.app.KeyguardManager
            keyguardManager.requestDismissKeyguard(this, null)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}

@Composable
fun SocialMediaLockScreen(targetPackage: String?, isWarning: Boolean = false, onDismiss: () -> Unit) {
    val context = LocalContext.current
    // Get PreferenceManager
    val prefs = remember { PreferenceManager(context) }
    val userRole = remember { prefs.getUserRole() }
    val savedPassword = remember { prefs.getParentPassword() }

    // State management for the flow
    val isHardLockedInitially = remember { 
        prefs.isHardLockedUntilTomorrow() || (prefs.hasTakenTempUnlockToday() && !prefs.isSocialMediaTempUnlocked()) 
    }
    
    var currentState by rememberSaveable { 
        mutableStateOf(
            when {
                isWarning -> SocialMediaLockState.WARNING
                isHardLockedInitially -> SocialMediaLockState.HARD_LOCKED
                else -> SocialMediaLockState.INTRODUCTION
            }
        ) 
    }
    
    // Handler functions that need to capture context
    val navigateToHome: () -> Unit = {
        val intent = Intent(Intent.ACTION_MAIN)
        intent.addCategory(Intent.CATEGORY_HOME)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
        context.startActivity(intent)
        
        // Catat waktu tutup agar servis tidak langsung mengunci lagi (Grace Period)
        val sp = context.getSharedPreferences("UNGKER_PREF", Context.MODE_PRIVATE)
        sp.edit { putLong("lock_dismissed_at", System.currentTimeMillis()) }
        
        onDismiss()
    }

    val handleContinue: () -> Unit = {
        val sp = context.getSharedPreferences("UNGKER_PREF", Context.MODE_PRIVATE)
        val limitMinutes = sp.getLong("social_media_limit_minutes", 60L)
        val limitMs = limitMinutes * 60 * 1000L
        
        val bonusMs = 30 * 60 * 1000L
        val newUsedMs = maxOf(0L, limitMs - bonusMs)
        
        val expiryTime = System.currentTimeMillis() + bonusMs
        sp.edit { 
            putLong("social_media_temp_unlock_expiry_ms", expiryTime)
            putLong("social_media_time_used_ms", newUsedMs)
            putBoolean("has_taken_temp_unlock_today", true)
            putLong("lock_dismissed_at", System.currentTimeMillis())
        }
        
        prefs.setIsInUnlockChallenge(false)
        prefs.setQuranPagesReadForUnlock(0)
        onDismiss()
    }
    
    val handleIkhlas: () -> Unit = {
        UnlockManager.activateHardLockUntilTomorrow(prefs, "ikhlas")
        prefs.setIsInUnlockChallenge(false)
        prefs.setQuranPagesReadForUnlock(0)
        
        // Gunakan fungsi navigasi ke Home
        navigateToHome()
    }
    
    Ganti(currentState, gerak = ::menutup) { keadaan ->
        when (keadaan) {
            SocialMediaLockState.INTRODUCTION -> IntroductionScreen(
                onStartChallenge = {
                    prefs.setIsInUnlockChallenge(true)
                    currentState = SocialMediaLockState.READING_CHALLENGE
                },
                onExit = navigateToHome
            )

            SocialMediaLockState.READING_CHALLENGE -> ReadingChallengeScreen(
                onReadMushaf = {
                    val intent = Intent(context, MainActivity::class.java).apply {
                        putExtra("initial_tab", TAB_QURAN)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    }
                    context.startActivity(intent)
                },
                onFinished = {
                    currentState = if (userRole == "parent") SocialMediaLockState.PARENT_PASSWORD else SocialMediaLockState.CHOICE_SCREEN
                },
                onExit = navigateToHome
            )

            SocialMediaLockState.CHOICE_SCREEN -> ChoiceScreen(onChooseContinue = handleContinue, onChooseIkhlas = handleIkhlas)

            SocialMediaLockState.PARENT_PASSWORD -> ParentPasswordUnlockScreen(savedPassword = savedPassword, onUnlock = handleContinue)

            SocialMediaLockState.HARD_LOCKED -> HardLockedScreen(onDismiss = navigateToHome)

            SocialMediaLockState.WARNING -> {
                WarningScreen(
                    targetPackage = targetPackage,
                    onExit = navigateToHome,
                    onEnableProtection = {
                        // Logic to enable for this app
                        val sp = context.getSharedPreferences("UNGKER_PREF", Context.MODE_PRIVATE)
                        val blocked = sp.getStringSet("blocked_apps", emptySet())?.toMutableSet() ?: mutableSetOf()
                        targetPackage?.let { 
                            blocked.add(it)
                            sp.edit { putStringSet("blocked_apps", blocked) }
                        }
                        onDismiss()
                    }
                )
            }
        }
    }
}

enum class SocialMediaLockState {
    INTRODUCTION,
    READING_CHALLENGE,
    CHOICE_SCREEN,
    PARENT_PASSWORD,
    HARD_LOCKED,
    WARNING
}

@Composable
private fun WarningScreen(targetPackage: String?, onExit: () -> Unit, onEnableProtection: () -> Unit) {
    val context = LocalContext.current
    val appName = remember { targetPackage?.let { context.namaAplikasi(it) } ?: LocaleManager.L("social_lock_fallback_app") }
    KerangkaKunci(
        judul = LocaleManager.L("social_warn_title"),
        aksi = {
            Button(onClick = onEnableProtection, modifier = TombolPenuh, shape = MaterialTheme.shapes.medium) {
                Text(LocaleManager.L("social_lock_enable_now"), style = MaterialTheme.typography.titleMedium)
            }
            TextButton(onClick = onExit, modifier = Modifier.fillMaxWidth()) { Text(LocaleManager.L("social_lock_exit")) }
        }
    ) {
        Text(LocaleManager.LF("social_warn_desc", appName), style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun IntroductionScreen(onStartChallenge: () -> Unit, onExit: () -> Unit) {
    KerangkaKunci(
        judul = LocaleManager.L("social_lock_title"),
        keterangan = LocaleManager.L("social_lock_time_desc"),
        aksi = {
            Button(onClick = onStartChallenge, modifier = TombolPenuh, shape = MaterialTheme.shapes.medium) {
                Text(LocaleManager.L("btn_start_reading"), style = MaterialTheme.typography.titleMedium)
            }
            TextButton(onClick = onExit, modifier = Modifier.fillMaxWidth()) { Text(LocaleManager.L("btn_exit_later")) }
        }
    ) {
        Text(LocaleManager.L("social_offer"), style = MaterialTheme.typography.headlineSmall)
    }
}

@Composable
private fun ReadingChallengeScreen(onReadMushaf: () -> Unit, onFinished: () -> Unit, onExit: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { PreferenceManager(context) }
    var currentPages by remember { mutableIntStateOf(prefs.getQuranPagesReadForUnlock()) }

    LaunchedEffect(Unit) {
        while (true) {
            currentPages = prefs.getQuranPagesReadForUnlock()
            if (currentPages >= 5) onFinished()
            delay(1000)
        }
    }

    KerangkaKunci(
        judul = LocaleManager.L("social_read_title"),
        selesai = currentPages,
        total = 5,
        aksi = {
            Button(onClick = onReadMushaf, modifier = TombolPenuh, shape = MaterialTheme.shapes.medium) {
                Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(LocaleManager.L("btn_open_mushaf"), style = MaterialTheme.typography.titleMedium)
            }
            TextButton(onClick = onExit, modifier = Modifier.fillMaxWidth()) { Text(LocaleManager.L("social_lock_exit_short")) }
        }
    ) {
        AngkaHidup(LocaleManager.LF("social_read_count", currentPages), MaterialTheme.typography.displaySmall, color = greenAccent())
        Spacer(Modifier.height(8.dp))
        Text(LocaleManager.L("social_lock_mushaf_hint"), style = MaterialTheme.typography.bodyLarge, color = textSecC())
    }
}

@Composable
private fun ParentPasswordUnlockScreen(savedPassword: String, onUnlock: () -> Unit) {
    var input by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val periksa = {
        if (input == savedPassword) {
            keyboard?.hide()
            onUnlock()
        } else {
            isError = true
        }
    }

    LaunchedEffect(Unit) {
        delay(500)
        focusRequester.requestFocus()
    }

    KerangkaKunci(
        judul = LocaleManager.L("password_dialog_title"),
        keterangan = LocaleManager.L("social_password_desc"),
        aksi = {
            Button(onClick = periksa, modifier = TombolPenuh, shape = MaterialTheme.shapes.medium) {
                Text(LocaleManager.L("btn_unlock"), style = MaterialTheme.typography.titleMedium)
            }
        }
    ) {
        OutlinedTextField(
            value = input,
            onValueChange = {
                input = it
                isError = false
            },
            modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
            label = { Text(LocaleManager.L("password_enter")) },
            singleLine = true,
            isError = isError,
            supportingText = { if (isError) Text(LocaleManager.L("password_wrong"), style = MaterialTheme.typography.bodyMedium) },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { periksa() }),
            shape = MaterialTheme.shapes.medium
        )
    }
}

@Composable
private fun ChoiceScreen(onChooseContinue: () -> Unit, onChooseIkhlas: () -> Unit) {
    KerangkaKunci(
        judul = LocaleManager.L("social_choice_title"),
        keterangan = LocaleManager.L("social_choice_desc"),
        selesai = 5,
        total = 5
    ) {
        Text(LocaleManager.L("social_choice_question"), style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(16.dp))
        Pilihan("social_choice_ikhlas", "social_choice_ikhlas_desc", MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary, onChooseIkhlas)
        Spacer(Modifier.height(12.dp))
        Pilihan("social_choice_continue", "social_choice_continue_desc", cardAltBg(), textPrimC(), onChooseContinue)
    }
}

@Composable
private fun Pilihan(judul: String, keterangan: String, warna: Color, teks: Color, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, color = warna, contentColor = teks) {
        Column(Modifier.padding(20.dp)) {
            Text(LocaleManager.L(judul), style = MaterialTheme.typography.titleLarge)
            Text(LocaleManager.L(keterangan), style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun HardLockedScreen(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val kunci = remember {
        when (PreferenceManager(context).getHardLockReason()) {
            "ikhlas" -> "hard_lock_ikhlas"
            "limit_exceeded" -> "hard_lock_limit"
            else -> "hard_lock_default"
        }
    }
    KerangkaKunci(
        judul = LocaleManager.L("${kunci}_title"),
        aksi = {
            Button(onClick = onDismiss, modifier = TombolPenuh, shape = MaterialTheme.shapes.medium) {
                Text(LocaleManager.L("btn_close"), style = MaterialTheme.typography.titleMedium)
            }
        }
    ) {
        Text(LocaleManager.L("${kunci}_message"), style = MaterialTheme.typography.titleLarge)
    }
}
