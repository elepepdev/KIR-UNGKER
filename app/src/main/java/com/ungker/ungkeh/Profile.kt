package com.ungker.ungkeh

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.tween
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/** Periksa dan update semua badge — dipanggil saat ProfilScreen dibuka */
fun checkAndUpdateBadges(context: Context) {
    val sp      = context.getSharedPreferences("UNGKER_PREF", Context.MODE_PRIVATE)
    val sessions = sp.getStringSet("reading_sessions", emptySet()) ?: emptySet()
    
    val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    val lastDate = sp.getString("no_brainwash_last_date", "") ?: ""
    val todayMs  = getDistractionTodayMs(context)
    val userSocialMediaLimitMinutes = sp.getLong("social_media_limit_minutes", 60L)
    val userDetoxLimitMs = userSocialMediaLimitMinutes * 60 * 1000L

    sp.edit {
        // ── Badge 1: Rising Sun ───────────────────────────────────────────────
        if (!sp.getBoolean("badge_rising_sun", false)) {
            val hasEarlySession = sessions.any { s ->
                val parts = s.split("_")
                val hour  = parts.getOrNull(1)?.toIntOrNull() ?: -1
                hour in 4..6
            }
            if (hasEarlySession) putBoolean("badge_rising_sun", true)
        }

        // ── Badge 2: Too Late! Go To Sleep ───────────────────────────────────
        if (!sp.getBoolean("badge_too_late", false)) {
            val hasLateSession = sessions.any { s ->
                val hour = s.split("_").getOrNull(1)?.toIntOrNull() ?: -1
                hour >= 22 || (hour >= 0 && hour < 4)
            }
            if (hasLateSession) putBoolean("badge_too_late", true)
        }

        // ── DETOX STREAK & Badge 3 ───────────────────────────────────────────
        var currentStreak = sp.getInt("no_brainwash_streak", 0)

        // 1. Reset SEGERA jika hari ini sudah tembus limit
        if (todayMs >= userDetoxLimitMs) {
            currentStreak = 0
            putInt("no_brainwash_streak", 0)
            putString("no_brainwash_last_date", todayStr)
        } else {
            // 2. Jika hari berganti, cek apakah kemarin lulus
            if (lastDate.isNotEmpty() && lastDate != todayStr) {
                // Cek apakah ada bolong hari (gap > 1 hari)
                val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                try {
                    val last = fmt.parse(lastDate)
                    val now  = fmt.parse(todayStr)
                    if (last != null && now != null) {
                        val diffDays = (now.time - last.time) / (24 * 3600 * 1000)
                        
                        if (diffDays == 1L) {
                            // Berhasil melewati kemarin tanpa tembus limit (karena streak tidak nol hari ini)
                            currentStreak += 1
                        } else if (diffDays > 1L) {
                            // Ada hari yang terlewat tidak buka aplikasi / tidak lulus
                            currentStreak = 1 // Mulai lagi dari 1 untuk hari ini yang masih di bawah limit
                        }
                    }
                } catch (_: Exception) {
                    currentStreak = 1
                }
                putInt("no_brainwash_streak", currentStreak)
                putString("no_brainwash_last_date", todayStr)
            } else if (lastDate.isEmpty()) {
                // Inisialisasi pertama kali
                currentStreak = 1
                putInt("no_brainwash_streak", 1)
                putString("no_brainwash_last_date", todayStr)
            }
        }

        // 3. Unlock badge jika syarat terpenuhi
        if (currentStreak >= 3 && !sp.getBoolean("badge_no_brainwash", false)) {
            putBoolean("badge_no_brainwash", true)
        }
    }
}

// ─── Lencana ─────────────────────────────────────────────────────────────────

private class Lencana(val key: String, val warna: Color, val gambar: DrawScope.(latar: Color, tinta: Color) -> Unit)

private val SEMUA_LENCANA = listOf(
    // Matahari terbit di atas horizon
    Lencana("badge_rising_sun", Waktu.SUBUH.warna) { _, tinta ->
        val r = size.width * 0.17f
        val pusat = Offset(center.x, size.height * 0.62f)
        clipRect(bottom = pusat.y) {
            drawCircle(tinta, r, pusat)
            for (sudut in -60..60 step 30) rotate(sudut.toFloat(), pusat) {
                drawLine(tinta, pusat - Offset(0f, r * 1.4f), pusat - Offset(0f, r * 1.9f), r * 0.28f, StrokeCap.Round)
            }
        }
        drawLine(tinta, Offset(size.width * 0.22f, pusat.y + r * 0.4f), Offset(size.width * 0.78f, pusat.y + r * 0.4f), r * 0.28f, StrokeCap.Round)
    },
    // Bulan sabit dan bintang
    Lencana("badge_too_late", Waktu.ISYA.warna) { _, tinta ->
        val r = size.width * 0.25f
        val penuh = Path().apply { addOval(Rect(center - Offset(r * 0.15f, 0f), r)) }
        val potong = Path().apply { addOval(Rect(center + Offset(r * 0.4f, -r * 0.3f), r * 0.85f)) }
        drawPath(Path.combine(PathOperation.Difference, penuh, potong), tinta)
        drawCircle(tinta, r * 0.13f, center + Offset(r * 0.45f, -r * 0.55f))
        drawCircle(tinta, r * 0.09f, center + Offset(r * 0.95f, -r * 0.05f))
    },
    // HP di balik perisai; tiga titik = tiga hari
    Lencana("badge_no_brainwash", LightTheme.green) { latar, tinta ->
        val w = size.width
        drawRoundRect(tinta, Offset(w * 0.3f, w * 0.2f), Size(w * 0.32f, w * 0.54f), CornerRadius(w * 0.05f))
        drawRoundRect(latar, Offset(w * 0.34f, w * 0.26f), Size(w * 0.24f, w * 0.4f), CornerRadius(w * 0.02f))
        fun perisai(lebar: Float) = Path().apply {
            val x = w * 0.6f; val y = w * 0.58f
            moveTo(x, y - lebar)
            lineTo(x + lebar * 0.85f, y - lebar * 0.65f)
            quadraticTo(x + lebar * 0.85f, y + lebar * 0.65f, x, y + lebar)
            quadraticTo(x - lebar * 0.85f, y + lebar * 0.65f, x - lebar * 0.85f, y - lebar * 0.65f)
            close()
        }
        drawPath(perisai(w * 0.25f), latar)
        drawPath(perisai(w * 0.2f), tinta)
        for (i in -1..1) drawCircle(latar, w * 0.025f, Offset(w * (0.6f + 0.08f * i), w * 0.56f))
    },
)

@Composable
private fun BarisLencana(lencana: Lencana, terbuka: Boolean) {
    val latar by animateColorAsState(if (terbuka) lencana.warna else cardAltBg(), tween(600), label = "latar")
    val tinta by animateColorAsState(if (!terbuka) textMutC() else Color.White, tween(600), label = "tinta")
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp).semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(64.dp)) {
            drawCircle(latar)
            lencana.gambar(this, latar, tinta)
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(LocaleManager.L(lencana.key), style = MaterialTheme.typography.titleMedium)
            Text(LocaleManager.L(lencana.key + "_desc"), style = MaterialTheme.typography.bodyMedium, color = textSecC())
        }
        AnimatedVisibility(terbuka) {
            Icon(Icons.Default.Check, LocaleManager.L("profile_badge_earned"), tint = greenAccent(), modifier = Modifier.padding(start = 12.dp))
        }
    }
}

// ─── Layar profil ────────────────────────────────────────────────────────────

@Composable
fun ProfilScreen(waktu: Waktu, onToggleDarkMode: () -> Unit) {
    val context = LocalContext.current
    val sp = remember { context.getSharedPreferences("UNGKER_PREF", Context.MODE_PRIVATE) }
    var terbuka by remember { mutableStateOf(SEMUA_LENCANA.filter { sp.getBoolean(it.key, false) }) }
    var streak by remember { mutableIntStateOf(getDetoxStreak(context)) }
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) { checkAndUpdateBadges(context) }
        terbuka = SEMUA_LENCANA.filter { sp.getBoolean(it.key, false) }
        streak = getDetoxStreak(context)
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 20.dp)) {
        Identitas(waktu)
        StableFlowLayout(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp), hSpacing = 24.dp, vSpacing = 12.dp) {
            Angka("${remember { sp.getInt("total_verses", 0) }}", "profile_stat_ayat")
            Angka("$streak", "profile_stat_streak")
            Angka("${terbuka.size}/${SEMUA_LENCANA.size}", "profile_stat_badge")
        }
        JudulBagian("profile_stat_badge")
        SEMUA_LENCANA.forEach { BarisLencana(it, it in terbuka) }
        HorizontalDivider(Modifier.padding(horizontal = 20.dp, vertical = 16.dp), color = dividerC())
        Pengaturan(onToggleDarkMode)
        Tentang()
    }
}

@Composable
private fun JudulBagian(key: String) {
    Text(
        LocaleManager.L(key), style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 4.dp).semantics { heading() }
    )
}

@Composable
private fun Angka(nilai: String, key: String) {
    Column(Modifier.semantics(mergeDescendants = true) {}) {
        AngkaHidup(nilai, MaterialTheme.typography.headlineMedium)
        Text(LocaleManager.L(key), style = MaterialTheme.typography.bodyMedium, color = textSecC())
    }
}

@Composable
private fun Identitas(waktu: Waktu) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sp = remember { context.getSharedPreferences("UNGKER_PREF", Context.MODE_PRIVATE) }
    val uid = remember {
        sp.getString("user_uid", null) ?: (10000..99999).random().toString().also { sp.edit { putString("user_uid", it) } }
    }
    var nama by remember { mutableStateOf(sp.getString("user_name", null) ?: LocaleManager.LF("onboarding_default_username", uid)) }
    var ubahNama by remember { mutableStateOf(false) }
    var foto by remember { mutableStateOf(sp.getString("profile_picture", null)?.let(::File)?.takeIf { it.exists() }) }
    // Foto baru menimpa berkas yang sama; waktunya yang memberi tahu Compose bahwa isinya berubah
    var fotoDiubah by remember { mutableLongStateOf(foto?.lastModified() ?: 0L) }

    val pilihFoto = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) scope.launch {
            val berkas = File(context.filesDir, "profile_picture.jpg")
            val berhasil = withContext(Dispatchers.IO) {
                runCatching { context.contentResolver.openInputStream(uri)!!.use { masuk -> berkas.outputStream().use { masuk.copyTo(it) } } }.isSuccess
            }
            if (berhasil) {
                sp.edit { putString("profile_picture", berkas.absolutePath) }
                foto = berkas
                fotoDiubah = System.currentTimeMillis()
            }
        }
    }

    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(72.dp).clip(CircleShape).background(waktu.warna)
                .clickable(onClickLabel = LocaleManager.L("profile_change_photo"), role = Role.Button) { pilihFoto.launch("image/*") },
            contentAlignment = Alignment.Center
        ) {
            Text((nama.firstOrNull() ?: 'F').uppercase(), style = MaterialTheme.typography.headlineLarge, color = waktu.diAtasnya)
            foto?.let {
                AsyncImage(
                    model = remember(fotoDiubah) { ImageRequest.Builder(context).data(it).setParameter("diubah", fotoDiubah).build() },
                    contentDescription = LocaleManager.L("profile_photo"), contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()
                )
            }
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(nama, style = MaterialTheme.typography.headlineMedium)
            Text("#$uid", style = MaterialTheme.typography.bodyMedium, color = textSecC())
        }
        IconButton(onClick = { ubahNama = true }) { Icon(Icons.Default.Edit, LocaleManager.L("profile_edit_name")) }
    }

    if (ubahNama) {
        var isi by remember { mutableStateOf(nama) }
        AlertDialog(
            onDismissRequest = { ubahNama = false },
            title = { LayarPenuh(); Text(LocaleManager.L("profile_edit_name")) },
            text = {
                OutlinedTextField(isi, { if (it.length <= 24) isi = it }, singleLine = true, shape = MaterialTheme.shapes.medium, placeholder = { Text(LocaleManager.L("input_name_placeholder")) })
            },
            confirmButton = {
                Button(enabled = isi.isNotBlank(), onClick = {
                    nama = isi.trim()
                    sp.edit { putString("user_name", nama) }
                    ubahNama = false
                }) { Text(LocaleManager.L("button_save")) }
            },
            dismissButton = { TextButton(onClick = { ubahNama = false }) { Text(LocaleManager.L("button_cancel")) } }
        )
    }
}

// ─── Pengaturan ──────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Pengaturan(onToggleDarkMode: () -> Unit) {
    val context = LocalContext.current
    val sp = remember { context.getSharedPreferences("UNGKER_PREF", Context.MODE_PRIVATE) }
    val fitur = remember {
        mutableStateMapOf<String, Boolean>().apply {
            listOf("feature_deep_friction_enabled", "feature_sholat_lock_enabled", "feature_prayer_notification_enabled").forEach { put(it, sp.getBoolean(it, true)) }
        }
    }
    var menit by remember { mutableIntStateOf(sp.getInt("prayer_notification_minutes_before", 10)) }
    var akanDimatikan by remember { mutableStateOf<String?>(null) }

    fun simpan(key: String, nyala: Boolean) {
        fitur[key] = nyala
        sp.edit { putBoolean(key, nyala) }
    }

    @Composable
    fun Fitur(key: String, teks: String) = BarisSakelar(LocaleManager.L(teks + "_title"), LocaleManager.L(teks + "_desc"), fitur[key] == true) {
        if (it) simpan(key, true) else akanDimatikan = key
    }

    akanDimatikan?.let { key ->
        DialogIzin(LocaleManager.L("promise_desc_type"), LocaleManager.L("password_dialog_desc"), LocaleManager.L("settings_turn_off"), onBatal = { akanDimatikan = null }) {
            simpan(key, false)
            akanDimatikan = null
        }
    }

    JudulBagian("settings_group_lock")
    Fitur("feature_deep_friction_enabled", "settings_deep_friction")

    JudulBagian("settings_group_prayer")
    Fitur("feature_sholat_lock_enabled", "settings_sholat_lock")
    Fitur("feature_prayer_notification_enabled", "settings_prayer_notif")
    AnimatedVisibility(fitur["feature_prayer_notification_enabled"] == true) {
        Column(Modifier.padding(horizontal = 20.dp)) {
            Text(LocaleManager.LF("settings_notif_before", menit), style = MaterialTheme.typography.bodyLarge)
            Slider(
                value = menit.toFloat(),
                onValueChange = {
                    menit = it.roundToInt()
                    sp.edit { putInt("prayer_notification_minutes_before", menit) }
                },
                valueRange = 5f..20f, steps = 2
            )
        }
    }

    JudulBagian("settings_group_display")
    BarisSakelar(LocaleManager.L("settings_dark_mode"), null, LocalIsDarkMode.current) { onToggleDarkMode() }
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
        Text(LocaleManager.L("settings_language"), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            listOf("id" to "Indonesia", "en" to "English").forEachIndexed { i, (kode, label) ->
                SegmentedButton(LocaleManager.getLanguage() == kode, { LocaleManager.setLanguage(kode) }, SegmentedButtonDefaults.itemShape(i, 2)) { Text(label) }
            }
        }
    }

    JudulBagian("settings_group_parent")
    Text(
        LocaleManager.L(if (sp.getString("user_role", "personal") == "parent") "settings_parent_on" else "settings_parent_off"),
        style = MaterialTheme.typography.bodyLarge, color = textSecC(), modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
    )
}

@Composable
private fun Tentang() {
    val context = LocalContext.current
    var buka by remember { mutableStateOf(false) }
    JudulBagian("settings_group_about")
    Baris(LocaleManager.L("about_fonts"), LocaleManager.L("about_fonts_desc"), { buka = true }) {}
    val sp = remember { context.getSharedPreferences("UNGKER_PREF", Context.MODE_PRIVATE) }
    val sampai = rememberJadwal().let { jadwalInternetSampai(sp) } // ikut diperbarui saat unduhan selesai
    Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
        Text(LocaleManager.L("about_prayer"), style = MaterialTheme.typography.titleMedium)
        Text(if (sampai != null) LocaleManager.LF("about_prayer_online", sampai) else LocaleManager.L("about_prayer_offline"), style = MaterialTheme.typography.bodyMedium, color = textSecC())
    }
    Text("UNGKER ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodyMedium, color = textSecC(), modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
    if (buka) {
        val isi = remember {
            listOf("Tanzil.txt", "Tajwid.txt", "ScheherazadeNew-OFL.txt", "Gabarito-OFL.txt").joinToString("\n\n") { context.assets.open("licenses/$it").bufferedReader().use { b -> b.readText() } }
        }
        AlertDialog(
            onDismissRequest = { buka = false },
            title = { LayarPenuh(); Text(LocaleManager.L("about_fonts")) },
            text = { Text(isi, style = MaterialTheme.typography.bodySmall, modifier = Modifier.verticalScroll(rememberScrollState())) },
            confirmButton = { TextButton(onClick = { buka = false }) { Text(LocaleManager.L("about_close")) } }
        )
    }
}

@Composable
private fun BarisSakelar(judul: String, keterangan: String?, nyala: Boolean, onUbah: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(nyala, role = Role.Switch, onValueChange = onUbah).heightIn(min = 64.dp).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(judul, style = MaterialTheme.typography.titleMedium)
            if (keterangan != null) Text(keterangan, style = MaterialTheme.typography.bodyMedium, color = textSecC())
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = nyala, onCheckedChange = null)
    }
}

/** Izin melonggarkan kunci: mode orang tua wajib password, mode pribadi mengetik janji. */
@Composable
fun DialogIzin(janji: String, password: String, aksi: String, onBatal: () -> Unit, onIzin: () -> Unit) {
    val context = LocalContext.current
    val sp = remember { context.getSharedPreferences("UNGKER_PREF", Context.MODE_PRIVATE) }
    val orangTua = remember { sp.getString("user_role", "personal") == "parent" }
    val kalimat = LocaleManager.L("profile_promise_confirm")
    var isi by remember { mutableStateOf("") }
    var salah by remember { mutableStateOf(false) }
    val fokus = remember { FocusRequester() }
    LaunchedEffect(Unit) { delay(300); fokus.requestFocus() }

    AlertDialog(
        onDismissRequest = onBatal,
        title = { LayarPenuh(); Text(LocaleManager.L(if (orangTua) "password_dialog_title" else "promise_dialog_title")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(if (orangTua) password else janji, style = MaterialTheme.typography.bodyLarge)
                if (!orangTua) Text(kalimat, style = MaterialTheme.typography.titleMedium, color = greenAccent(), modifier = Modifier.padding(top = 8.dp))
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = isi,
                    onValueChange = { isi = it; salah = false },
                    modifier = Modifier.fillMaxWidth().focusRequester(fokus),
                    placeholder = { Text(LocaleManager.L(if (orangTua) "password_placeholder" else "promise_placeholder")) },
                    singleLine = orangTua,
                    keyboardOptions = if (orangTua) KeyboardOptions(keyboardType = KeyboardType.Password) else KeyboardOptions.Default,
                    isError = salah,
                    supportingText = if (salah) ({ Text(LocaleManager.L("password_wrong")) }) else null,
                    shape = MaterialTheme.shapes.medium,
                    visualTransformation = if (orangTua) PasswordVisualTransformation() else VisualTransformation.None
                )
            }
        },
        confirmButton = {
            Button(
                enabled = if (orangTua) isi.isNotEmpty() else isi.trim().equals(kalimat, ignoreCase = true),
                onClick = { if (!orangTua || isi == sp.getString("parent_password", "")) onIzin() else salah = true }
            ) { Text(aksi) }
        },
        dismissButton = { TextButton(onClick = onBatal) { Text(LocaleManager.L("button_cancel")) } }
    )
}
