package com.ungker.ungkeh

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import java.util.Calendar
import kotlin.math.roundToInt

private const val SEHARI = 86400.0

/** [key] cocok dengan `LocaleManager.prayerLabel`; [aksenGelap] dipakai untuk teks/ikon di mode gelap. */
enum class Waktu(val key: String, val warna: Color, val aksenGelap: Color, val diAtasnya: Color = Color.White) {
    SUBUH("Subuh", Color(0xFF3F51B5), Color(0xFF93A1F5)),
    DZUHUR("Dzuhur", Color(0xFF0A6FB8), Color(0xFF5FB3F0)),
    ASHAR("Ashar", Color(0xFFF4B223), Color(0xFFF4B223), Color(0xFF17213A)),
    MAGHRIB("Maghrib", Color(0xFFCF3A5B), Color(0xFFF2798F)),
    ISYA("Isya", Color(0xFF4B2A7D), Color(0xFFB79BF0));

    /** Bagian di bawah horizon: warna yang sama, sedikit lebih gelap. */
    val tanah = lerp(warna, Color.Black, 0.15f)
}

/** Pergantian waktu sholat memudar pelan; Compose otomatis melewatinya bila animasi sistem dimatikan. */
@Composable
fun halus(warna: Color) = animateColorAsState(warna, tween(1500), label = "waktu").value

@Composable
fun warnaWaktu(w: Waktu) = campurTema(w.warna, w.aksenGelap)

data class Langit(
    val waktu: Waktu,
    val berikutnya: Waktu,
    val detikMenujuBerikutnya: Double,
    val siang: Boolean,
    /** 0 = terbit, 1 = terbenam; matahari di siang hari, bulan di malam hari. */
    val posisi: Float,
)

private fun jarak(dari: Double, ke: Double) = (ke - dari).mod(SEHARI)

/** Semua selisih dihitung melingkar 24 jam, karena Isya bisa jatuh lewat tengah malam. */
fun hitungLangit(t: PrayerTimes, nowSec: Double): Langit {
    val mulai = listOf(
        Waktu.SUBUH to t.subuhSec, Waktu.DZUHUR to t.dzuhurSec, Waktu.ASHAR to t.asharSec,
        Waktu.MAGHRIB to t.maghribSec, Waktu.ISYA to t.isyaSec,
    )
    val terbit = t.syuruqDecimal * 3600
    val terbenam = t.maghribDecimal * 3600
    val siang = jarak(terbit, nowSec) < jarak(terbit, terbenam)
    val berjalan = mulai.minBy { jarak(it.second, nowSec) }.first
    // Tepat di waktu masuk, "berikutnya" adalah sholat sesudahnya, bukan yang baru masuk
    val berikutnya = mulai.minBy { jarak(nowSec, it.second).let { d -> if (d == 0.0) SEHARI else d } }
    return Langit(
        // Waktu Subuh habis saat matahari terbit; langitnya sudah biru
        waktu = if (berjalan == Waktu.SUBUH && siang) Waktu.DZUHUR else berjalan,
        berikutnya = berikutnya.first,
        detikMenujuBerikutnya = jarak(nowSec, berikutnya.second),
        siang = siang,
        posisi = (if (siang) jarak(terbit, nowSec) / jarak(terbit, terbenam)
                  else jarak(terbenam, nowSec) / jarak(terbenam, terbit)).toFloat(),
    )
}

data class Jadwal(val waktu: PrayerTimes, val langit: Langit, val menitLagi: Int, val kota: String)

/**
 * Jadwal tampil dalam menit bulat, jadi "sekarang" diambil di tengah menitnya:
 * pukul 15:24 Ashar 15:24 sudah masuk, dan sisa menit sama dengan selisih jam yang tertulis.
 */
fun jadwalPada(t: PrayerTimes, nowSec: Double, kota: String): Jadwal {
    val langit = hitungLangit(t, nowSec - nowSec % 60 + 30)
    val menit = ((langit.detikMenujuBerikutnya + 30) / 60).roundToInt().coerceAtLeast(1)
    return Jadwal(t, langit, menit, kota)
}

/** Jadwal untuk lokasi tersimpan, pada saat ini. */
fun jadwalSekarang(context: Context): Jadwal {
    val sp = context.getSharedPreferences("UNGKER_PREF", Context.MODE_PRIVATE)
    val cal = Calendar.getInstance()
    val tz = sp.getInt("sholat_tz", 7)
    val t = hitungWaktuSholat(
        cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH),
        sp.getFloat("sholat_lat", -6.2088f).toDouble(), sp.getFloat("sholat_lng", 106.8456f).toDouble(), tz,
    )
    return jadwalPada(t, getNowSecInTz(tz), sp.getString("sholat_city_name", null) ?: "Jakarta")
}

/** Jadwal yang diperbarui tiap ganti menit dan saat lokasi berubah. */
@Composable
fun rememberJadwal(): Jadwal {
    val context = LocalContext.current
    val sp = context.getSharedPreferences("UNGKER_PREF", Context.MODE_PRIVATE)
    fun hitung() = jadwalSekarang(context)
    var jadwal by remember { mutableStateOf(hitung()) }
    DisposableEffect(sp) {
        val pendengar = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key?.startsWith("sholat_") == true) jadwal = hitung()
        }
        sp.registerOnSharedPreferenceChangeListener(pendengar)
        onDispose { sp.unregisterOnSharedPreferenceChangeListener(pendengar) }
    }
    LaunchedEffect(sp) {
        while (true) {
            jadwal = hitung()
            delay(60_000 - System.currentTimeMillis() % 60_000)
        }
    }
    return jadwal
}

/** Bidang langit: ciri khas UNGKER. Warna solid; tepi bawahnya adalah horizon tempat matahari/bulan terbit dan terbenam. */
@Composable
fun BidangLangit(langit: Langit, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val latar = halus(langit.waktu.warna)
    val benda = if (langit.waktu == Waktu.ASHAR) Color.White else Color(0xFFFFE08A)
    Box(modifier.background(latar).clipToBounds()) {
        Canvas(Modifier.matchParentSize()) {
            val r = 26.dp.toPx()
            if (size.height < 4 * r) return@Canvas // terlalu pendek (keyboard terbuka): benda langit akan menutupi jam
            val p = langit.posisi
            // Parabola: terbit di kiri, puncak di tengah, terbenam di kanan
            val pusat = Offset(size.width * (0.12f + 0.76f * p), size.height * (1f - 0.55f * 4 * p * (1 - p)))
            for (i in 2 downTo 1) drawCircle(Color.White.copy(alpha = 0.1f), r * (1f + 1.2f * i), pusat)
            if (langit.siang) {
                drawCircle(benda, r, pusat)
            } else {
                val penuh = Path().apply { addOval(Rect(pusat, r)) }
                val potong = Path().apply { addOval(Rect(pusat + Offset(r * 0.5f, -r * 0.3f), r * 0.85f)) }
                drawPath(Path.combine(PathOperation.Difference, penuh, potong), benda)
            }
        }
        CompositionLocalProvider(LocalContentColor provides halus(langit.waktu.diAtasnya)) { content() }
    }
}
