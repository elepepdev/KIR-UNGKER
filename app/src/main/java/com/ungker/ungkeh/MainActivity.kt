package com.ungker.ungkeh

import androidx.activity.compose.BackHandler
import android.app.Activity
import androidx.core.content.ContextCompat
import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

import androidx.core.view.WindowCompat

/** Ikon status bar harus gelap di latar terang; bawaan tema selalu putih. */
fun Activity.setStatusBarIcons(isDarkMode: Boolean) {
    WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = !isDarkMode
}

// Nilai extra "initial_tab"
const val TAB_HARI_INI = 0
const val TAB_QURAN = 1
const val TAB_LAYAR = 2
const val TAB_PROFIL = 3

class MainActivity : ComponentActivity() {
    private var initialTabFromIntent = 0
    private var highlightPackageFromIntent: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        WindowCompat.setDecorFitsSystemWindows(window, false)

        // Read navigation params from intent BEFORE splash
        intent?.let {
            initialTabFromIntent = it.getIntExtra("initial_tab", 0)
            highlightPackageFromIntent = it.getStringExtra("highlight_package")
        }

        // Check onboarding
        val sp0 = getSharedPreferences("UNGKER_PREF", Context.MODE_PRIVATE)
        if (!sp0.getBoolean("onboarding_done", false)) {
            startActivity(Intent(this, OnboardingActivity::class.java))
            finish()
            return
        }
        
        // Ensure daily stats are reset
        CreditUtils.checkDailyReset(this)

        val serviceIntent = Intent(this, UngkerService::class.java)
        ContextCompat.startForegroundService(this, serviceIntent)

        updateGpsLocation()

        // Izin dasar tetap diperlukan di sini
        if (!android.provider.Settings.canDrawOverlays(this)) {
            startActivity(Intent(
                android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                "package:$packageName".toUri()
            ))
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 101)
        }

        // Cek izin usage stats di background agar tidak membebani UI startup
        lifecycleScope.launch(Dispatchers.Default) {
            if (!hasUsageStatsPermission()) {
                withContext(Dispatchers.Main) {
                    startActivity(Intent(android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS))
                }
            }
        }

        setContent {
            // Splash hanya muncul jika bukan navigasi khusus dari notifikasi
            var showSplash by remember { mutableStateOf(initialTabFromIntent == 0) }

            if (showSplash) {
                SplashScreenComposable(
                    onSplashFinished = { showSplash = false }
                )
            } else {
                val sharedPref = remember { getSharedPreferences("UNGKER_PREF", Context.MODE_PRIVATE) }
                var isDarkMode by remember { mutableStateOf(sharedPref.getBoolean("dark_mode", false)) }

                UngkerTheme(isDarkMode) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = pageBg()
                    ) {
                        LayarUtama(
                            isDarkMode = isDarkMode,
                            onToggleDarkMode = {
                                val newVal = !isDarkMode
                                isDarkMode = newVal
                                sharedPref.edit {putBoolean("dark_mode", newVal)}
                            },
                            initialTab = initialTabFromIntent,
                            highlightPackage = highlightPackageFromIntent
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updateGpsLocation()
    }

    private fun updateGpsLocation() {
        val sp0 = getSharedPreferences("UNGKER_PREF", Context.MODE_PRIVATE)
        if (sp0.getBoolean("sholat_gps_mode", false)) {
            lifecycleScope.launch(Dispatchers.IO) {
                getGpsLocation(
                    context = this@MainActivity,
                    onSuccess = { lat, lng, tz, label ->
                        sp0.edit {
                            putFloat("sholat_lat", lat.toFloat())
                            putFloat("sholat_lng", lng.toFloat())
                            putInt("sholat_tz", tz)
                            putString("sholat_city_name", label)
                        }
                    },
                    onFail = {} // Silent fail, jadwal lama tetap dipakai
                )
            }
        }
    }

    private fun hasUsageStatsPermission(): Boolean {
        val appOps = getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        @Suppress("DEPRECATION")
        val mode = appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), packageName)
        return mode == AppOpsManager.MODE_ALLOWED
    }
}

@Composable
fun LayarUtama(
    isDarkMode: Boolean = false,
    onToggleDarkMode: () -> Unit = {},
    initialTab: Int = 0,
    highlightPackage: String? = null,
    viewModel: com.ungker.ungkeh.ui.MainViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
) {
    val context = LocalContext.current
    val remainingTimeMillis by viewModel.remainingCredit.collectAsState()
    val jadwal = rememberJadwal()
    val waktu = jadwal.langit.waktu

    var hideNavBar  by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(initialTab) }
    var tampilStatistik by remember { mutableStateOf(false) }
    var sorotPaket  by remember { mutableStateOf(highlightPackage) }

    val maxCreditLimit = 3_600_000L
    val READ_COOLDOWN_MS = 5L * 60 * 1000L
    val READ_CREDIT_MS   = 5L * 60 * 1000L

    // Di Hari ini status bar berada di atas langit, bukan di atas latar halaman
    SideEffect {
        (context as? Activity)?.setStatusBarIcons(if (selectedTab == TAB_HARI_INI) waktu.diAtasnya == Color.White else isDarkMode)
    }

    BackHandler(enabled = selectedTab != TAB_HARI_INI) { selectedTab = TAB_HARI_INI }

    Scaffold(
        containerColor = pageBg(),
        bottomBar = {
            if (!hideNavBar) {
                NavigationBar(containerColor = cardBg()) {
                    listOf(
                        Triple("tab_home", Icons.Default.WbTwilight, TAB_HARI_INI),
                        Triple("tab_quran", Icons.AutoMirrored.Filled.MenuBook, TAB_QURAN),
                        Triple("tab_screen", Icons.Default.PhoneAndroid, TAB_LAYAR),
                        Triple("tab_profile", Icons.Default.Person, TAB_PROFIL)
                    ).forEach { (key, icon, index) ->
                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick  = { selectedTab = index; sorotPaket = null },
                            label = { Text(LocaleManager.L(key)) },
                            icon = { Icon(icon, contentDescription = null) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = waktu.diAtasnya,
                                selectedTextColor = textPrimC(),
                                indicatorColor = waktu.warna,
                                unselectedIconColor = textSecC(),
                                unselectedTextColor = textSecC()
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        // Jika navbar disembunyikan, konten menempel ke navigasi sistem
        Box(modifier = Modifier.padding(bottom = if (hideNavBar) 0.dp else innerPadding.calculateBottomPadding())) {
            AnimatedContent(
                targetState  = selectedTab,
                transitionSpec = {
                    if (targetState > initialState) {
                        (slideInHorizontally { it / 3 } + fadeIn()).togetherWith(
                            slideOutHorizontally { -it / 3 } + fadeOut()
                        )
                    } else {
                        (slideInHorizontally { -it / 3 } + fadeIn()).togetherWith(
                            slideOutHorizontally { it / 3 } + fadeOut()
                        )
                    }.using(SizeTransform(clip = false))
                },
                label = "TabTransition"
            ) { tab ->
                // Hari ini, pembaca mushaf, dan kuis mengurus status bar sendiri
                Box(Modifier.padding(top = if (tab == TAB_HARI_INI || hideNavBar) 0.dp else innerPadding.calculateTopPadding())) { when (tab) {
                    TAB_HARI_INI -> BerandaScreen(
                        jadwal = jadwal,
                        sisaMs = remainingTimeMillis,
                        isDarkMode = isDarkMode,
                        onToggleDarkMode = onToggleDarkMode,
                        onBukaQuran = { selectedTab = TAB_QURAN },
                        onBukaAplikasi = { paket -> sorotPaket = paket; tampilStatistik = false; selectedTab = TAB_LAYAR },
                        onBukaStatistik = { tampilStatistik = true; selectedTab = TAB_LAYAR },
                        onTambahWaktu = {
                            val sp      = context.getSharedPreferences("UNGKER_PREF", Context.MODE_PRIVATE)
                            val lastRead = sp.getLong("last_read_tambah_time", 0L)
                            val now     = System.currentTimeMillis()
                            when {
                                remainingTimeMillis >= maxCreditLimit ->
                                    Toast.makeText(context, LocaleManager.L("home_max_reached"), Toast.LENGTH_SHORT).show()
                                now - lastRead < READ_COOLDOWN_MS -> {
                                    val sisaDetik = ((READ_COOLDOWN_MS - (now - lastRead)) / 1000).toInt()
                                    val mnt = sisaDetik / 60; val det = sisaDetik % 60
                                    Toast.makeText(context, LocaleManager.LF("home_cooldown", mnt, det), Toast.LENGTH_LONG).show()
                                }
                                else -> {
                                    val intentLock = Intent(context, LockActivity::class.java).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        putExtra("credit_override_ms", READ_CREDIT_MS)
                                        putExtra("start_cooldown_key", "last_read_tambah_time")
                                    }
                                    context.startActivity(intentLock)
                                }
                            }
                        }
                    )
                    TAB_QURAN -> QuranScreen(onHideNavBar = { hideNavBar = it })
                    TAB_LAYAR -> LayarTab(tampilStatistik, { tampilStatistik = it }, isDarkMode, sorotPaket)
                    else -> ProfilScreen()
                } }
            }
        }
    }
}

/** Aplikasi dan Statistik dalam satu tab. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LayarTab(tampilStatistik: Boolean, onPilih: (Boolean) -> Unit, isDarkMode: Boolean, sorotPaket: String?) {
    Column(Modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = if (tampilStatistik) 1 else 0, containerColor = pageBg()) {
            listOf("tab_apps" to false, "tab_stats" to true).forEach { (key, statistik) ->
                Tab(
                    selected = tampilStatistik == statistik,
                    onClick = { onPilih(statistik) },
                    unselectedContentColor = textSecC(),
                    text = { Text(LocaleManager.L(key), style = MaterialTheme.typography.titleMedium) }
                )
            }
        }
        if (tampilStatistik) StatistikScreen() else DaftarAplikasiScreen(isDarkMode = isDarkMode, highlightPackage = sorotPaket)
    }
}
