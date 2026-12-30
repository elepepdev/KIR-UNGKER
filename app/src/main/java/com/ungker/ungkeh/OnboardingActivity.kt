package com.ungker.ungkeh

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.TimeZone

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
                OnboardingScreen { password -> simpanOnboarding(this, password); goToMain() }
            }
        }
    }

    private fun goToMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}

// ─── Langkah dan draf jawaban ────────────────────────────────────────────────

enum class Langkah { MULAI, OVERLAY, PEMAKAIAN, AKSESIBILITAS, BATERAI, NOTIFIKASI, LOKASI, MEREK, APLIKASI, BATAS, PENGGUNA }

fun langkahOnboarding(sdk: Int, merekKhusus: Boolean) = Langkah.entries.filter {
    when (it) {
        Langkah.NOTIFIKASI -> sdk >= Build.VERSION_CODES.TIRAMISU
        Langkah.MEREK -> merekKhusus
        else -> true
    }
}

/** Langkah sesudah [kini]; izin yang sudah diberikan dilewati. */
fun langkahBerikutnya(semua: List<Langkah>, kini: Langkah, sudahAda: (Langkah) -> Boolean) =
    semua.drop(semua.indexOf(kini) + 1).firstOrNull { !sudahAda(it) } ?: semua.last()

/**
 * Jawaban sementara, supaya onboarding bisa dilanjutkan setelah aplikasi ditutup.
 * Dipisah dari UNGKER_PREF karena layanan aksesibilitas sudah bisa aktif dan mengunci sebelum onboarding selesai.
 */
private fun draf(context: Context) = context.getSharedPreferences("ONBOARDING_DRAF", Context.MODE_PRIVATE)

/** Tanpa izin lokasi: kota di zona waktu HP, supaya pengguna di luar negeri tidak mendapat jadwal Jakarta. */
fun kotaBawaan(zona: String): CityLocation {
    val jakarta = KOTA.first { it.name == "Jakarta" }
    return if (zona == jakarta.zona) jakarta else KOTA.firstOrNull { it.zona == zona } ?: jakarta
}

private fun simpanOnboarding(context: Context, password: String) {
    val sp = context.getSharedPreferences("UNGKER_PREF", Context.MODE_PRIVATE)
    val draf = draf(context)
    val uid = sp.getString("user_uid", null) ?: (100000..999999).random().toString()
    val role = draf.getString("role", "personal")!!
    sp.edit {
        putString("user_uid", uid)
        putString("user_name", draf.getString("nama", "")!!.trim().ifBlank { LocaleManager.LF("onboarding_default_username", uid) })
        putStringSet("blocked_apps", draf.getStringSet("aplikasi", emptySet())!!.toSet())
        putLong("social_media_limit_minutes", draf.getLong("batas", 60L))
        val bawaan = kotaBawaan(TimeZone.getDefault().id)
        if (draf.contains("zona")) lokasi(draf.getFloat("lat", 0f).toDouble(), draf.getFloat("lng", 0f).toDouble(), draf.getString("zona", "")!!, draf.getString("kota", "")!!)
        else lokasi(bawaan.lat, bawaan.lng, bawaan.zona, bawaan.name)
        // Izin ada tapi sinyal belum dapat: service akan mencoba lagi
        putBoolean("sholat_gps_mode", draf.contains("lat") || sudahAda(context, Langkah.LOKASI))
        putString("user_role", role)
        putString("parent_password", if (role == "parent") password else "")
        // Pribadi cukup kendali diri; orang tua mengontrol HP anak
        putBoolean("feature_deep_friction_enabled", role == "parent")
        putBoolean("onboarding_done", true)
    }
    draf.edit { clear() }
}

/** Untuk langkah yang bukan izin selalu false, jadi tidak pernah dilewati. */
private fun sudahAda(context: Context, langkah: Langkah): Boolean {
    fun izin(nama: String) = ContextCompat.checkSelfPermission(context, nama) == PackageManager.PERMISSION_GRANTED
    return when (langkah) {
        Langkah.OVERLAY -> Settings.canDrawOverlays(context)
        Langkah.PEMAKAIAN -> CompatibilityUtils.hasUsageStatsPermission(context)
        Langkah.AKSESIBILITAS -> CompatibilityUtils.isAccessibilityServiceEnabled(context)
        Langkah.BATERAI -> CompatibilityUtils.isBatteryOptimizationIgnored(context)
        Langkah.NOTIFIKASI -> Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || izin(Manifest.permission.POST_NOTIFICATIONS)
        Langkah.LOKASI -> izin(Manifest.permission.ACCESS_FINE_LOCATION) || izin(Manifest.permission.ACCESS_COARSE_LOCATION)
        else -> false
    }
}

// ─── Layar ───────────────────────────────────────────────────────────────────

@Composable
fun OnboardingScreen(onSelesai: (password: String) -> Unit) {
    val context = LocalContext.current
    val draf = remember { draf(context) }
    val semua = remember { langkahOnboarding(Build.VERSION.SDK_INT, CompatibilityUtils.merekKhusus() != null) }
    var langkah by remember {
        mutableStateOf(semua.find { it.name == draf.getString("langkah", null) } ?: Langkah.MULAI)
    }
    fun ke(baru: Langkah) {
        langkah = baru
        draf.edit { putString("langkah", baru.name) }
    }
    val mundur = { ke(semua[semua.indexOf(langkah) - 1]) }
    BackHandler(enabled = langkah != Langkah.MULAI, onBack = mundur)

    Ganti(langkah, gerak = ::menutup) { kini ->
        val posisi = semua.indexOf(kini)
        val total = semua.size - 1
        val lanjut = { ke(langkahBerikutnya(semua, kini) { sudahAda(context, it) }) }
        when (kini) {
            Langkah.MULAI -> HalamanMulai(lanjut)
            Langkah.MEREK -> HalamanMerek(posisi, total, mundur, lanjut)
            Langkah.APLIKASI -> HalamanAplikasi(posisi, total, mundur, lanjut)
            Langkah.BATAS -> HalamanBatas(posisi, total, mundur, lanjut)
            Langkah.PENGGUNA -> HalamanPengguna(posisi, total, mundur, onSelesai)
            else -> HalamanIzin(kini, posisi, total, mundur, lanjut)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HalamanMulai(onLanjut: () -> Unit) {
    val waktu = rememberJadwal().langit.waktu
    KerangkaKunci(
        judul = LocaleManager.L("ob_start_title"),
        keterangan = LocaleManager.L("ob_start_desc"),
        penuh = true,
        aksi = {
            Button(onLanjut, TombolPenuh, colors = ButtonDefaults.buttonColors(containerColor = waktu.diAtasnya, contentColor = waktu.warna)) {
                Text(LocaleManager.L("ob_start_button"), style = MaterialTheme.typography.titleMedium)
            }
        }
    ) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            listOf("id" to "Indonesia", "en" to "English").forEachIndexed { i, (kode, label) ->
                SegmentedButton(
                    LocaleManager.getLanguage() == kode, { LocaleManager.setLanguage(kode) }, SegmentedButtonDefaults.itemShape(i, 2),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = waktu.diAtasnya, activeContentColor = waktu.warna, activeBorderColor = waktu.diAtasnya,
                        inactiveContainerColor = Color.Transparent, inactiveContentColor = waktu.diAtasnya, inactiveBorderColor = waktu.diAtasnya
                    )
                ) { Text(label) }
            }
        }
        Spacer(Modifier.height(16.dp))
        Poin(Icons.Default.Lock, "ob_point_lock")
        Poin(Icons.AutoMirrored.Filled.MenuBook, "ob_point_read")
        Poin(Icons.Default.Mosque, "ob_point_prayer")
    }
}

@Composable
private fun Poin(ikon: ImageVector, key: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(ikon, contentDescription = null)
        Spacer(Modifier.width(16.dp))
        Text(LocaleManager.L(key), style = MaterialTheme.typography.bodyLarge)
    }
}

private class Izin(val ikon: ImageVector, val judul: String, val alasan: String, val cara: String)

private val IZIN = mapOf(
    Langkah.OVERLAY to Izin(Icons.Default.Layers, "ob_overlay_title", "ob_overlay_desc", "ob_find_switch"),
    Langkah.PEMAKAIAN to Izin(Icons.Default.BarChart, "ob_usage_title", "ob_usage_desc", "ob_find_switch"),
    Langkah.AKSESIBILITAS to Izin(Icons.Default.Accessibility, "ob_accessibility_title", "ob_accessibility_desc", "ob_accessibility_how"),
    Langkah.BATERAI to Izin(Icons.Default.BatteryChargingFull, "ob_battery_title", "ob_battery_desc", "ob_allow_popup"),
    Langkah.NOTIFIKASI to Izin(Icons.Default.Notifications, "ob_notif_title", "ob_notif_desc", "ob_allow_popup"),
    Langkah.LOKASI to Izin(Icons.Default.LocationOn, "ob_location_title", "ob_location_desc", "ob_allow_popup"),
)

/** Satu izin per layar. Semuanya bisa dilewati; yang belum diberikan muncul lagi di Hari ini. */
@Composable
private fun HalamanIzin(langkah: Langkah, posisi: Int, total: Int, onBack: () -> Unit, onLanjut: () -> Unit) {
    val context = LocalContext.current
    val izin = IZIN.getValue(langkah)
    var ada by remember { mutableStateOf(sudahAda(context, langkah)) }
    var dicoba by rememberSaveable { mutableStateOf(false) }
    var pengungkapan by remember { mutableStateOf(false) }

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            // Sebagian HP baru melaporkan izin sesaat setelah kembali dari setelan
            while (true) { ada = sudahAda(context, langkah); delay(500) }
        }
    }
    if (langkah == Langkah.LOKASI) LaunchedEffect(ada) {
        if (ada) getGpsLocation(context, onSuccess = { lat, lng, zona, kota ->
            draf(context).edit { putFloat("lat", lat.toFloat()); putFloat("lng", lng.toFloat()); putString("zona", zona); putString("kota", kota) }
        }, onFail = {})
    }

    val minta = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { hasil ->
        // Sesudah dua kali ditolak Android tidak menampilkan dialog lagi; tinggal lewat setelan
        val bisaDitanyaLagi = hasil.keys.any { ActivityCompat.shouldShowRequestPermissionRationale(context as Activity, it) }
        if (hasil.isNotEmpty() && hasil.values.none { it } && !bisaDitanyaLagi) bukaInfoAplikasi(context)
    }
    fun buka() {
        dicoba = true
        when (langkah) {
            Langkah.OVERLAY -> CompatibilityUtils.openOverlaySettings(context)
            Langkah.PEMAKAIAN -> CompatibilityUtils.openUsageSettings(context)
            Langkah.AKSESIBILITAS -> CompatibilityUtils.openAccessibilitySettings(context)
            Langkah.BATERAI -> CompatibilityUtils.requestIgnoreBatteryOptimization(context)
            Langkah.NOTIFIKASI -> minta.launch(arrayOf(Manifest.permission.POST_NOTIFICATIONS))
            else -> minta.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        }
    }

    if (pengungkapan) PengungkapanAksesibilitas(onTolak = { pengungkapan = false }) { pengungkapan = false; buka() }

    KerangkaKunci(
        judul = LocaleManager.L(izin.judul),
        keterangan = LocaleManager.L(izin.alasan),
        selesai = posisi, total = total, onBack = onBack,
        aksi = {
            Ganti(ada) { diberi -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { if (diberi) {
                Button(onLanjut, TombolPenuh) { Text(LocaleManager.L("onboarding_next"), style = MaterialTheme.typography.titleMedium) }
            } else {
                Button({ if (langkah == Langkah.AKSESIBILITAS) pengungkapan = true else buka() }, TombolPenuh) {
                    Text(LocaleManager.L(if (izin.cara == "ob_allow_popup") "ob_allow" else "ob_open_settings"), style = MaterialTheme.typography.titleMedium)
                }
                TextButton(onLanjut, TombolPenuh) { Text(LocaleManager.L("ob_skip")) }
            } } }
        }
    ) { Ganti(ada) { diberi -> Column(Modifier.fillMaxWidth()) {
        if (diberi) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = greenAccent(), modifier = Modifier.size(40.dp))
                Spacer(Modifier.width(16.dp))
                Text(LocaleManager.L("perm_granted"), style = MaterialTheme.typography.titleLarge)
            }
            return@Column
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(izin.ikon, contentDescription = null, tint = warnaWaktu(rememberJadwal().langit.waktu), modifier = Modifier.size(40.dp))
            Spacer(Modifier.width(16.dp))
            Text(LocaleManager.L(izin.cara), style = MaterialTheme.typography.bodyLarge)
        }
        // Android 13+ menahan izin ini untuk aplikasi yang dipasang dari luar Play Store
        if (dicoba && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && izin.cara != "ob_allow_popup") {
            Spacer(Modifier.height(24.dp))
            Text(LocaleManager.L("ob_restricted_title"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            Text(LocaleManager.L("ob_restricted_desc"), style = MaterialTheme.typography.bodyLarge, color = textSecC(), modifier = Modifier.padding(top = 4.dp))
            OutlinedButton({ bukaInfoAplikasi(context) }, Modifier.padding(top = 12.dp)) { Text(LocaleManager.L("ob_open_app_info")) }
        }
    } } }
}

private fun bukaInfoAplikasi(context: Context) {
    try {
        context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri()))
    } catch (_: ActivityNotFoundException) {}
}

/** Pengungkapan wajib Play Store: tampil sebelum setelan aksesibilitas dibuka, dan butuh persetujuan jelas. */
@Composable
fun PengungkapanAksesibilitas(onTolak: () -> Unit, onSetuju: () -> Unit) {
    AlertDialog(
        onDismissRequest = onTolak,
        title = { LayarPenuh(); Text(LocaleManager.L("permission_disclosure_title")) },
        text = { Text(LocaleManager.L("permission_disclosure_desc"), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.verticalScroll(rememberScrollState())) },
        confirmButton = { Button(onSetuju) { Text(LocaleManager.L("permission_disclosure_agree")) } },
        dismissButton = { TextButton(onTolak) { Text(LocaleManager.L("permission_disclosure_cancel")) } }
    )
}

/** Setelan khusus Xiaomi, OPPO, Realme, Vivo, dan Huawei; sebagian besar tidak bisa diperiksa dari aplikasi. */
@Composable
private fun HalamanMerek(posisi: Int, total: Int, onBack: () -> Unit, onLanjut: () -> Unit) {
    val context = LocalContext.current
    val merek = CompatibilityUtils.merekKhusus().orEmpty()
    KerangkaKunci(
        judul = LocaleManager.LF("ob_brand_title", merek),
        keterangan = LocaleManager.LF("ob_brand_desc", merek),
        selesai = posisi, total = total, onBack = onBack,
        aksi = {
            Button({ CompatibilityUtils.setOemPermissionManualDone(context); onLanjut() }, TombolPenuh) {
                Text(LocaleManager.L("ob_brand_done"), style = MaterialTheme.typography.titleMedium)
            }
            TextButton(onLanjut, TombolPenuh) { Text(LocaleManager.L("ob_skip")) }
        }
    ) {
        Text(LocaleManager.L("ob_brand_popup"), style = MaterialTheme.typography.titleMedium)
        Text(LocaleManager.L("ob_brand_popup_desc"), style = MaterialTheme.typography.bodyLarge, color = textSecC())
        OutlinedButton({ CompatibilityUtils.openShowOnLockScreenSettings(context) }, Modifier.padding(top = 8.dp)) { Text(LocaleManager.L("ob_open_settings")) }
        Spacer(Modifier.height(24.dp))
        Text(LocaleManager.L("ob_brand_autostart"), style = MaterialTheme.typography.titleMedium)
        Text(LocaleManager.L("ob_brand_autostart_desc"), style = MaterialTheme.typography.bodyLarge, color = textSecC())
        OutlinedButton({ CompatibilityUtils.openAutoStartSettings(context) }, Modifier.padding(top = 8.dp)) { Text(LocaleManager.L("ob_open_settings")) }
    }
}

@Composable
private fun HalamanAplikasi(posisi: Int, total: Int, onBack: () -> Unit, onLanjut: () -> Unit) {
    val context = LocalContext.current
    val draf = remember { draf(context) }
    var dipilih by remember { mutableStateOf(draf.getStringSet("aplikasi", emptySet())!!.toSet()) }
    var aplikasi by remember { mutableStateOf<List<AppInfo>?>(null) }
    LaunchedEffect(Unit) { aplikasi = withContext(Dispatchers.IO) { muatAplikasi(context, dipilih) } }

    KerangkaKunci(
        judul = LocaleManager.L("ob_apps_title"),
        keterangan = LocaleManager.L("ob_apps_desc"),
        selesai = posisi, total = total, onBack = onBack,
        aksi = {
            Button(onLanjut, TombolPenuh, enabled = dipilih.isNotEmpty() || aplikasi?.isEmpty() == true) {
                Text(
                    if (dipilih.isEmpty()) LocaleManager.L("onboarding_next") else LocaleManager.LF("ob_apps_next", dipilih.size),
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    ) {
        val daftar = aplikasi
        AnimatedVisibility(daftar == null, Modifier.align(Alignment.CenterHorizontally)) { CircularProgressIndicator() }
        if (daftar?.isEmpty() == true) Text(LocaleManager.L("ob_apps_empty"), style = MaterialTheme.typography.bodyLarge)
        // shortcut: semua baris disusun sekaligus, pakai LazyColumn bila ada HP dengan ratusan medsos dan game
        daftar?.forEach { app ->
            key(app.packageName) {
                BarisAplikasi(app, app.packageName in dipilih, null, false, Modifier, tepi = 0.dp) {
                    dipilih = if (app.packageName in dipilih) dipilih - app.packageName else dipilih + app.packageName
                    draf.edit { putStringSet("aplikasi", dipilih) }
                }
            }
        }
    }
}

@Composable
private fun HalamanBatas(posisi: Int, total: Int, onBack: () -> Unit, onLanjut: () -> Unit) {
    val context = LocalContext.current
    val draf = remember { draf(context) }
    var batas by remember { mutableLongStateOf(draf.getLong("batas", 60L)) }
    KerangkaKunci(
        judul = LocaleManager.L("ob_limit_title"),
        keterangan = LocaleManager.L("ob_limit_desc"),
        selesai = posisi, total = total, onBack = onBack,
        aksi = { Button(onLanjut, TombolPenuh) { Text(LocaleManager.L("onboarding_next"), style = MaterialTheme.typography.titleMedium) } }
    ) {
        Column(Modifier.selectableGroup()) {
            for (menit in listOf(30L, 45L, 60L, 90L, 120L)) {
                BarisPilihan((menit * 60_000L).toHhMm(), LocaleManager.L("time_${menit}min_desc"), batas == menit) {
                    batas = menit
                    draf.edit { putLong("batas", menit) }
                }
            }
        }
    }
}

@Composable
private fun BarisPilihan(judul: String, keterangan: String, dipilih: Boolean, onPilih: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().selectable(dipilih, role = Role.RadioButton, onClick = onPilih).heightIn(min = 64.dp).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(dipilih, onClick = null)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(judul, style = MaterialTheme.typography.titleMedium)
            Text(keterangan, style = MaterialTheme.typography.bodyMedium, color = textSecC())
        }
    }
}

@Composable
private fun HalamanPengguna(posisi: Int, total: Int, onBack: () -> Unit, onSelesai: (String) -> Unit) {
    val context = LocalContext.current
    val draf = remember { draf(context) }
    var role by remember { mutableStateOf(draf.getString("role", "personal")!!) }
    var nama by remember { mutableStateOf(draf.getString("nama", "")!!) }
    // Password tidak masuk draf; cukup bertahan saat layar diputar
    var password by rememberSaveable { mutableStateOf("") }
    var terlihat by remember { mutableStateOf(false) }

    KerangkaKunci(
        judul = LocaleManager.L("role_title"),
        selesai = posisi, total = total, onBack = onBack,
        aksi = {
            Button({ onSelesai(password) }, TombolPenuh, enabled = role != "parent" || password.length >= 4) {
                Text(LocaleManager.L("ob_finish"), style = MaterialTheme.typography.titleMedium)
            }
        }
    ) {
        Column(Modifier.selectableGroup()) {
            for (pilihan in listOf("personal", "parent")) {
                BarisPilihan(LocaleManager.L("role_${pilihan}_title"), LocaleManager.L("role_${pilihan}_desc"), role == pilihan) {
                    role = pilihan
                    draf.edit { putString("role", pilihan) }
                }
            }
        }
        AnimatedVisibility(role == "parent") {
            OutlinedTextField(
                value = password, onValueChange = { password = it },
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp), singleLine = true, shape = MaterialTheme.shapes.medium,
                label = { Text(LocaleManager.L("password_dialog_title")) },
                supportingText = { Text(LocaleManager.L("ob_password_hint")) },
                visualTransformation = if (terlihat) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = {
                    IconButton({ terlihat = !terlihat }) {
                        Icon(if (terlihat) Icons.Default.VisibilityOff else Icons.Default.Visibility, LocaleManager.L(if (terlihat) "ob_password_hide" else "ob_password_show"))
                    }
                }
            )
        }
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = nama,
            onValueChange = { if (it.length <= 24) { nama = it; draf.edit { putString("nama", it) } } },
            modifier = Modifier.fillMaxWidth(), singleLine = true, shape = MaterialTheme.shapes.medium,
            label = { Text(LocaleManager.L("ob_name_label")) }
        )
    }
}
