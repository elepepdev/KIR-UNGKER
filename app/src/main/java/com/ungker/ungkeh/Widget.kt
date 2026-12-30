package com.ungker.ungkeh

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private const val PERBARUI = "com.ungker.ungkeh.PERBARUI_WIDGET"

/** Kedua widget selalu digambar ulang bersama, karena batas waktunya sama. */
abstract class WidgetUngker : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = perbaruiWidget(context)

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) = perbaruiWidget(context)

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            PERBARUI, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED -> perbaruiWidget(context)
        }
    }
}

class WidgetSholat : WidgetUngker()
class WidgetStreak : WidgetUngker()

fun perbaruiWidget(context: Context) {
    val manager = AppWidgetManager.getInstance(context) ?: return // perangkat tanpa dukungan widget
    val sholat = manager.getAppWidgetIds(ComponentName(context, WidgetSholat::class.java))
    val streak = manager.getAppWidgetIds(ComponentName(context, WidgetStreak::class.java))
    if (sholat.isEmpty() && streak.isEmpty()) return

    val jadwal = jadwalSekarang(context)
    // Ukuran 0 berarti launcher tidak melaporkannya
    fun muat(id: Int, dp: Int) = manager.getAppWidgetOptions(id).getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT).let { it == 0 || it >= dp }
    for (id in sholat) manager.updateAppWidget(id, gambarSholat(context, jadwal, muat(id, 72)))
    for (id in streak) manager.updateAppWidget(id, gambarStreak(context, jadwal.langit.waktu, muat(id, 72)))
    jadwalkanBerikutnya(context, jadwal)
}

private fun detikMenuju(jadwal: Jadwal, nowSec: Double) = jadwal.menitLagi * 60 - (nowSec % 60).toLong()

private fun gambarSholat(context: Context, jadwal: Jadwal, denganJadwal: Boolean): RemoteViews {
    val langit = jadwal.langit
    val teks = langit.waktu.diAtasnya.toArgb()
    val tanah = langit.waktu.tanah.toArgb()
    val t = jadwal.waktu
    val jam = listOf(
        Triple(R.id.jam_subuh, Waktu.SUBUH, t.subuh), Triple(R.id.jam_dzuhur, Waktu.DZUHUR, t.dzuhur), Triple(R.id.jam_ashar, Waktu.ASHAR, t.ashar),
        Triple(R.id.jam_maghrib, Waktu.MAGHRIB, t.maghrib), Triple(R.id.jam_isya, Waktu.ISYA, t.isya),
    )
    val nama = LocaleManager.prayerLabel(langit.berikutnya.key)
    val pukul = jam.first { it.second == langit.berikutnya }.third
    return RemoteViews(context.packageName, R.layout.widget_sholat).apply {
        setInt(R.id.langit, "setColorFilter", langit.waktu.warna.toArgb())
        setInt(R.id.tanah, "setColorFilter", tanah)
        setImageViewResource(R.id.benda, if (langit.siang) R.drawable.widget_matahari else R.drawable.widget_bulan)
        // Kuning di atas langit Ashar tidak terlihat; transparan berarti warna aslinya
        setInt(R.id.benda, "setColorFilter", if (langit.waktu == Waktu.ASHAR) Color.WHITE else Color.TRANSPARENT)
        setTextViewText(R.id.nama, if (denganJadwal) nama else "$nama $pukul")
        setTextColor(R.id.nama, teks)
        setTextColor(R.id.hitung_mundur, teks)
        setChronometerCountDown(R.id.hitung_mundur, true)
        setChronometer(
            R.id.hitung_mundur,
            SystemClock.elapsedRealtime() + detikMenuju(jadwal, nowSec(context)) * 1000,
            LocaleManager.L("widget_countdown"), true,
        )
        setViewVisibility(R.id.jadwal, if (denganJadwal) View.VISIBLE else View.GONE)
        for ((id, w, j) in jam) {
            val dipilih = w == langit.berikutnya
            setTextViewText(id, j)
            setTextColor(id, if (dipilih) tanah else teks)
            setInt(id, "setBackgroundResource", if (!dipilih) 0 else if (teks == Color.WHITE) R.drawable.widget_pil_putih else R.drawable.widget_pil_tinta)
            setContentDescription(id, "${LocaleManager.prayerLabel(w.key)} $j")
        }
        setOnClickPendingIntent(android.R.id.background, bukaTab(context, TAB_HARI_INI))
    }
}

/** Tujuh hari terakhir, hari ini di ujung kanan. */
private val HARI = listOf(R.id.hari_6, R.id.hari_5, R.id.hari_4, R.id.hari_3, R.id.hari_2, R.id.hari_1, R.id.hari_0)

private fun gambarStreak(context: Context, waktu: Waktu, denganHari: Boolean): RemoteViews {
    val tanggal = tanggalBaca(context)
    val kini = Calendar.getInstance()
    val streak = hitungStreak(tanggal, kini)
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val dibaca = HARI.indices.map { i ->
        fmt.format((kini.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, i - HARI.lastIndex) }.time) in tanggal
    }
    val sudah = dibaca.last()
    // Isya berlanjut lewat tengah malam, saat harinya justru baru mulai
    val hampirPutus = !sudah && streak > 0 && kini.get(Calendar.HOUR_OF_DAY) >= 12 && (waktu == Waktu.MAGHRIB || waktu == Waktu.ISYA)
    val latar = if (sudah) Waktu.ASHAR else if (hampirPutus) Waktu.MAGHRIB else Waktu.ISYA
    val teks = latar.diAtasnya.toArgb()
    return RemoteViews(context.packageName, R.layout.widget_streak).apply {
        setInt(R.id.langit, "setColorFilter", latar.warna.toArgb())
        setInt(R.id.api, "setColorFilter", if (sudah) Waktu.MAGHRIB.warna.toArgb() else if (hampirPutus) Waktu.ASHAR.warna.toArgb() else teks)
        setInt(R.id.api, "setImageAlpha", if (sudah || hampirPutus) 255 else 130)
        setTextViewText(R.id.jumlah, if (streak == 1) LocaleManager.L("widget_streak_one") else LocaleManager.LF("widget_streak_days", streak))
        setTextViewText(R.id.pesan, LocaleManager.L(if (sudah) "widget_streak_done" else if (hampirPutus) "widget_streak_urgent" else if (streak > 0) "widget_streak_pending" else "widget_streak_start"))
        setTextColor(R.id.jumlah, teks)
        setTextColor(R.id.pesan, teks)
        setViewVisibility(R.id.hari, if (denganHari) View.VISIBLE else View.GONE)
        HARI.forEachIndexed { i, id ->
            setInt(id, "setColorFilter", teks)
            setInt(id, "setImageAlpha", if (dibaca[i]) 255 else 70)
        }
        setOnClickPendingIntent(android.R.id.background, bukaTab(context, TAB_QURAN))
    }
}

private fun nowSec(context: Context) =
    getNowSecInTz(context.getSharedPreferences("UNGKER_PREF", Context.MODE_PRIVATE).getInt("sholat_tz", 7))

private fun bukaTab(context: Context, tab: Int): PendingIntent = PendingIntent.getActivity(
    context, 700 + tab,
    Intent(context, MainActivity::class.java).putExtra("initial_tab", tab).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
)

/** Tampilan hanya berubah saat waktu sholat masuk, matahari terbit, atau hari berganti. */
private fun jadwalkanBerikutnya(context: Context, jadwal: Jadwal) {
    val nowSec = nowSec(context)
    val terbit = (jadwal.waktu.syuruqDecimal * 3600 - nowSec).mod(86400.0).toLong() + 60
    val kini = Calendar.getInstance()
    val tengahMalam = 86400L - kini.get(Calendar.HOUR_OF_DAY) * 3600 - kini.get(Calendar.MINUTE) * 60 - kini.get(Calendar.SECOND)
    val pada = System.currentTimeMillis() + (minOf(detikMenuju(jadwal, nowSec), terbit, tengahMalam) + 1) * 1000

    val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val pi = PendingIntent.getBroadcast(
        context, 0, Intent(context, WidgetSholat::class.java).setAction(PERBARUI),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    // RTC tanpa WAKEUP: selama layar mati tidak ada yang melihat, jadi HP tidak perlu dibangunkan
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarm.canScheduleExactAlarms()) alarm.setWindow(AlarmManager.RTC, pada, 600_000L, pi)
    else alarm.setExact(AlarmManager.RTC, pada, pi)
}
