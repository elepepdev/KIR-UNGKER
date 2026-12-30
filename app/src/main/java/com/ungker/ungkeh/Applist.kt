package com.ungker.ungkeh

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class AppInfo(
    val name: String,
    val packageName: String,
    val category: String
)

private val iconCache = java.util.concurrent.ConcurrentHashMap<String, ImageBitmap>()

/** Aplikasi yang layak dikunci (medsos, game, video) ditambah yang sudah terkunci, supaya selalu bisa dibuka lagi. */
fun muatAplikasi(context: Context, terkunci: Set<String>): List<AppInfo> {
    val pm = context.packageManager
    val mainIntent = Intent(Intent.ACTION_MAIN, null).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
    val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0))
    } else {
        pm.queryIntentActivities(mainIntent, 0)
    }
    return resolveInfos.mapNotNull { resolveInfo ->
        val app = resolveInfo.activityInfo.applicationInfo
        val paket = app.packageName.lowercase()
        val kategori = when (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) app.category else -1) {
            ApplicationInfo.CATEGORY_SOCIAL -> "category_social"
            ApplicationInfo.CATEGORY_GAME -> "category_game"
            ApplicationInfo.CATEGORY_VIDEO -> "category_entertainment"
            else -> when {
                listOf("game", "mobile.legends", "pubg", "freefire").any { it in paket } -> "category_game"
                listOf("instagram", "tiktok", "facebook", "twitter", "whatsapp", "telegram", "discord", "snapchat", "linkedin").any { it in paket } -> "category_social"
                "youtube" in paket -> "category_entertainment"
                app.packageName in terkunci -> "category_others"
                else -> return@mapNotNull null
            }
        }
        AppInfo(resolveInfo.loadLabel(pm).toString(), app.packageName, LocaleManager.L(kategori))
    }.distinctBy { it.packageName }.sortedBy { it.name.lowercase() }
}

/** Tab Layar: pemakaian, lalu daftar aplikasi. [keDaftar] langsung menggulir ke daftar, [sorotPaket] ke satu aplikasi. */
@Composable
fun LayarScreen(keDaftar: Boolean, sorotPaket: String?) {
    val context = LocalContext.current
    val sp = remember { context.getSharedPreferences("UNGKER_PREF", Context.MODE_PRIVATE) }
    val batasMs = remember { sp.getLong("social_media_limit_minutes", 60L) * 60_000L }
    var terkunci by remember { mutableStateOf(sp.getStringSet("blocked_apps", emptySet())!!.toSet()) }
    var aplikasi by remember { mutableStateOf<List<AppInfo>?>(null) }
    var pemakaian by remember { mutableStateOf<Pemakaian?>(null) }
    var cari by remember { mutableStateOf("") }
    var akanDibuka by remember { mutableStateOf<List<AppInfo>>(emptyList()) }
    val gulir = rememberLazyListState()

    fun simpan(baru: Set<String>) {
        terkunci = baru
        sp.edit { putStringSet("blocked_apps", baru) }
    }

    LaunchedEffect(Unit) { aplikasi = withContext(Dispatchers.IO) { muatAplikasi(context, terkunci) } }
    LaunchedEffect(Unit) { pemakaian = withContext(Dispatchers.IO) { muatPemakaian(context) } }

    if (akanDibuka.isNotEmpty()) {
        DialogBukaKunci(akanDibuka, onBatal = { akanDibuka = emptyList() }) {
            simpan(terkunci - akanDibuka.map { it.packageName }.toSet())
            akanDibuka = emptyList()
        }
    }

    val tampil = aplikasi.orEmpty().filter { it.name.contains(cari.trim(), ignoreCase = true) }
    val (dikunci, bebas) = tampil.partition { it.packageName in terkunci }

    // Urutan item: ringkasan, pencarian, judul terkunci, isinya, judul lainnya, isinya
    LaunchedEffect(aplikasi != null, keDaftar, sorotPaket) {
        if (aplikasi == null || !keDaftar && sorotPaket == null) return@LaunchedEffect
        val diKunci = dikunci.indexOfFirst { it.packageName == sorotPaket }
        val diBebas = bebas.indexOfFirst { it.packageName == sorotPaket }
        gulir.animateScrollToItem(
            when {
                diKunci >= 0 -> 3 + diKunci
                diBebas >= 0 -> 4 + dikunci.size + diBebas
                else -> 1
            }
        )
    }

    LazyColumn(Modifier.fillMaxSize().imePadding(), state = gulir, contentPadding = PaddingValues(vertical = 20.dp)) {
        item(key = "ringkasan") {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Text(LocaleManager.L("screen_title"), style = MaterialTheme.typography.headlineLarge, modifier = Modifier.semantics { heading() })
                Spacer(Modifier.height(12.dp))
                RingkasanPemakaian(pemakaian, batasMs)
                Spacer(Modifier.height(24.dp))
            }
        }
        item(key = "cari") {
            OutlinedTextField(
                value = cari,
                onValueChange = { cari = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                placeholder = { Text(LocaleManager.L("app_search_placeholder")) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = MaterialTheme.shapes.medium
            )
        }
        if (aplikasi == null) return@LazyColumn
        item(key = "terkunci") {
            Row(Modifier.animateItem().fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 20.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    AngkaHidup(LocaleManager.LF("screen_locked", dikunci.size), MaterialTheme.typography.titleLarge, Modifier.semantics { heading() })
                    Text(
                        if (terkunci.isEmpty()) LocaleManager.L("screen_none_locked")
                        else LocaleManager.LF("screen_locked_used", pemakaian?.perPaket.orEmpty().filterKeys { it in terkunci }.values.sum().toHhMm()),
                        style = MaterialTheme.typography.bodyMedium, color = textSecC()
                    )
                }
                if (tampil.isNotEmpty()) {
                    TextButton(onClick = { if (bebas.isEmpty()) akanDibuka = dikunci else simpan(terkunci + bebas.map { it.packageName }) }) {
                        Ganti(bebas.isEmpty()) { Text(LocaleManager.L(if (it) "screen_unlock_all" else "screen_lock_all")) }
                    }
                }
            }
        }
        items(dikunci, key = { it.packageName }) { app ->
            BarisAplikasi(app, true, pemakaian?.perPaket?.get(app.packageName), app.packageName == sorotPaket, Modifier.animateItem()) { akanDibuka = listOf(app) }
        }
        if (bebas.isNotEmpty()) item(key = "bebas") {
            Text(
                LocaleManager.LF("screen_unlocked", bebas.size), style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.animateItem().padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 4.dp).semantics { heading() }
            )
        }
        items(bebas, key = { it.packageName }) { app ->
            BarisAplikasi(app, false, pemakaian?.perPaket?.get(app.packageName), app.packageName == sorotPaket, Modifier.animateItem()) { simpan(terkunci + app.packageName) }
        }
        if (tampil.isEmpty() && cari.isNotBlank()) item(key = "kosong") {
            Text(LocaleManager.LF("screen_no_match", cari.trim()), style = MaterialTheme.typography.bodyLarge, color = textSecC(), modifier = Modifier.animateItem().padding(20.dp))
        }
        pemakaian?.takeIf { cari.isBlank() }?.let { p ->
            item(key = "rincian") {
                Column(Modifier.animateItem().padding(horizontal = 20.dp)) {
                    HorizontalDivider(Modifier.padding(vertical = 24.dp), color = dividerC())
                    RincianPemakaian(p, batasMs)
                }
            }
        }
    }
}

@Composable
fun BarisAplikasi(app: AppInfo, terkunci: Boolean, dipakaiMs: Long?, sorot: Boolean, modifier: Modifier, tepi: Dp = 20.dp, onUbah: () -> Unit) {
    val context = LocalContext.current
    val ikon by produceState(iconCache[app.packageName], app.packageName) {
        if (value == null) value = withContext(Dispatchers.IO) {
            runCatching { context.packageManager.getApplicationIcon(app.packageName).toBitmap(96, 96).asImageBitmap() }
                .getOrNull()?.also { iconCache[app.packageName] = it }
        }
    }
    val muncul by animateFloatAsState(if (ikon != null) 1f else 0f, label = "ikon")
    val latar by animateColorAsState(if (sorot) cardAltBg() else cardAltBg().copy(alpha = 0f), label = "sorot")
    Row(
        modifier.fillMaxWidth()
            .background(Brush.verticalGradient(0f to latar.copy(alpha = 0f), 0.25f to latar, 0.75f to latar, 1f to latar.copy(alpha = 0f)))
            .toggleable(terkunci, role = Role.Switch) { onUbah() }
            .heightIn(min = 64.dp).padding(horizontal = tepi, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(40.dp)) { ikon?.let { Image(it, contentDescription = null, Modifier.fillMaxSize(), alpha = muncul) } }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(app.name, style = MaterialTheme.typography.titleMedium)
            Text(
                if (dipakaiMs != null && dipakaiMs >= 60_000) LocaleManager.LF("screen_used_today", app.category, dipakaiMs.toHhMm()) else app.category,
                style = MaterialTheme.typography.bodyMedium, color = textSecC()
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = terkunci, onCheckedChange = null)
    }
}

/** Membuka kunci sengaja dibuat tiga langkah: dua konfirmasi, lalu janji atau password orang tua. */
@Composable
private fun DialogBukaKunci(aplikasi: List<AppInfo>, onBatal: () -> Unit, onBuka: () -> Unit) {
    var langkah by remember { mutableIntStateOf(1) }
    if (langkah == 3) {
        DialogIzin(LocaleManager.L("promise_dialog_desc"), LocaleManager.L("parent_confirm_desc"), LocaleManager.L("parent_unlock_button"), onBatal, onBuka)
        return
    }
    AlertDialog(
        onDismissRequest = onBatal,
        title = { LayarPenuh(); Text(if (aplikasi.size > 1) LocaleManager.LF("screen_unlock_many", aplikasi.size) else LocaleManager.LF("screen_unlock_one", aplikasi[0].name)) },
        text = { Ganti(langkah) { Text(LocaleManager.L(if (it == 1) "confirm_unblock" else "confirm_warning"), style = MaterialTheme.typography.bodyLarge) } },
        confirmButton = { TextButton(onClick = { langkah++ }) { Ganti(langkah) { Text(LocaleManager.L(if (it == 1) "confirm_yes" else "confirm_still")) } } },
        dismissButton = { Button(onClick = onBatal) { Text(LocaleManager.L("screen_keep_locked")) } }
    )
}
