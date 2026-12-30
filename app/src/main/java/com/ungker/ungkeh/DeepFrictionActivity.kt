package com.ungker.ungkeh

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.core.view.WindowCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class DeepFrictionActivity : ComponentActivity() {

    private var targetPackageState = mutableStateOf<String?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        targetPackageState.value = intent.getStringExtra("target_package")
    }

    override fun onRestart() {
        super.onRestart()
        UngkerService.isLockActivityVisible = true
    }

    override fun onStop() {
        super.onStop()
        UngkerService.isLockActivityVisible = false
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        val initialPackage = intent.getStringExtra("target_package")
        if (initialPackage == null) {
            finish()
            return
        }
        targetPackageState.value = initialPackage

        setupLockScreenFlags()

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                exitToHome()
            }
        })

        UngkerService.isLockActivityVisible = true

        setContent {
            val sp = remember { getSharedPreferences("UNGKER_PREF", Context.MODE_PRIVATE) }
            val isDarkMode = remember { sp.getBoolean("dark_mode", false) }
            UngkerTheme(isDarkMode) {
                val currentPackage = targetPackageState.value
                if (currentPackage != null) {
                        DeepFrictionScreen(
                            targetPackage = currentPackage,
                            onCancel = { 
                                // User cancel - tidak jadi buka app
                                exitToHome() 
                            },
                            onSuccess = { 
                                // User berhasil - mulai cooldown DAN catat app yang aktif
                                val dfManager = DeepFrictionManager(this)
                                dfManager.markFrictionShown(currentPackage)
                                dfManager.setCurrentlyActiveApp(currentPackage)
                                finish() 
                            }
                        )
                } else {
                    finish()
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

    private fun exitToHome() {
        val intent = Intent(Intent.ACTION_MAIN)
        intent.addCategory(Intent.CATEGORY_HOME)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
        startActivity(intent)
        finish()
    }
}

@Composable
fun DeepFrictionScreen(
    targetPackage: String,
    onCancel: () -> Unit,
    onSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    
    var appName by remember { mutableStateOf("") }
    var appIcon by remember { mutableStateOf<Drawable?>(null) }
    
    var reasonText by remember { mutableStateOf("") }
    var aiResponse by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var countdown by remember { mutableIntStateOf(-1) }

    // Load App Info
    LaunchedEffect(targetPackage) {
        try {
            val pm = context.packageManager
            val info = pm.getApplicationInfo(targetPackage, 0)
            appName = pm.getApplicationLabel(info).toString()
            appIcon = pm.getApplicationIcon(info)
        } catch (e: Exception) {
            appName = targetPackage
        }
    }

    val isValid = remember(reasonText) {
        val trimmed = reasonText.trim()
        if (trimmed.length < 10) return@remember false
        
        // Cek jika hanya angka
        if (trimmed.all { it.isDigit() }) return@remember false
        
        // Cek lazy patterns
        val lazyPatterns = listOf("gak tau", "gatau", "bosen", "gabut", "iseng", "hehe", "aaa", "zzz", "...", "---", "idk", "dunno", "don't know", "bored", "no reason", "nothing")
        if (lazyPatterns.any { trimmed.lowercase().contains(it) }) return@remember false
        
        // Cek karakter berulang
        if (trimmed.all { it == trimmed[0] }) return@remember false
        
        true
    }

    Ganti(aiResponse, gerak = ::menutup) { response ->
        if (response == null) {
            KerangkaKunci(
                judul = LocaleManager.LF("df_question", appName),
                aksi = {
                    Button(
                        onClick = {
                            isLoading = true
                            scope.launch {
                                aiResponse = ClaudeApiClient.getWarmResponse(reasonText)
                                isLoading = false

                                delay(3000)
                                countdown = 3
                                while (countdown > 0) {
                                    delay(1000)
                                    countdown--
                                }
                                onSuccess()
                            }
                        },
                        modifier = TombolPenuh,
                        enabled = !isLoading && isValid,
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Ganti(isLoading) { if (it) CircularProgressIndicator(Modifier.size(24.dp), color = LocalContentColor.current)
                        else Text(LocaleManager.L("df_submit"), style = MaterialTheme.typography.titleMedium) }
                    }
                    TextButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) { Text(LocaleManager.L("df_cancel")) }
                }
            ) {
                appIcon?.let {
                    Image(
                        bitmap = remember(it) { it.toBitmap(120, 120).asImageBitmap() },
                        contentDescription = null,
                        modifier = Modifier.size(56.dp).clip(MaterialTheme.shapes.medium)
                    )
                    Spacer(Modifier.height(16.dp))
                }
                OutlinedTextField(
                    value = reasonText,
                    onValueChange = { reasonText = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(LocaleManager.L("df_placeholder")) },
                    minLines = 4,
                    shape = MaterialTheme.shapes.medium
                )
            }
        } else {
            KerangkaKunci(
                judul = LocaleManager.L("df_ai_header"),
                tengah = true,
                aksi = {
                    OutlinedButton(onClick = onCancel, modifier = TombolPenuh, shape = MaterialTheme.shapes.medium) {
                        Text(LocaleManager.L("df_cancel_button"), style = MaterialTheme.typography.titleMedium)
                    }
                }
            ) {
                Text(response, style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(32.dp))
                if (countdown > 0) {
                    Text(LocaleManager.LF("df_countdown", appName), color = textSecC())
                    AngkaHidup("$countdown", MaterialTheme.typography.displayLarge, color = greenAccent())
                } else if (countdown == 0) {
                    Text(LocaleManager.L("df_success"), style = MaterialTheme.typography.titleLarge, color = greenAccent())
                }
            }
        }
    }
}
