package com.ungker.ungkeh

import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Build
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

data class AppUsageStat(val name: String, val packageName: String, val usageMs: Long)

/** Hitung usage time per package secara akurat dengan menyaring background-foreground processes */
fun calcUsageFromEvents(context: Context, start: Long, end: Long): Map<String, Long> {
    val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
    val result = mutableMapOf<String, Long>()
    
    try {
        val events = usm.queryEvents(start, end)
        val event = android.app.usage.UsageEvents.Event()
        
        val resumeMap = mutableMapOf<String, Long>()
        var lastEventTime = start

        // Kita melacak status interaktif sistem
        // Secara default kita asumsikan mulai dari status terakhir yang diketahui
        val pm = context.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
        var isScreenOn = pm.isInteractive

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val eventTime = event.timeStamp
            
            when (event.eventType) {
                // Event 1: Aplikasi benar-benar muncul di layar (UI Resumed)
                android.app.usage.UsageEvents.Event.ACTIVITY_RESUMED -> {
                    if (isScreenOn) {
                        resumeMap[event.packageName] = eventTime
                    }
                }
                
                // Event 2: Aplikasi ditutup atau pindah ke belakang
                android.app.usage.UsageEvents.Event.ACTIVITY_PAUSED -> {
                    val startTime = resumeMap.remove(event.packageName)
                    if (startTime != null && eventTime > startTime) {
                        val duration = eventTime - startTime
                        result[event.packageName] = (result[event.packageName] ?: 0L) + duration
                    }
                }

                // Event 15 & 16: Layar menyala/mati (Sangat krusial untuk akurasi Samsung)
                // SCREEN_INTERACTIVE = 15, SCREEN_NON_INTERACTIVE = 16
                15 -> { 
                    isScreenOn = true 
                    // Jika ada aplikasi yang 'tergantung' saat layar nyala, mulai hitung dari sini
                }
                16 -> { 
                    isScreenOn = false
                    // Jika layar mati, paksa tutup semua perhitungan durasi yang sedang berjalan
                    resumeMap.forEach { (pkg, startTime) ->
                        if (eventTime > startTime) {
                            result[pkg] = (result[pkg] ?: 0L) + (eventTime - startTime)
                        }
                    }
                    resumeMap.clear()
                }
            }
            lastEventTime = eventTime
        }
        
        // Tutup sesi yang masih terbuka di akhir periode
        if (isScreenOn) {
            resumeMap.forEach { (pkg, startTime) ->
                if (end > startTime) {
                    result[pkg] = (result[pkg] ?: 0L) + (end - startTime)
                }
            }
        }
    } catch (_: Exception) {}
    
    return result
}

fun isDistractingApp(context: Context, packageName: String): Boolean {
    val pm = context.packageManager
    val pkg = packageName.lowercase()
    
    // Daftar distraksi umum untuk statistik total
    val commonDistractions = listOf(
        "instagram", "tiktok", "youtube", "facebook", "twitter", "x.android", 
        "threads", "game", "mobile.legends", "whatsapp", "netflix", "disney", "primevideo"
    )
    
    if (commonDistractions.any { pkg.contains(it) }) return true
    
    return try {
        val info = pm.getApplicationInfo(packageName, 0)
        (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && 
                (info.category == ApplicationInfo.CATEGORY_SOCIAL || 
                 info.category == ApplicationInfo.CATEGORY_GAME ||
                 info.category == ApplicationInfo.CATEGORY_VIDEO))
    } catch (_: Exception) { false }
}

/** Pemakaian semua aplikasi sejak tengah malam, per paket. */
fun pemakaianHariIni(context: Context): Map<String, Long> {
    val cal = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }
    return calcUsageFromEvents(context, cal.timeInMillis, System.currentTimeMillis())
}

/** Ambil total distraction time hari ini dalam ms */
fun getDistractionTodayMs(context: Context): Long =
    pemakaianHariIni(context).entries.filter { isDistractingApp(context, it.key) }.sumOf { it.value }

/** Ambil total distraction time 7 hari terakhir (index 0 = hari ini) */
fun getWeeklyDistractionMs(context: Context): LongArray {
    val result = LongArray(7)
    val dayMs = 86_400_000L
    val now = System.currentTimeMillis()
    // Midnight hari ini
    val todayMidnight = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    for (dayOffset in 0..6) {
        val start = todayMidnight - dayOffset * dayMs
        val end   = if (dayOffset == 0) now else start + dayMs
        val usageMap = calcUsageFromEvents(context, start, end)
        result[dayOffset] = usageMap.entries.filter { isDistractingApp(context, it.key) }.sumOf { it.value }
    }
    return result
}

/** Top 3 app distraction hari ini */
fun getTopDistractingApps(context: Context, usageMap: Map<String, Long>): List<AppUsageStat> {
    val pm  = context.packageManager
    return usageMap.entries
        .filter { it.value > 0 && isDistractingApp(context, it.key) }
        .mapNotNull { (pkg, ms) ->
            try { AppUsageStat(pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString(), pkg, ms) }
            catch (_: Exception) { null }
        }
        .sortedByDescending { it.usageMs }
        .take(3)
}

fun Long.toHhMm(): String {
    val h = TimeUnit.MILLISECONDS.toHours(this)
    val m = TimeUnit.MILLISECONDS.toMinutes(this) % 60
    return when {
        h == 0L -> LocaleManager.LF("time_minutes", m)
        m == 0L -> LocaleManager.LF("time_hours", h)
        else -> LocaleManager.LF("time_hours_minutes", h, m)
    }
}

/** Hari (yyyy-MM-dd) dengan sesi 'read' dari Mushaf atau 'voice' dari LockActivity. */
fun tanggalBaca(context: Context): Set<String> {
    val sp       = context.getSharedPreferences("UNGKER_PREF", Context.MODE_PRIVATE)
    val sessions = sp.getStringSet("reading_sessions", emptySet()) ?: emptySet()
    val fmtNew   = SimpleDateFormat("yyyyMMdd", Locale.getDefault())   // format baru
    val fmtOld   = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) // format lama

    // Ambil tanggal unik dari sesi pembacaan (baik read maupun voice)
    // Format baru : "yyyyMMdd_HH_read"   → parts[0] length=8 → parse sebagai yyyyMMdd
    // Format lama : "yyyy-MM-dd_HH_read" → split("_") → ["yyyy","MM","dd","HH","read"] → gabung [0..2]
    return sessions
        .filter { it.endsWith("_read") || it.endsWith("_voice") }
        .mapNotNull { session ->
            val parts = session.split("_")
            when {
                parts.size == 3 && parts[0].length == 10 -> parts[0] // LockActivity: yyyy-MM-dd_HH_voice
                parts.size >= 3 && parts[0].length == 8 -> {
                    // Format baru: yyyyMMdd_HH_type
                    try { fmtOld.format(fmtNew.parse(parts[0])!!) } catch (_: Exception) { null }
                }
                parts.size >= 5 -> {
                    // Format lama: yyyy-MM-dd_HH_type → parts[0]="yyyy", [1]="MM", [2]="dd"
                    "${parts[0]}-${parts[1]}-${parts[2]}"
                }
                else -> null
            }
        }
        .toSet()
}

fun getReadingStreak(context: Context): Int = hitungStreak(tanggalBaca(context), Calendar.getInstance())

/** Hari berturut-turut sampai [hariIni]; hari ini yang belum dibaca tidak memutus streak. */
fun hitungStreak(readDates: Set<String>, hariIni: Calendar): Int {
    val fmtOld = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    var streak = 0
    val cal = hariIni.clone() as Calendar

    // Cek mulai dari hari ini mundur ke belakang
    for (offset in 0..365) {
        val dateStr = fmtOld.format(cal.time)
        if (dateStr in readDates) {
            streak++
            cal.add(Calendar.DAY_OF_YEAR, -1)
        } else {
            // Jika hari ini belum baca, jangan langsung putus streak-nya, cek hari kemarin
            if (offset == 0) {
                cal.add(Calendar.DAY_OF_YEAR, -1)
                continue
            }
            break
        }
    }
    return streak
}

/**
 * Hitung streak detox medsos berturut-turut (hari).
 * Nilainya dihitung oleh checkAndUpdateBadges() dan disimpan di SharedPrefs.
 */
fun getDetoxStreak(context: Context): Int {
    val sp = context.getSharedPreferences("UNGKER_PREF", Context.MODE_PRIVATE)
    return sp.getInt("no_brainwash_streak", 0)
}

// ─── Tampilan statistik di tab Layar ─────────────────────────────────────────

data class Pemakaian(
    val perPaket: Map<String, Long>,
    /** Indeks 0 = hari ini. */
    val mingguan: LongArray,
    val teratas: List<AppUsageStat>,
    val fokusMs: Long,
    val ayat: Int,
    val streakDetoks: Int,
)

fun muatPemakaian(context: Context): Pemakaian {
    val sp = context.getSharedPreferences("UNGKER_PREF", Context.MODE_PRIVATE)
    val hariIni = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    val perPaket = pemakaianHariIni(context)
    return Pemakaian(
        perPaket = perPaket,
        mingguan = getWeeklyDistractionMs(context),
        teratas = getTopDistractingApps(context, perPaket),
        fokusMs = if (sp.getString("last_focus_date", "") == hariIni) sp.getLong("focus_time_today_ms", 0L) else 0L,
        ayat = if (sp.getString("last_verse_date", "") == hariIni) sp.getInt("daily_verses", 0) else 0,
        streakDetoks = getDetoxStreak(context),
    )
}

private val TINGGI_BATANG = 120.dp

@Composable
fun RingkasanPemakaian(p: Pemakaian?, batasMs: Long) {
    Ganti(p) {
        // Setinggi grafik, supaya daftar aplikasi di bawahnya tidak melompat
        if (it == null) Box(Modifier.fillMaxWidth().height(320.dp), Alignment.Center) { CircularProgressIndicator() }
        else Column { IsiRingkasan(it, batasMs) }
    }
}

@Composable
private fun IsiRingkasan(p: Pemakaian, batasMs: Long) {
    // Menit bulat, supaya terpakai + sisa = batas dan warna batang sejalan dengan teksnya
    val mingguan = p.mingguan.map { it / 60_000 * 60_000 }
    val hariIni = mingguan[0]
    val lewat = hariIni > batasMs
    Text(hariIni.toHhMm(), style = MaterialTheme.typography.displayMedium)
    Text(
        if (lewat) LocaleManager.LF("screen_over_limit", (hariIni - batasMs).toHhMm(), batasMs.toHhMm())
        else LocaleManager.LF("screen_of_limit", batasMs.toHhMm(), (batasMs - hariIni).toHhMm()),
        style = MaterialTheme.typography.bodyLarge,
        color = if (lewat) MaterialTheme.colorScheme.error else textSecC()
    )
    Spacer(Modifier.height(24.dp))
    GrafikMingguan(mingguan, batasMs)
    Spacer(Modifier.height(12.dp))
    Text(LocaleManager.LF("screen_chart_desc", batasMs.toHhMm()), style = MaterialTheme.typography.bodyMedium, color = textSecC())
}

@Composable
private fun GrafikMingguan(mingguan: List<Long>, batasMs: Long) {
    val skala = maxOf(mingguan.max(), batasMs, 1L).toFloat()
    val garis = textMutC()
    val tumbuh = remember { Animatable(0f) }
    LaunchedEffect(Unit) { tumbuh.animateTo(1f, tween(500)) }
    val hari = listOf("stat_day_sun", "stat_day_mon", "stat_day_tue", "stat_day_wed", "stat_day_thu", "stat_day_fri", "stat_day_sat")
    val nama = (0..6).map { lalu ->
        val c = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -lalu) }
        LocaleManager.L(hari[c.get(Calendar.DAY_OF_WEEK) - 1])
    }
    Row(
        Modifier.fillMaxWidth().heightIn(min = TINGGI_BATANG + 24.dp).drawBehind {
            val y = size.height - TINGGI_BATANG.toPx() * (batasMs / skala)
            drawLine(garis, Offset(0f, y), Offset(size.width, y), 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())))
        },
        verticalAlignment = Alignment.Bottom
    ) {
        for (lalu in 6 downTo 0) {
            val ms = mingguan[lalu]
            Column(
                Modifier.weight(1f).clearAndSetSemantics { contentDescription = "${nama[lalu]}, ${ms.toHhMm()}" },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Latar halaman supaya garis batas tidak mencoret angkanya
                Text(ms.toHhMm(), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, color = if (lalu == 0) textPrimC() else textSecC(), modifier = Modifier.background(pageBg()))
                Spacer(Modifier.height(4.dp))
                Box(
                    Modifier.width(28.dp).height(maxOf(TINGGI_BATANG * (ms / skala) * tumbuh.value, 2.dp))
                        .alpha(if (lalu == 0) 1f else 0.55f)
                        .background(if (ms > batasMs) MaterialTheme.colorScheme.error else greenAccent(), RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                )
            }
        }
    }
    Row(Modifier.fillMaxWidth().padding(top = 6.dp).clearAndSetSemantics { }) {
        for (lalu in 6 downTo 0) {
            Text(nama[lalu], softWrap = false, overflow = TextOverflow.Visible, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, color = if (lalu == 0) textPrimC() else textSecC(), modifier = Modifier.weight(1f))
        }
    }
}

@Composable
fun RincianPemakaian(p: Pemakaian, batasMs: Long) {
    Text(LocaleManager.L("screen_details"), style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
    Spacer(Modifier.height(8.dp))
    BarisAngka(LocaleManager.L("stat_total_verses"), "${p.ayat}")
    BarisAngka(LocaleManager.L("stat_focus_time"), p.fokusMs.toHhMm())
    BarisAngka(LocaleManager.LF("screen_days_under", batasMs.toHhMm()), "${p.streakDetoks}")

    Spacer(Modifier.height(20.dp))
    Text(LocaleManager.L("stat_screen_time_highest"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
    if (p.teratas.isEmpty()) {
        Text(LocaleManager.L("stat_no_data"), style = MaterialTheme.typography.bodyMedium, color = textSecC(), modifier = Modifier.padding(top = 4.dp))
    }
    p.teratas.forEach { BarisAngka(it.name, it.usageMs.toHhMm()) }

    val juz = TimeUnit.MILLISECONDS.toMinutes(p.mingguan[0]) / 35
    if (juz > 0) {
        Spacer(Modifier.height(12.dp))
        Text(LocaleManager.LF("screen_juz", p.mingguan[0].toHhMm(), juz), style = MaterialTheme.typography.bodyLarge, color = greenAccent())
    }
}

@Composable
private fun BarisAngka(label: String, nilai: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp).semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(12.dp))
        Text(nilai, style = MaterialTheme.typography.titleMedium)
    }
}
