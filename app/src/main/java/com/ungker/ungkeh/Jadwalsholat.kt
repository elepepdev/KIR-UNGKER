package com.ungker.ungkeh

import android.content.Context
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.core.content.edit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

private const val KUNCI_UNDUHAN = "sholat_unduhan"
private const val HARI_DISIMPAN = 7
private const val JEDA_COBA_LAGI = 10 * 60_000L

/** Aturan sudut suatu lembaga; [isyaMenit] > 0 berarti Isya sekian menit setelah Maghrib (Makkah). [koreksi] dalam menit. */
data class Cara(val subuh: Double, val isya: Double, val isyaMenit: Int = 0, val koreksi: Int = 0) {
    companion object {
        /** Tanpa koreksi 3 menit, hasil hitungan dan AlAdhan lebih awal dari jadwal resmi Kemenag (dicek di 5 kota, Medan-Jayapura). */
        val KEMENAG = Cara(20.0, 18.0, koreksi = 3)
        val LIGA_MUSLIM_DUNIA = Cara(18.0, 17.0)
    }
}

/** Jadwal AlAdhan yang tersimpan; tiap hari berisi menit Subuh, terbit, Dzuhur, Ashar, Maghrib, Isya. */
private class Unduhan(val teks: String) {
    private val isi = JSONObject(teks)
    val lat = isi.getDouble("lat")
    val lng = isi.getDouble("lng")
    val zona: TimeZone = TimeZone.getTimeZone(isi.getString("zona"))
    val cara = isi.getJSONArray("cara").let { Cara(it.getDouble(0), it.getDouble(1), it.getInt(2), it.getInt(3)) }
    val hari: Map<String, List<Int>> = isi.getJSONObject("hari").let { h ->
        h.keys().asSequence().associateWith { k -> h.getJSONArray(k).let { a -> List(a.length(), a::getInt) } }
    }
}

@Volatile private var terbaca: Unduhan? = null // dipanggil tiap detik oleh layar kunci

/** Null bila belum ada, atau bila lokasinya sudah berpindah lebih dari sekitar 10 km. */
private fun unduhan(sp: SharedPreferences): Unduhan? {
    val teks = sp.getString(KUNCI_UNDUHAN, null) ?: return null
    val u = terbaca?.takeIf { it.teks == teks } ?: runCatching { Unduhan(teks) }.getOrNull()?.also { terbaca = it }
    return u?.takeIf { abs(it.lat - sp.lat()) < 0.1 && abs(it.lng - sp.lng()) < 0.1 }
}

private fun SharedPreferences.lat() = getFloat("sholat_lat", -6.2088f).toDouble()
private fun SharedPreferences.lng() = getFloat("sholat_lng", 106.8456f).toDouble()

/** Zona dari internet mengikuti koordinat, jadi didahulukan. Pengguna versi lama hanya punya offset jam bulat. */
fun zonaSholat(sp: SharedPreferences): TimeZone =
    unduhan(sp)?.zona
        ?: TimeZone.getTimeZone(sp.getString("sholat_zona", null) ?: "GMT%+d".format(Locale.US, sp.getInt("sholat_tz", 7)))

private fun tanggal(c: Calendar) = "%04d-%02d-%02d".format(Locale.US, c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))

/** Jadwal hari ini di lokasi tersimpan: dari internet bila sudah diunduh, kalau tidak dihitung di HP. */
fun waktuSholat(sp: SharedPreferences): PrayerTimes {
    val kini = Calendar.getInstance(zonaSholat(sp))
    val u = unduhan(sp)
    u?.hari?.get(tanggal(kini))?.let { return waktuDariMenit(it) }
    val zona = sp.getString("sholat_zona", null)
    return hitungWaktuSholat(
        kini.get(Calendar.YEAR), kini.get(Calendar.MONTH) + 1, kini.get(Calendar.DAY_OF_MONTH), sp.lat(), sp.lng(),
        kini.timeZone.getOffset(kini.timeInMillis) / 3_600_000.0,
        u?.cara ?: if (zona == null || zona in ZONA_INDONESIA) Cara.KEMENAG else Cara.LIGA_MUSLIM_DUNIA,
    )
}

/** Tanggal terakhir yang tersimpan dari internet, atau null bila hari ini memakai hitungan sendiri. */
fun jadwalInternetSampai(sp: SharedPreferences): String? =
    unduhan(sp)?.hari?.keys?.takeIf { tanggal(Calendar.getInstance(zonaSholat(sp))) in it }?.max()

/** Zona diisi nama IANA (misalnya "Europe/London") supaya jam musim panas ikut benar. */
fun SharedPreferences.Editor.lokasi(lat: Double, lng: Double, zona: String, kota: String) {
    putFloat("sholat_lat", lat.toFloat())
    putFloat("sholat_lng", lng.toFloat())
    putString("sholat_zona", zona)
    putString("sholat_city_name", kota)
}

private val latar = CoroutineScope(SupervisorJob() + Dispatchers.IO)
private val giliran = Mutex()
private var gagal: Pair<String, Long>? = null

/** Mengunduh bila 7 hari ke depan belum lengkap dan internet tersedia; aman dipanggil sesering apa pun. */
fun perbaruiJadwal(context: Context) {
    val sp = context.applicationContext.getSharedPreferences("UNGKER_PREF", Context.MODE_PRIVATE)
    val jaringan = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    latar.launch {
        giliran.withLock {
            if (!sp.contains("sholat_city_name")) return@withLock
            val hari = Calendar.getInstance(zonaSholat(sp))
            val ada = unduhan(sp)?.hari?.keys.orEmpty()
            if (List(HARI_DISIMPAN) { tanggal(hari).also { hari.add(Calendar.DAY_OF_MONTH, 1) } }.all { it in ada }) return@withLock
            if (jaringan.getNetworkCapabilities(jaringan.activeNetwork)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) != true) return@withLock

            val tempat = "${sp.lat()},${sp.lng()}"
            if (gagal?.let { it.first == tempat && System.currentTimeMillis() - it.second < JEDA_COBA_LAGI } == true) return@withLock
            val teks = ambilJadwal(sp.lat(), sp.lng(), zonaSholat(sp))
            if (teks != null) sp.edit { putString(KUNCI_UNDUHAN, teks) } else gagal = tempat to System.currentTimeMillis()
        }
    }
}

/** Memblokir. Koordinat dibulatkan ke sekitar 1 km: cukup untuk jadwal, dan lokasi persis tidak keluar dari HP. */
private fun ambilJadwal(lat: Double, lng: Double, zona: TimeZone): String? = runCatching {
    val hari = Calendar.getInstance(zona)
    fun tgl() = "%02d-%02d-%04d".format(Locale.US, hari.get(Calendar.DAY_OF_MONTH), hari.get(Calendar.MONTH) + 1, hari.get(Calendar.YEAR))
    val dari = tgl()
    hari.add(Calendar.DAY_OF_MONTH, HARI_DISIMPAN - 1)
    val url = "https://api.aladhan.com/v1/calendar/from/$dari/to/${tgl()}?latitude=%.2f&longitude=%.2f".format(Locale.US, lat, lng)
    ringkas(unduhTeks(url), lat, lng)
}.getOrNull()

/** Memblokir; melempar bila gagal. */
fun unduhTeks(url: String): String {
    val koneksi = URL(url).openConnection() as HttpURLConnection
    try {
        koneksi.connectTimeout = 15_000
        koneksi.readTimeout = 15_000
        return koneksi.inputStream.bufferedReader().use { it.readText() }
    } finally {
        koneksi.disconnect()
    }
}

/** Melempar bila ada bagian yang tidak dikenali, supaya jadwal rusak tidak pernah tersimpan. */
private fun ringkas(jawaban: String, lat: Double, lng: Double): String {
    val data = JSONObject(jawaban).getJSONArray("data")
    val meta = data.getJSONObject(0).getJSONObject("meta")
    val zona = meta.getString("timezone")
    require(TimeZone.getTimeZone(zona).id == zona) { zona } // zona tak dikenal diam-diam menjadi GMT
    val metode = meta.getJSONObject("method")
    val sudut = metode.getJSONObject("params")
    val isya = sudut.optString("Isha")
    val koreksi = if (metode.getInt("id") == 20) Cara.KEMENAG.koreksi else 0
    val hari = JSONObject()
    for (i in 0 until data.length()) {
        val h = data.getJSONObject(i)
        val t = h.getJSONObject("timings")
        val menit = listOf("Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha").map { nama ->
            val (jam, mnt) = t.getString(nama).take(5).split(":").map(String::toInt) // "04:16 (WIB)"
            (jam * 60 + mnt + if (nama == "Sunrise") -koreksi else koreksi).mod(1440)
        }
        val (d, m, y) = h.getJSONObject("date").getJSONObject("gregorian").getString("date").split("-")
        hari.put("$y-$m-$d", JSONArray(menit))
    }
    val cara = listOf(sudut.optDouble("Fajr", 18.0), isya.toDoubleOrNull() ?: 17.0, if (isya.endsWith("min")) isya.substringBefore(" ").toInt() else 0, koreksi)
    return JSONObject().put("lat", lat).put("lng", lng).put("zona", zona).put("cara", JSONArray(cara)).put("hari", hari).toString()
}
