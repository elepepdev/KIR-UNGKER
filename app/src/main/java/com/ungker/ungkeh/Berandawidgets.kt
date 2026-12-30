package com.ungker.ungkeh

import android.Manifest
import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import android.widget.Toast
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.abs
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

fun getDistractionTimeToday(context: Context): String {
    val cal = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }
    val usageMap = calcUsageFromEvents(context, cal.timeInMillis, System.currentTimeMillis())
    val totalMillis = usageMap.entries
        .filter { isDistractingApp(context, it.key) }
        .sumOf { it.value }
    return totalMillis.toHhMm()
}

/** Angka di layar Hari ini; dibaca ulang setiap kali layar tampil. */
private data class RingkasanHariIni(
    val terkunci: Int,
    val ayatHariIni: Int,
    val ayatTotal: Int,
    val streak: Int,
    val pemakaian: String,
    val batas: String,
    val belumAman: List<Pair<String, String>>,
)

private fun muatRingkasan(context: Context): RingkasanHariIni {
    val sp = context.getSharedPreferences("UNGKER_PREF", Context.MODE_PRIVATE)
    val hariIni = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    return RingkasanHariIni(
        terkunci = sp.getStringSet("blocked_apps", emptySet())?.size ?: 0,
        ayatHariIni = if (sp.getString("last_verse_date", "") == hariIni) sp.getInt("daily_verses", 0) else 0,
        ayatTotal = sp.getInt("total_verses", 0),
        streak = getReadingStreak(context),
        pemakaian = getDistractionTimeToday(context),
        batas = (sp.getLong("social_media_limit_minutes", 60L) * 60_000L).toHhMm(),
        belumAman = DeepFrictionManager(context).getUnblockedSocialMediaApps(),
    )
}

@Composable
fun BerandaScreen(
    jadwal: Jadwal,
    sisaMs: Long,
    isDarkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    onTambahWaktu: () -> Unit,
    onBukaQuran: () -> Unit,
    onBukaAplikasi: (highlight: String?) -> Unit,
    onBukaStatistik: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var ringkasan by remember { mutableStateOf<RingkasanHariIni?>(null) }
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            ringkasan = withContext(Dispatchers.IO) { muatRingkasan(context) }
        }
    }
    val kutipan = remember { listOf("quote_1", "quote_2", "quote_3", "quote_4").random() }

    val gulir = rememberScrollState()

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().verticalScroll(gulir)) {
            LangitHariIni(jadwal, isDarkMode, onToggleDarkMode)
            Column(Modifier.hindariSamping().padding(start = 20.dp, end = 20.dp, top = 44.dp, bottom = 24.dp)) {
                val r = ringkasan
                AksesAplikasi(sisaMs, r?.terkunci, onTambahWaktu, onPilihAplikasi = { onBukaAplikasi(null) })
                Spacer(Modifier.height(24.dp))
                CompatibilityCard()
                // Baris menyusul setelah datanya terbaca
                AnimatedVisibility(r != null) { if (r != null) Column {
                    AnimatedVisibility(r.belumAman.isNotEmpty()) { if (r.belumAman.isNotEmpty()) Column {
                        BarisHariIni(
                            Icons.Default.LockOpen, warnaWaktu(Waktu.MAGHRIB),
                            LocaleManager.L("home_unprotected_title"),
                            r.belumAman.take(2).joinToString { it.second } +
                                if (r.belumAman.size > 2) " " + LocaleManager.LF("home_others", r.belumAman.size - 2) else "",
                            r.belumAman.size.toString(),
                        ) { onBukaAplikasi(r.belumAman.first().first) }
                        HorizontalDivider(color = dividerC())
                    } }
                    BarisHariIni(
                        Icons.AutoMirrored.Filled.MenuBook, greenAccent(),
                        LocaleManager.L("home_reading"),
                        if (r.streak > 0) LocaleManager.LF("home_streak_days", r.streak) else LocaleManager.LF("home_reading_total", r.ayatTotal),
                        LocaleManager.LF("home_verses", r.ayatHariIni),
                        onBukaQuran,
                    )
                    HorizontalDivider(color = dividerC())
                    BarisHariIni(
                        Icons.Default.PhoneAndroid, warnaWaktu(Waktu.DZUHUR),
                        LocaleManager.L("home_usage"),
                        LocaleManager.LF("home_usage_limit", r.batas),
                        r.pemakaian,
                        onBukaStatistik,
                    )
                } }
                Spacer(Modifier.height(24.dp))
                Text(LocaleManager.L(kutipan), style = MaterialTheme.typography.bodyMedium, color = textSecC())
            }
        }
        // Setelah digulir, pita ini menjaga isi tidak terpotong lubang kamera
        val tergulir by remember { derivedStateOf { gulir.value > 0 } }
        // Bukan AnimatedVisibility: lapisan fadeIn memotong lunturan di luar tepi pita
        val tampak by animateFloatAsState(if (tergulir) 1f else 0f, label = "pita")
        val pita = halus(jadwal.langit.waktu.warna).copy(alpha = tampak)
        Box(Modifier.fillMaxWidth().windowInsetsTopHeight(tepiLayar).luntur(pita).background(pita))
    }
}

/** Bidang langit penuh sampai tepi atas layar; semua teks berada di bawah horizon agar tak tertimpa matahari. */
@Composable
private fun LangitHariIni(jadwal: Jadwal, isDarkMode: Boolean, onToggleDarkMode: () -> Unit) {
    val langit = jadwal.langit
    val teks = halus(langit.waktu.diAtasnya)
    Column(Modifier.fillMaxWidth()) {
        BidangLangit(langit, Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().hindariAtas().height(172.dp).padding(start = 8.dp, end = 8.dp, top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TombolLokasi(jadwal.kota)
                IconButton(onClick = onToggleDarkMode) {
                    Ganti(isDarkMode) {
                        Icon(
                            if (it) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = LocaleManager.L(if (it) "theme_light" else "theme_dark"),
                        )
                    }
                }
            }
        }
        CompositionLocalProvider(LocalContentColor provides teks) {
            Column(Modifier.fillMaxWidth().luntur(halus(langit.waktu.tanah), jauh = 48.dp).background(halus(langit.waktu.tanah)).hindariSamping().padding(top = 16.dp, bottom = 16.dp)) {
                Column(Modifier.padding(horizontal = 20.dp).semantics(mergeDescendants = true) {}) {
                    Ganti(langit.berikutnya) { Text(LocaleManager.prayerLabel(it.key), style = MaterialTheme.typography.titleLarge) }
                    val jam = jadwal.menitLagi / 60
                    val menit = jadwal.menitLagi % 60
                    AngkaHidup(
                        if (jam > 0) LocaleManager.LF("home_next_hm", jam, menit) else LocaleManager.LF("home_next_m", menit),
                        MaterialTheme.typography.headlineLarge,
                    )
                }
                Spacer(Modifier.height(16.dp))
                val t = jadwal.waktu
                val jam = listOf(
                    Waktu.SUBUH to t.subuh, Waktu.DZUHUR to t.dzuhur, Waktu.ASHAR to t.ashar,
                    Waktu.MAGHRIB to t.maghrib, Waktu.ISYA to t.isya,
                )
                // Huruf besar: lima kolom tidak cukup lebar dan jamnya terpotong, jadi dibagi ke beberapa baris
                if (LocalDensity.current.fontScale > 1.3f) {
                    StableFlowLayout(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                        jam.forEach { (w, jamnya) -> JamSholat(w, jamnya, langit, Modifier) }
                    }
                } else {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                        jam.forEach { (w, jamnya) -> JamSholat(w, jamnya, langit, Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun JamSholat(w: Waktu, jam: String, langit: Langit, modifier: Modifier) {
    val dipilih = w == langit.berikutnya
    val teks = langit.waktu.diAtasnya
    CompositionLocalProvider(LocalContentColor provides halus(if (dipilih) langit.waktu.tanah else teks)) {
        Column(
            modifier.clip(MaterialTheme.shapes.medium)
                .background(halus(if (dipilih) teks else teks.copy(alpha = 0f)))
                .padding(horizontal = if (LocalDensity.current.fontScale > 1.3f) 12.dp else 0.dp, vertical = 8.dp)
                .semantics(mergeDescendants = true) {},
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(LocaleManager.prayerLabel(w.key), style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(jam, style = MaterialTheme.typography.titleMedium, maxLines = 1)
        }
    }
}

@Composable
private fun TombolLokasi(kota: String) {
    val context = LocalContext.current
    val sp = remember { context.getSharedPreferences("UNGKER_PREF", Context.MODE_PRIVATE) }
    var mencari by remember { mutableStateOf(false) }
    var pilihKota by remember { mutableStateOf(false) }

    fun gagal() {
        mencari = false
        pilihKota = true
        Toast.makeText(context, LocaleManager.L("location_failed"), Toast.LENGTH_LONG).show()
    }
    val izinLokasi = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { izin ->
        if (izin.values.any { it }) {
            mencari = true
            getGpsLocation(context, onSuccess = { lat, lng, zona, label ->
                mencari = false
                sp.edit { lokasi(lat, lng, zona, label); putBoolean("sholat_gps_mode", true) }
            }, onFail = ::gagal)
        } else gagal()
    }

    TextButton(
        onClick = { pilihKota = true },
        colors = ButtonDefaults.textButtonColors(contentColor = LocalContentColor.current),
    ) {
        Icon(Icons.Default.LocationOn, contentDescription = LocaleManager.L("home_icon_location"), modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Ganti(if (mencari) LocaleManager.L("home_searching_location") else kota) { Text(it, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis) }
    }

    if (pilihKota) DialogKota(
        kota,
        onGps = {
            pilihKota = false
            izinLokasi.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        },
        onTutup = { pilihKota = false },
    )
}

/** Daftar bawaan bisa dipakai tanpa internet; kota lain di seluruh dunia dicari lewat internet. */
@Composable
private fun DialogKota(kota: String, onGps: () -> Unit, onTutup: () -> Unit) {
    val context = LocalContext.current
    val sp = remember { context.getSharedPreferences("UNGKER_PREF", Context.MODE_PRIVATE) }
    var cari by remember { mutableStateOf("") }
    var dariInternet by remember { mutableStateOf(emptyList<CityLocation>()) }
    var sibuk by remember { mutableStateOf(false) }
    val kata = cari.trim()
    val bawaan = remember(kata) { KOTA.filter { it.name.contains(kata, ignoreCase = true) || it.keterangan.contains(kata, ignoreCase = true) } }

    LaunchedEffect(kata) {
        dariInternet = emptyList()
        sibuk = kata.length >= 3
        if (!sibuk) return@LaunchedEffect
        delay(600) // tunggu selesai mengetik
        dariInternet = withContext(Dispatchers.IO) { cariKota(kata) }
        sibuk = false
    }

    fun pilih(k: CityLocation) {
        sp.edit { lokasi(k.lat, k.lng, k.zona, k.name); putBoolean("sholat_gps_mode", false) }
        onTutup()
    }

    AlertDialog(
        onDismissRequest = onTutup,
        title = { LayarPenuh(); Text(LocaleManager.L("sholat_picker_title")) },
        text = {
            Column {
                OutlinedTextField(
                    cari, { cari = it }, Modifier.fillMaxWidth(), singleLine = true, shape = MaterialTheme.shapes.medium,
                    placeholder = { Text(LocaleManager.L("city_search")) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                )
                Box(Modifier.fillMaxWidth().height(12.dp), contentAlignment = Alignment.Center) {
                    if (sibuk) LinearProgressIndicator(Modifier.fillMaxWidth())
                }
                LazyColumn(Modifier.height(380.dp)) {
                    if (kata.isEmpty()) item {
                        BarisKota(LocaleManager.L("location_use_device"), null, onGps) { Icon(Icons.Default.MyLocation, contentDescription = null, tint = greenAccent()) }
                    }
                    items(bawaan + dariInternet.filter { d -> bawaan.none { it.name == d.name && abs(it.lat - d.lat) < 0.5 } }) { k ->
                        BarisKota(k.name, k.keterangan, { pilih(k) }) {
                            if (k.name == kota) Icon(Icons.Default.Check, contentDescription = null, tint = greenAccent())
                        }
                    }
                    if (bawaan.isEmpty() && dariInternet.isEmpty() && !sibuk) item {
                        Text(LocaleManager.L("city_not_found"), style = MaterialTheme.typography.bodyLarge, color = textSecC(), modifier = Modifier.padding(vertical = 16.dp))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onTutup) { Text(LocaleManager.L("sholat_picker_close")) } },
    )
}

@Composable
private fun BarisKota(nama: String, keterangan: String?, onClick: () -> Unit, ikon: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable(role = Role.Button, onClick = onClick), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(nama, style = MaterialTheme.typography.titleMedium, color = textPrimC())
            if (!keterangan.isNullOrEmpty()) Text(keterangan, style = MaterialTheme.typography.bodySmall, color = textSecC())
        }
        ikon()
    }
}

/** [terkunci] null selama data masih dimuat. */
@Composable
private fun AksesAplikasi(sisaMs: Long, terkunci: Int?, onTambahWaktu: () -> Unit, onPilihAplikasi: () -> Unit) {
    val belumAda = terkunci == 0
    val sisa by animateFloatAsState((sisaMs / 3_600_000f).coerceIn(0f, 1f), label = "sisa")
    Ganti(sisaMs > 0 && !belumAda) { adaWaktu -> Column(Modifier.fillMaxWidth()) { if (adaWaktu) {
        val detik = sisaMs / 1000
        Text(LocaleManager.L("home_remaining_time"), style = MaterialTheme.typography.bodyMedium, color = textSecC())
        Text(String.format(Locale.US, "%d:%02d", detik / 60, detik % 60), style = MaterialTheme.typography.displayMedium, color = textPrimC())
        Spacer(Modifier.height(12.dp))
        LinearProgressIndicator(
            progress = { sisa },
            modifier = Modifier.fillMaxWidth().height(8.dp),
            color = greenAccent(),
            trackColor = trackBg(),
            drawStopIndicator = {},
        )
    } else {
        Text(LocaleManager.L(if (belumAda) "home_none_locked" else "home_access_locked"), style = MaterialTheme.typography.headlineMedium, color = textPrimC())
        Spacer(Modifier.height(4.dp))
        Text(
            when {
                belumAda -> LocaleManager.L("home_none_locked_desc")
                terkunci == null -> ""
                else -> LocaleManager.LF("home_access_locked_desc", terkunci)
            },
            style = MaterialTheme.typography.bodyLarge, color = textSecC(),
        )
    } } }
    Spacer(Modifier.height(16.dp))
    Button(
        onClick = if (belumAda) onPilihAplikasi else onTambahWaktu,
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        shape = MaterialTheme.shapes.medium,
    ) {
        Ganti(belumAda) { Text(LocaleManager.L(if (it) "home_choose_apps" else "home_add_time"), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center) }
    }
}

@Composable
private fun BarisHariIni(ikon: ImageVector, warna: Color, judul: String, keterangan: String, nilai: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(ikon, contentDescription = null, tint = warna, modifier = Modifier.size(28.dp))
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(judul, style = MaterialTheme.typography.titleMedium, color = textPrimC())
            Text(keterangan, style = MaterialTheme.typography.bodyMedium, color = textSecC())
        }
        Spacer(Modifier.width(12.dp))
        AngkaHidup(nilai, MaterialTheme.typography.titleLarge, color = warna)
    }
}

@Composable
fun CompatibilityCard() {
    val context = LocalContext.current
    var hasOverlay by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var hasUsage by remember { mutableStateOf(CompatibilityUtils.hasUsageStatsPermission(context)) }
    var hasAccessibility by remember { mutableStateOf(CompatibilityUtils.isAccessibilityServiceEnabled(context)) }
    var pengungkapan by remember { mutableStateOf(false) }
    var isBatteryIgnored by remember { mutableStateOf(CompatibilityUtils.isBatteryOptimizationIgnored(context)) }
    var isMiuiPopupDone by remember { mutableStateOf(CompatibilityUtils.isMiuiPopupPermissionGranted(context)) }
    var isMiuiLockDone by remember { mutableStateOf(CompatibilityUtils.isMiuiShowOnLockScreenGranted(context)) }
    var isFullScreenIntentAllowed by remember { mutableStateOf(CompatibilityUtils.canUseFullScreenIntent(context)) }
    var isExactAlarmAllowed by remember { mutableStateOf(CompatibilityUtils.canScheduleExactAlarms(context)) }
    var isOemManualDone by remember { mutableStateOf(CompatibilityUtils.isOemPermissionManualDone(context)) }
    
    val isXiaomi = remember { CompatibilityUtils.isXiaomi() }
    val isOppoRealme = remember { CompatibilityUtils.isOppoRealme() }
    val isVivo = remember { CompatibilityUtils.isVivo() }
    val isHuawei = remember { CompatibilityUtils.isHuawei() }
    val isAndroid14 = remember { Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE }
    val isAndroid12 = remember { Build.VERSION.SDK_INT >= Build.VERSION_CODES.S }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1500)
            hasOverlay = Settings.canDrawOverlays(context)
            hasUsage = CompatibilityUtils.hasUsageStatsPermission(context)
            hasAccessibility = CompatibilityUtils.isAccessibilityServiceEnabled(context)
            isBatteryIgnored = CompatibilityUtils.isBatteryOptimizationIgnored(context)
            isOemManualDone = CompatibilityUtils.isOemPermissionManualDone(context)
            isExactAlarmAllowed = CompatibilityUtils.canScheduleExactAlarms(context)
            if (isXiaomi) {
                isMiuiPopupDone = CompatibilityUtils.isMiuiPopupPermissionGranted(context)
                isMiuiLockDone = CompatibilityUtils.isMiuiShowOnLockScreenGranted(context)
            }
            if (isAndroid14) {
                isFullScreenIntentAllowed = CompatibilityUtils.canUseFullScreenIntent(context)
            }
        }
    }

    // PENTING: Logika "Sembunyikan" yang pintar
    val needsBatteryFix = !isBatteryIgnored
    val needsAndroid14Fix = isAndroid14 && !isFullScreenIntentAllowed
    val needsExactAlarmFix = isAndroid12 && !isExactAlarmAllowed
    val needsMiuiFix = isXiaomi && (!isMiuiPopupDone || !isMiuiLockDone)
    val needsOemReminder = (isOppoRealme || isVivo || isHuawei) && !isOemManualDone

    val shouldShow = !hasOverlay || !hasUsage || !hasAccessibility || needsBatteryFix || needsAndroid14Fix || needsExactAlarmFix || needsMiuiFix || needsOemReminder
    
    if (pengungkapan) PengungkapanAksesibilitas(onTolak = { pengungkapan = false }) {
        pengungkapan = false
        CompatibilityUtils.openAccessibilitySettings(context)
    }

    AnimatedVisibility(shouldShow) { Surface(
        modifier = Modifier.fillMaxWidth().animateContentSize(),
        shape = MaterialTheme.shapes.large,
        color = Waktu.ASHAR.warna,
        contentColor = Waktu.ASHAR.diAtasnya
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(LocaleManager.L("home_compatibility_detected"), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(LocaleManager.L("home_compatibility_desc"), style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))

            // Izin dasar yang dilewati saat onboarding
            if (!hasOverlay) CompatibilityItem(LocaleManager.L("ob_overlay_title")) { CompatibilityUtils.openOverlaySettings(context) }
            if (!hasUsage) CompatibilityItem(LocaleManager.L("ob_usage_title")) { CompatibilityUtils.openUsageSettings(context) }
            if (!hasAccessibility) CompatibilityItem(LocaleManager.L("ob_accessibility_title")) { pengungkapan = true }

            // Item 1: Battery (Universal)
            if (needsBatteryFix) {
                CompatibilityItem(
                    label = LocaleManager.L("home_perm_battery"),
                    onClick = { CompatibilityUtils.requestIgnoreBatteryOptimization(context) }
                )
            }

            // Item 2: Android 14 Full Screen Intent (Universal)
            if (needsAndroid14Fix) {
                CompatibilityItem(
                    label = LocaleManager.L("home_perm_overlay"),
                    onClick = { CompatibilityUtils.openFullScreenIntentSettings(context) }
                )
            }

            // Item 2.5: Exact Alarm (Krusial untuk Oppo/Realme)
            if (needsExactAlarmFix) {
                CompatibilityItem(
                    label = LocaleManager.L("home_perm_alarm"),
                    onClick = { CompatibilityUtils.openExactAlarmSettings(context) }
                )
            }

            // Item 3: Xiaomi Specifics
            if (isXiaomi) {
                if (!isMiuiPopupDone) {
                    CompatibilityItem(
                        label = LocaleManager.L("home_perm_popup"),
                            onClick = { CompatibilityUtils.openMiuiPopupPermission(context) }
                    )
                }
                if (!isMiuiLockDone) {
                    CompatibilityItem(
                        label = LocaleManager.L("home_perm_lock"),
                            onClick = { CompatibilityUtils.openMiuiPopupPermission(context) }
                    )
                }
                // Auto start (Gak bisa dicek, tampilkan saja sebagai info)
                CompatibilityItem(
                    label = LocaleManager.L("home_perm_autostart"),
                    onClick = { CompatibilityUtils.openAutoStartSettings(context) }
                )
            } 
            
            // Item 4: Oppo/Realme/Vivo Specifics
            else if (isOppoRealme || isVivo || isHuawei) {
                CompatibilityItem(
                    label = LocaleManager.L("home_perm_floating"),
                    onClick = { CompatibilityUtils.openShowOnLockScreenSettings(context) }
                )
                Button(
                    onClick = { 
                        CompatibilityUtils.setOemPermissionManualDone(context)
                        isOemManualDone = true
                    },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Waktu.ASHAR.diAtasnya, contentColor = Waktu.ASHAR.warna)
                ) {
                    Text(LocaleManager.L("home_already_enabled"), style = MaterialTheme.typography.titleSmall)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    LocaleManager.L("home_compatibility_oem_desc"),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    } }
}

@Composable
private fun CompatibilityItem(label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
        Icon(Icons.Default.ChevronRight, contentDescription = null)
    }
}

@Composable
private fun ContohLangit(jam: List<Double>) = UngkerTheme(false) {
    Column {
        val t = hitungWaktuSholat(2026, 12, 29, -6.2088, 106.8456, 7.0)
        jam.forEach { LangitHariIni(jadwalPada(t, it * 3600, "Jakarta"), isDarkMode = false, onToggleDarkMode = {}) }
    }
}

@Preview @Composable private fun LangitPagi() = ContohLangit(listOf(4.5, 9.0))
@Preview @Composable private fun LangitSore() = ContohLangit(listOf(16.5, 18.5))
@Preview @Composable private fun LangitMalam() = ContohLangit(listOf(20.0, 12.0))
