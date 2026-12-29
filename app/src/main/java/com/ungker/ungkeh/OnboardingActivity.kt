package com.ungker.ungkeh

import androidx.activity.compose.BackHandler
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.AppBlocking
import androidx.compose.material.icons.filled.Accessibility
import androidx.compose.material.icons.automirrored.filled.MenuBook
import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.net.toUri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.core.view.WindowCompat

class OnboardingActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val sp = getSharedPreferences("UNGKER_PREF", Context.MODE_PRIVATE)

        // Jika sudah pernah onboarding, langsung ke MainActivity
        if (sp.getBoolean("onboarding_done", false)) {
            goToMain(); return
        }

        setContent {
            UngkerTheme(sp.getBoolean("dark_mode", false)) {
                OnboardingScreen(
                    onFinish = { name, selectedApps, timeLimitMinutes, lat, lng, tz, role, password, cityName ->
                        // Generate UID jika belum ada
                        val uid = sp.getString("user_uid", null) ?: run {
                            val g = (100000..999999).random().toString()
                            sp.edit { putString("user_uid", g) }; g
                        }
                        
                        // Save GPS location if obtained, otherwise use defaults
                        val finalLat = lat ?: (-6.2088) // Default Jakarta
                        val finalLng = lng ?: 106.8456
                        val hasLocation = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                        
                        // Set Deep Friction berdasarkan role:
                        // - Personal: OFF secara default (tidak perlu friction, hanya self-control)
                        // - Parent: ON secara default (orang tua mengontrol anak)
                        val defaultDeepFriction = role == "parent"
                        
                        sp.edit {
                            putString("user_name", name.trim().ifBlank { LocaleManager.LF("onboarding_default_username", uid) })
                            putStringSet("blocked_apps", selectedApps)
                            putLong("social_media_limit_minutes", timeLimitMinutes)
                            putFloat("sholat_lat", finalLat.toFloat())
                            putFloat("sholat_lng", finalLng.toFloat())
                            putInt("sholat_tz", tz)
                            putString("sholat_city_name", cityName)
                            // Izin ada tapi sinyal belum dapat: service akan mencoba lagi
                            putBoolean("sholat_gps_mode", lat != null || hasLocation)
                            putString("user_role", role)
                            putString("parent_password", password)
                            putBoolean("feature_deep_friction_enabled", defaultDeepFriction)
                            
                            putBoolean("onboarding_done", true)
                        }
                        goToMain()
                    }
                )
            }
        }
    }

    private fun goToMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}

// ── Data halaman onboarding ───────────────────────────────────────────────────

internal data class OnboardingPage(
    val icon: ImageVector,
    val title: String,
    val desc: String,
    val accent: Color
)

internal val pages = listOf(
    OnboardingPage(Icons.Default.Shield, "welcome_title", "welcome_desc", Color(0xFF2E7D32)),
    OnboardingPage(Icons.Default.AppBlocking, "lock_app_title", "lock_app_desc", Color(0xFF1565C0)),
    OnboardingPage(Icons.AutoMirrored.Filled.MenuBook, "read_quran_title", "read_quran_desc", Color(0xFF6A1B9A)),
    OnboardingPage(Icons.Default.Mosque, "prayer_title", "prayer_desc", Color(0xFF00695C)),
)

// ── Composable utama ──────────────────────────────────────────────────────────

@Composable
fun OnboardingScreen(onFinish: (String, Set<String>, Long, Double?, Double?, Int, String, String, String) -> Unit) {
    var currentPage by remember { mutableIntStateOf(0) }
    var selectedLanguage by remember { mutableStateOf(LocaleManager.getLanguage()) }
    var selectedApps by remember { mutableStateOf(setOf<String>()) }
    var selectedTimeLimit by remember { mutableLongStateOf(60L) } // Default 1 Hour
    var gpsLocation by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var gpsTimezone by remember { mutableIntStateOf(7) } // Default UTC+7
    var gpsCityName by remember { mutableStateOf("Jakarta") } // Default city
    var userRole by remember { mutableStateOf("personal") }
    var parentPassword by remember { mutableStateOf("") }

    BackHandler(enabled = currentPage > 0) { currentPage-- }

    val totalSteps = 5 // Page 0: Intro+Lang, Page 1: All Permissions, Page 2: App Selection, Page 3: Time Limit, Page 4: Role+Name

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F172A))
            .systemBarsPadding()
    ) {
        AnimatedContent(
            targetState = currentPage,
            transitionSpec = {
                (slideInHorizontally { it / 2 } + fadeIn()).togetherWith(
                    slideOutHorizontally { -it / 2 } + fadeOut()
                )
            },
            label = "OnboardingPage"
        ) { page ->
            when (page) {
                0 -> IntroWithLanguagePage(
                    pageIndex = page,
                    totalPages = totalSteps,
                    selectedLanguage = selectedLanguage,
                    onLanguageSelected = { lang ->
                        selectedLanguage = lang
                        LocaleManager.setLanguage(lang)
                    },
                    onNext = { currentPage++ }
                )
                1 -> AllPermissionsPage(
                    pageIndex = page,
                    totalPages = totalSteps,
                    onNext = { currentPage++ },
                    onLocationObtained = { lat, lng, tz, cityName ->
                        gpsLocation = Pair(lat, lng)
                        gpsTimezone = tz
                        gpsCityName = cityName
                    }
                )
                2 -> AppSelectionOnboardingPage(
                    pageIndex = page,
                    totalPages = totalSteps,
                    selectedApps = selectedApps,
                    onAppsSelected = {
                        selectedApps = it
                        currentPage++
                    }
                )
                3 -> TimeLimitSelectionPage(
                    pageIndex = page,
                    totalPages = totalSteps,
                    selectedLimit = selectedTimeLimit,
                    onLimitSelected = { selectedTimeLimit = it },
                    onNext = { currentPage++ }
                )
                4 -> RolePasswordNamePage(
                    pageIndex = page,
                    totalPages = totalSteps,
                    userRole = userRole,
                    parentPassword = parentPassword,
                    onRoleChanged = { userRole = it },
                    onPasswordChanged = { parentPassword = it },
                    onFinish = { name ->
                        onFinish(name, selectedApps, selectedTimeLimit, gpsLocation?.first, gpsLocation?.second, gpsTimezone, userRole, parentPassword, gpsCityName)
                    }
                )
            }
        }
    }
}

// ── Halaman Intro + Language (Gabungan) ────────────────────────────────────

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun IntroWithLanguagePage(
    pageIndex: Int,
    totalPages: Int,
    selectedLanguage: String,
    onLanguageSelected: (String) -> Unit,
    onNext: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { pages.size + 1 })
    val coroutineScope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F172A))
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { page ->
            if (page < pages.size) {
                IntroSlide(
                    data = pages[page],
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                LanguageSelectionSlide(
                    selectedLanguage = selectedLanguage,
                    onLanguageSelected = onLanguageSelected,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(totalPages) { i ->
                val isActive = i == pagerState.currentPage
                Box(
                    modifier = Modifier
                        .size(if (isActive) 24.dp else 8.dp, 8.dp)
                        .clip(CircleShape)
                        .background(
                            if (isActive) Color(0xFF4ADE80) else Color(0xFF334155)
                        )
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = {
                if (pagerState.currentPage < pages.size) {
                    coroutineScope.launch {
                        pagerState.animateScrollToPage(pagerState.currentPage + 1)
                    }
                } else {
                    onNext()
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4ADE80))
        ) {
            Text(
                LocaleManager.L("onboarding_next"),
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        }

        Spacer(modifier = Modifier.height(40.dp))
    }
}

@Composable
private fun IntroSlide(
    data: OnboardingPage,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f, targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            tween(1200, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ), label = "iconScale"
    )

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(120.dp)
                .background(
                    data.accent.copy(alpha = 0.15f),
                    RoundedCornerShape(32.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(data.icon, null, tint = Color.White, modifier = Modifier.size(56.dp).scale(scale))
        }

        Spacer(Modifier.height(40.dp))

        Text(
            LocaleManager.L(data.title),
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
            textAlign = TextAlign.Center,
            lineHeight = 32.sp
        )

        Spacer(Modifier.height(16.dp))

        Text(
            LocaleManager.L(data.desc),
            fontSize = 15.sp,
            color = Color(0xFF94A3B8),
            textAlign = TextAlign.Center,
            lineHeight = 24.sp
        )
    }
}

@Composable
private fun LanguageSelectionSlide(
    selectedLanguage: String,
    onLanguageSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Default.Language, null, tint = Color(0xFF4ADE80), modifier = Modifier.size(64.dp))

        Spacer(Modifier.height(24.dp))

        Text(
            LocaleManager.L("select_language"),
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(8.dp))

        Text(
            LocaleManager.L("onboarding_lang_title"),
            fontSize = 14.sp,
            color = Color(0xFF94A3B8),
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(40.dp))

        LanguageOptionCard(
            code = "EN",
            language = LocaleManager.L("onboarding_lang_english"),
            isSelected = selectedLanguage == "en",
            onClick = { onLanguageSelected("en") }
        )

        Spacer(Modifier.height(16.dp))

        LanguageOptionCard(
            code = "ID",
            language = LocaleManager.L("onboarding_lang_indonesian"),
            isSelected = selectedLanguage == "id",
            onClick = { onLanguageSelected("id") }
        )
    }
}

@Composable
private fun LanguageOptionCard(
    code: String,
    language: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) Color(0xFF1D4ED8) else Color(0xFF1E293B)
        ),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            1.dp,
            if (isSelected) Color(0xFF4ADE80) else Color(0xFF334155)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(code, fontSize = 18.sp, fontWeight = FontWeight.Black, color = Color(0xFF94A3B8))
            Spacer(Modifier.width(16.dp))
            Text(
                language,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.weight(1f)
            )
            if (isSelected) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = null,
                    tint = Color(0xFF4ADE80),
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
fun PermissionItem(
    icon: ImageVector,
    title: String,
    desc: String,
    isGranted: Boolean,
    steps: String,
    onGrant: () -> Unit
) {
    var expanded by remember { mutableStateOf(!isGranted) }

    // Auto-collapse saat izin diberikan
    LaunchedEffect(isGranted) { if (isGranted) expanded = false }

    val borderColor = if (isGranted) Color(0xFF4ADE80) else Color(0xFF334155)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .background(Color(0xFF1E293B), RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = Color(0xFF94A3B8), modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 14.sp)
                Text(desc, color = Color(0xFF94A3B8), fontSize = 12.sp)
            }
            if (isGranted) {
                Icon(Icons.Default.Check, LocaleManager.L("perm_granted"), tint = Color(0xFF4ADE80),
                    modifier = Modifier.size(22.dp))
            } else {
                TextButton(
                    onClick = { expanded = !expanded },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    Text(LocaleManager.L("onboarding_how_to"), color = Color(0xFF94A3B8), fontSize = 12.sp)
                }
            }
        }

        AnimatedVisibility(visible = expanded && !isGranted) {
            Column(modifier = Modifier.padding(top = 10.dp)) {
                Text(
                    steps,
                    fontSize = 12.sp,
                    color = Color(0xFFFBBF24),
                    lineHeight = 18.sp
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onGrant,
                    modifier = Modifier.fillMaxWidth().height(40.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1D4ED8))
                ) {
                    Text(LocaleManager.L("onboarding_go_to_settings"), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ── Halaman Semua Izin (Gabungan) ───────────────────────────────────────────

@Composable
fun AllPermissionsPage(
    pageIndex: Int,
    totalPages: Int,
    onNext: () -> Unit,
    onLocationObtained: (Double, Double, Int, String) -> Unit
) {
    val context = LocalContext.current

    var hasOverlay by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var hasUsage by remember { mutableStateOf(CompatibilityUtils.hasUsageStatsPermission(context)) }
    var hasAccessibility by remember { mutableStateOf(CompatibilityUtils.isAccessibilityServiceEnabled(context)) }
    var isBatteryIgnored by remember { mutableStateOf(CompatibilityUtils.isBatteryOptimizationIgnored(context)) }
    var hasLocationPermission by remember { mutableStateOf(
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    ) }
    var hasNotif by remember { mutableStateOf(
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else true
    ) }

    // Lokasi opsional: kalau ditolak, jadwal memakai Jakarta dan kota bisa dipilih di Beranda
    val allGranted = hasOverlay && hasUsage && hasAccessibility && isBatteryIgnored

    LaunchedEffect(hasLocationPermission) {
        if (hasLocationPermission) getGpsLocation(context, onLocationObtained, onFail = {})
    }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        hasOverlay = Settings.canDrawOverlays(context)
        hasUsage = CompatibilityUtils.hasUsageStatsPermission(context)
        hasAccessibility = CompatibilityUtils.isAccessibilityServiceEnabled(context)
        isBatteryIgnored = CompatibilityUtils.isBatteryOptimizationIgnored(context)
        hasLocationPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            hasNotif = context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPermission = granted
    }

    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(500)
            hasOverlay = Settings.canDrawOverlays(context)
            hasUsage = CompatibilityUtils.hasUsageStatsPermission(context)
            hasAccessibility = CompatibilityUtils.isAccessibilityServiceEnabled(context)
            isBatteryIgnored = CompatibilityUtils.isBatteryOptimizationIgnored(context)
            hasLocationPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                hasNotif = context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            }
        }
    }

    var showOverlayDisclosure by remember { mutableStateOf(false) }
    var showUsageDisclosure by remember { mutableStateOf(false) }
    var showAccessibilityDisclosure by remember { mutableStateOf(false) }

    if (showOverlayDisclosure) {
        PermissionDisclosureDialog(
            title = LocaleManager.L("perm_overlay_title"),
            description = LocaleManager.L("perm_overlay_desc"),
            onDismiss = { showOverlayDisclosure = false },
            onConfirm = {
                showOverlayDisclosure = false
                launcher.launch(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, "package:${context.packageName}".toUri()))
            }
        )
    }

    if (showUsageDisclosure) {
        PermissionDisclosureDialog(
            title = LocaleManager.L("perm_usage_title"),
            description = LocaleManager.L("perm_usage_desc"),
            onDismiss = { showUsageDisclosure = false },
            onConfirm = {
                showUsageDisclosure = false
                launcher.launch(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            }
        )
    }

    if (showAccessibilityDisclosure) {
        PermissionDisclosureDialog(
            title = LocaleManager.L("permission_disclosure_title"),
            description = LocaleManager.L("permission_disclosure_desc"),
            onDismiss = { showAccessibilityDisclosure = false },
            onConfirm = {
                showAccessibilityDisclosure = false
                CompatibilityUtils.openAccessibilitySettings(context)
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 28.dp)
            .padding(top = 40.dp, bottom = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(100.dp)
                .background(Color(0xFFB45309).copy(alpha = 0.15f), RoundedCornerShape(28.dp)),
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Default.Lock, null, tint = Color(0xFFFBBF24), modifier = Modifier.size(48.dp)) }

        Spacer(Modifier.height(24.dp))

        Text(
            LocaleManager.L("perm_enable_btn"),
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            LocaleManager.L("perm_warning"),
            fontSize = 14.sp,
            color = Color(0xFF94A3B8),
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(28.dp))

        PermissionItem(
            icon = Icons.Default.Layers,
            title = LocaleManager.L("perm_guide_overlay_title"),
            desc = LocaleManager.L("perm_guide_overlay_desc"),
            isGranted = hasOverlay,
            steps = LocaleManager.L("perm_guide_overlay_steps"),
            onGrant = { showOverlayDisclosure = true }
        )

        Spacer(Modifier.height(12.dp))

        PermissionItem(
            icon = Icons.Default.BarChart,
            title = LocaleManager.L("perm_guide_usage_title"),
            desc = LocaleManager.L("perm_guide_usage_desc"),
            isGranted = hasUsage,
            steps = LocaleManager.L("perm_guide_usage_steps"),
            onGrant = { showUsageDisclosure = true }
        )

        Spacer(Modifier.height(12.dp))

        PermissionItem(
            icon = Icons.Default.Accessibility,
            title = LocaleManager.L("accessibility_title"),
            desc = LocaleManager.L("accessibility_subtitle"),
            isGranted = hasAccessibility,
            steps = LocaleManager.L("perm_guide_accessibility_steps"),
            onGrant = { showAccessibilityDisclosure = true }
        )

        Spacer(Modifier.height(12.dp))

        PermissionItem(
            icon = Icons.Default.BatteryChargingFull,
            title = LocaleManager.L("battery_title"),
            desc = LocaleManager.L("battery_subtitle"),
            isGranted = isBatteryIgnored,
            steps = LocaleManager.L("perm_guide_battery_steps"),
            onGrant = { CompatibilityUtils.requestIgnoreBatteryOptimization(context) }
        )

        Spacer(Modifier.height(12.dp))

        PermissionItem(
            icon = Icons.Default.LocationOn,
            title = LocaleManager.L("gps_title"),
            desc = LocaleManager.L("gps_subtitle"),
            isGranted = hasLocationPermission,
            steps = LocaleManager.L("perm_guide_location_steps"),
            onGrant = {
                locationPermissionLauncher.launch(
                    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                )
            }
        )

        if (CompatibilityUtils.isXiaomi()) {
            Spacer(Modifier.height(12.dp))
            PermissionItem(
                icon = Icons.Default.RocketLaunch,
                title = LocaleManager.L("perm_guide_xiaomi_title"),
                desc = LocaleManager.L("perm_guide_xiaomi_desc"),
                isGranted = false,
                steps = LocaleManager.L("perm_guide_xiaomi_steps"),
                onGrant = { CompatibilityUtils.openMiuiPopupPermission(context) }
            )
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Spacer(Modifier.height(12.dp))
            PermissionItem(
                icon = Icons.Default.Notifications,
                title = LocaleManager.L("perm_guide_notif_title"),
                desc = LocaleManager.L("perm_guide_notif_desc"),
                isGranted = hasNotif,
                steps = LocaleManager.L("perm_guide_notif_steps"),
                onGrant = {
                    launcher.launch(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    })
                }
            )
        }

        Spacer(Modifier.height(24.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(totalPages) { i ->
                val isActive = i == pageIndex
                Box(
                    modifier = Modifier
                        .size(if (isActive) 24.dp else 8.dp, 8.dp)
                        .clip(CircleShape)
                        .background(if (isActive) Color(0xFFB45309) else Color(0xFF334155))
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        Button(
            onClick = onNext,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(16.dp),
            enabled = allGranted,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (allGranted) Color(0xFF2E7D32) else Color(0xFF334155),
                disabledContainerColor = Color(0xFF1E293B)
            )
        ) {
            Text(
                if (allGranted) LocaleManager.L("onboarding_next") else LocaleManager.L("perm_btn_must_enable"),
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = if (allGranted) Color.White else Color(0xFF94A3B8)
            )
        }
    }
}

// ── Halaman Pilih Aplikasi ───────────────────────────────────────────────────

@Composable
fun AppSelectionOnboardingPage(
    pageIndex: Int,
    totalPages: Int,
    selectedApps: Set<String>,
    onAppsSelected: (Set<String>) -> Unit
) {
    val context = LocalContext.current
    val pm = context.packageManager
    var apps by remember { mutableStateOf<List<AppInfo>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    val currentSelected = remember { mutableStateListOf<String>().apply { addAll(selectedApps) } }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            val mainIntent = Intent(Intent.ACTION_MAIN, null).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
            val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(mainIntent, android.content.pm.PackageManager.ResolveInfoFlags.of(0))
            } else {
                pm.queryIntentActivities(mainIntent, 0)
            }

            val appList = resolveInfos.mapNotNull { resolveInfo ->
                val app = resolveInfo.activityInfo.applicationInfo
                val name = resolveInfo.loadLabel(pm).toString()
                val packageName = app.packageName
                
                if (packageName == context.packageName) return@mapNotNull null

                var categoryStr = LocaleManager.L("category_others")
                var isTarget = true

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    when (app.category) {
                        android.content.pm.ApplicationInfo.CATEGORY_SOCIAL -> categoryStr = LocaleManager.L("category_social")
                        android.content.pm.ApplicationInfo.CATEGORY_GAME -> categoryStr = LocaleManager.L("category_game")
                        android.content.pm.ApplicationInfo.CATEGORY_VIDEO -> categoryStr = LocaleManager.L("category_entertainment")
                        else -> {}
                    }
                }
                val lowerPackage = packageName.lowercase()
                if (lowerPackage.contains("instagram") || lowerPackage.contains("tiktok") ||
                    lowerPackage.contains("youtube") || lowerPackage.contains("facebook") ||
                    lowerPackage.contains("whatsapp") || lowerPackage.contains("twitter") ||
                    lowerPackage.contains("telegram") || lowerPackage.contains("discord") ||
                    lowerPackage.contains("snapchat") || lowerPackage.contains("linkedin") ||
                    lowerPackage.contains("game") || lowerPackage.contains("mobile.legends") ||
                    lowerPackage.contains("pubg") || lowerPackage.contains("freefire")) {
                    categoryStr = if (lowerPackage.contains("game") || lowerPackage.contains("mobile.legends") || lowerPackage.contains("pubg") || lowerPackage.contains("freefire")) LocaleManager.L("category_game") else LocaleManager.L("category_social")
                }

                if (categoryStr == LocaleManager.L("category_others")) return@mapNotNull null

                AppInfo(name, packageName, categoryStr)
            }.distinctBy { it.packageName }.sortedBy { it.name }

            withContext(Dispatchers.Main) { 
                apps = appList
                isLoading = false 
            }
        }
    }

    androidx.compose.foundation.lazy.LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(top = 40.dp, bottom = 40.dp)
    ) {
        item {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .background(Color(0xFF1565C0).copy(alpha = 0.15f), RoundedCornerShape(24.dp)),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Default.Smartphone, null, tint = Color(0xFF64B5F6), modifier = Modifier.size(40.dp)) }

                Spacer(Modifier.height(24.dp))

                Text(
                    LocaleManager.L("app_select_title"),
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Text(
                    LocaleManager.L("app_select_desc"),
                    fontSize = 14.sp,
                    color = Color(0xFF94A3B8),
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(24.dp))
            }
        }

        if (isLoading) {
            item {
                Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color(0xFF1565C0))
                }
            }
        } else {
            items(apps) { app ->
                val isSelected = currentSelected.contains(app.packageName)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) Color(0xFF1E293B) else Color.Transparent)
                        .border(1.dp, if (isSelected) Color(0xFF1565C0) else Color(0xFF334155), RoundedCornerShape(12.dp))
                        .clickable {
                            if (isSelected) currentSelected.remove(app.packageName)
                            else currentSelected.add(app.packageName)
                        }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Icon Simplified
                    Box(Modifier.size(32.dp).background(Color(0xFF334155), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                        Text(app.name.take(1), color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(app.name, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text(app.category, color = Color(0xFF94A3B8), fontSize = 11.sp)
                    }
                    Checkbox(
                        checked = isSelected,
                        onCheckedChange = null,
                        colors = CheckboxDefaults.colors(checkedColor = Color(0xFF1565C0))
                    )
                }
            }
        }

        item {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(20.dp))

                // Dot indicator
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(totalPages) { i ->
                        val isActive = i == pageIndex
                        Box(
                            modifier = Modifier
                                .size(if (isActive) 24.dp else 8.dp, 8.dp)
                                .clip(CircleShape)
                                .background(if (isActive) Color(0xFF1565C0) else Color(0xFF334155))
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))

                Button(
                    onClick = { onAppsSelected(currentSelected.toSet()) },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    enabled = currentSelected.isNotEmpty() || (!isLoading && apps.isEmpty()),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF1565C0),
                        disabledContainerColor = Color(0xFF1E293B)
                    )
                ) {
                    Text(
                        if (currentSelected.isNotEmpty()) LocaleManager.LF("app_btn_continue_selected", currentSelected.size)
                        else if (!isLoading && apps.isEmpty()) LocaleManager.L("onboarding_next")
                        else LocaleManager.L("app_btn_must_select"),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }
}

// ── Halaman Standar Waktu ────────────────────────────────────────────────────

@Composable
fun TimeLimitSelectionPage(
    pageIndex: Int,
    totalPages: Int,
    selectedLimit: Long,
    onLimitSelected: (Long) -> Unit,
    onNext: () -> Unit
) {
    val options = listOf(
        TimeOption(30L, LocaleManager.L("time_30min"), LocaleManager.L("time_30min_desc")),
        TimeOption(45L, LocaleManager.L("time_45min"), LocaleManager.L("time_45min_desc")),
        TimeOption(60L, LocaleManager.L("time_60min"), LocaleManager.L("time_60min_desc")),
        TimeOption(90L, LocaleManager.L("time_90min"), LocaleManager.L("time_90min_desc")),
        TimeOption(120L, LocaleManager.L("time_120min"), LocaleManager.L("time_120min_desc"))
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(top = 40.dp, bottom = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .background(Color(0xFF6A1B9A).copy(alpha = 0.15f), RoundedCornerShape(24.dp)),
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Default.HourglassEmpty, null, tint = Color(0xFFCE93D8), modifier = Modifier.size(40.dp)) }

        Spacer(Modifier.height(24.dp))

        Text(
            LocaleManager.L("time_limit_title"),
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White
        )
        Text(
            LocaleManager.L("time_limit_desc"),
            fontSize = 14.sp,
            color = Color(0xFF94A3B8),
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(32.dp))

        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            options.forEach { option ->
                val isSelected = selectedLimit == option.minutes
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isSelected) Color(0xFF6A1B9A).copy(alpha = 0.2f) else Color(0xFF1E293B))
                        .border(1.dp, if (isSelected) Color(0xFF6A1B9A) else Color(0xFF334155), RoundedCornerShape(16.dp))
                        .clickable {
                            onLimitSelected(option.minutes)
                            onNext()
                        }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(option.label, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text(option.desc, color = if (isSelected) Color(0xFFE1BEE7) else Color(0xFF94A3B8), fontSize = 12.sp)
                    }
                    RadioButton(
                        selected = isSelected,
                        onClick = null,
                        colors = RadioButtonDefaults.colors(selectedColor = Color(0xFF6A1B9A))
                    )
                }
            }
        }

        // Dot indicator
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(totalPages) { i ->
                val isActive = i == pageIndex
                Box(
                    modifier = Modifier
                        .size(if (isActive) 24.dp else 8.dp, 8.dp)
                        .clip(CircleShape)
                        .background(if (isActive) Color(0xFF6A1B9A) else Color(0xFF334155))
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        Button(
            onClick = {
                onLimitSelected(selectedLimit)
                onNext()
            },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6A1B9A))
        ) {
            Text(LocaleManager.L("onboarding_next"), fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }
}

data class TimeOption(val minutes: Long, val label: String, val desc: String)

@Composable
fun PermissionDisclosureDialog(
    title: String,
    description: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF1E293B),
            border = BorderStroke(1.dp, Color(0xFF334155))
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF4ADE80),
                    textAlign = TextAlign.Center
                )
                
                Spacer(Modifier.height(12.dp))
                
                Text(
                    text = description,
                    fontSize = 14.sp,
                    color = Color(0xFF94A3B8),
                    textAlign = TextAlign.Center,
                    lineHeight = 22.sp
                )
                
                Spacer(Modifier.height(24.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(LocaleManager.L("permission_disclosure_cancel"), color = Color(0xFF64748B))
                    }
                    
                    Button(
                        onClick = onConfirm,
                        modifier = Modifier.weight(1.5f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(LocaleManager.L("permission_disclosure_agree"), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ── Halaman Role + Password + Name (Gabungan) ───────────────────────────────

@Composable
fun RolePasswordNamePage(
    pageIndex: Int,
    totalPages: Int,
    userRole: String,
    parentPassword: String,
    onRoleChanged: (String) -> Unit,
    onPasswordChanged: (String) -> Unit,
    onFinish: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var currentRole by remember { mutableStateOf(userRole) }
    var currentPassword by remember { mutableStateOf(parentPassword) }

    val focusRequester = remember { FocusRequester() }
    val isValid = name.trim().length >= 2

    val isParent = currentRole == "parent"
    val isPasswordValid = !isParent || currentPassword.length >= 4

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Spacer(Modifier.height(40.dp))

        Box(
            modifier = Modifier
                .size(100.dp)
                .background(Color(0xFF6A1B9A).copy(alpha = 0.15f), RoundedCornerShape(28.dp)),
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Default.Person, null, tint = Color(0xFFCE93D8), modifier = Modifier.size(48.dp)) }

        Spacer(Modifier.height(24.dp))

        Text(
            LocaleManager.L("role_title"),
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(8.dp))

        Spacer(Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RoleCard(
                icon = Icons.Default.Person,
                title = LocaleManager.L("role_personal_title"),
                desc = LocaleManager.L("role_personal_desc"),
                isSelected = currentRole == "personal",
                onClick = {
                    currentRole = "personal"
                    onRoleChanged("personal")
                },
                modifier = Modifier.weight(1f)
            )

            RoleCard(
                icon = Icons.Default.FamilyRestroom,
                title = LocaleManager.L("role_parent_title"),
                desc = LocaleManager.L("role_parent_desc"),
                isSelected = currentRole == "parent",
                onClick = {
                    currentRole = "parent"
                    onRoleChanged("parent")
                },
                modifier = Modifier.weight(1f)
            )
        }

        if (isParent) {
            Spacer(Modifier.height(24.dp))

            Text(
                LocaleManager.L("password_title"),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = currentPassword,
                onValueChange = {
                    currentPassword = it
                    onPasswordChanged(it)
                },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(LocaleManager.L("password_enter"), color = textMutC()) },
                singleLine = true,
                supportingText = { Text(LocaleManager.L("onboarding_password_min"), color = Color(0xFF94A3B8)) },
                visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Next,
                    keyboardType = KeyboardType.Password
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF4ADE80),
                    unfocusedBorderColor = Color(0xFF334155),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp)
            )
        }

        Spacer(Modifier.height(24.dp))

        Text(
            LocaleManager.L("name_title"),
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester),
            placeholder = { Text(LocaleManager.L("name_placeholder"), color = textMutC()) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFF4ADE80),
                unfocusedBorderColor = Color(0xFF334155),
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White
            ),
            shape = RoundedCornerShape(12.dp)
        )

        Spacer(Modifier.height(12.dp))

        Text(
            LocaleManager.L("onboarding_name_example"),
            color = Color(0xFF94A3B8),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(32.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(totalPages) { i ->
                val isActive = i == pageIndex
                Box(
                    modifier = Modifier
                        .size(if (isActive) 24.dp else 8.dp, 8.dp)
                        .clip(CircleShape)
                        .background(if (isActive) Color(0xFF6A1B9A) else Color(0xFF334155))
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        Button(
            onClick = { onFinish(name) },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(16.dp),
            enabled = isValid && isPasswordValid,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF6A1B9A),
                disabledContainerColor = Color(0xFF334155)
            )
        ) {
            Text(
                LocaleManager.L("onboarding_next"),
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = if (isValid && isPasswordValid) Color.White else Color(0xFF94A3B8)
            )
        }

        Spacer(Modifier.height(40.dp))
    }
}

@Composable
private fun RoleCard(
    icon: ImageVector,
    title: String,
    desc: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) Color(0xFF6A1B9A) else Color(0xFF1E293B)
        ),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (isSelected) Color(0xFF4ADE80) else Color(0xFF334155))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(32.dp))
            Spacer(Modifier.height(8.dp))
            Text(
                title,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(4.dp))
            Text(
                desc,
                color = Color(0xFF94A3B8),
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center
            )
        }
    }
}