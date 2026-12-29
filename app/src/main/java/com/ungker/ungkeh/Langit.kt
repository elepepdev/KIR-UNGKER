package com.ungker.ungkeh

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

private const val SEHARI = 86400.0

/** [key] cocok dengan `LocaleManager.prayerLabel`; [aksenGelap] dipakai untuk teks/ikon di mode gelap. */
enum class Waktu(val key: String, val warna: Color, val aksenGelap: Color, val diAtasnya: Color = Color.White) {
    SUBUH("Subuh", Color(0xFF3F51B5), Color(0xFF93A1F5)),
    DZUHUR("Dzuhur", Color(0xFF0A6FB8), Color(0xFF5FB3F0)),
    ASHAR("Ashar", Color(0xFFF4B223), Color(0xFFF4B223), Color(0xFF17213A)),
    MAGHRIB("Maghrib", Color(0xFFCF3A5B), Color(0xFFF2798F)),
    ISYA("Isya", Color(0xFF4B2A7D), Color(0xFFB79BF0)),
}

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

/** Bidang langit: ciri khas UNGKER. Warna solid; matahari/bulan berada di posisi waktu sebenarnya. */
@Composable
fun BidangLangit(langit: Langit, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val latar = langit.waktu.warna
    val benda = if (langit.waktu == Waktu.ASHAR) Color.White else Color(0xFFFFE08A)
    Box(modifier.background(latar).clipToBounds()) {
        Canvas(Modifier.matchParentSize()) {
            val r = 26.dp.toPx()
            val p = langit.posisi
            // Parabola: terbit di kiri bawah, puncak di tengah, terbenam di kanan bawah
            val pusat = Offset(size.width * (0.1f + 0.8f * p), size.height * (0.85f - 0.6f * 4 * p * (1 - p)))
            for (i in 3 downTo 1) drawCircle(Color.White.copy(alpha = 0.09f), r * (1f + 1.3f * i), pusat)
            if (langit.siang) {
                drawCircle(benda, r, pusat)
            } else {
                val penuh = Path().apply { addOval(Rect(pusat, r)) }
                val potong = Path().apply { addOval(Rect(pusat + Offset(r * 0.5f, -r * 0.3f), r * 0.85f)) }
                drawPath(Path.combine(PathOperation.Difference, penuh, potong), benda)
            }
        }
        CompositionLocalProvider(LocalContentColor provides langit.waktu.diAtasnya) { content() }
    }
}

@Composable
private fun ContohLangit(dark: Boolean) = UngkerTheme(dark) {
    Column(Modifier.background(pageBg())) {
        val t = hitungWaktuSholat(2026, 12, 29, -6.2088, 106.8456, 7)
        listOf(5.0, 9.0, 16.5, 18.6, 23.0).forEach { jam ->
            val l = hitungLangit(t, jam * 3600)
            BidangLangit(l, Modifier.fillMaxWidth().height(112.dp)) {
                Column(Modifier.align(Alignment.CenterStart).padding(20.dp)) {
                    Text(LocaleManager.prayerLabel(l.berikutnya.key), style = MaterialTheme.typography.titleMedium)
                    Text("%02d.%02d".format((l.detikMenujuBerikutnya / 3600).toInt(), (l.detikMenujuBerikutnya / 60 % 60).toInt()), style = MaterialTheme.typography.displayMedium)
                }
            }
        }
        Text(
            "إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ اهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ",
            Modifier.fillMaxWidth().padding(20.dp),
            color = textPrimC(), style = AyatStyle, textAlign = TextAlign.Right,
        )
    }
}

@Preview @Composable private fun LangitTerang() = ContohLangit(false)
@Preview @Composable private fun LangitGelap() = ContohLangit(true)
