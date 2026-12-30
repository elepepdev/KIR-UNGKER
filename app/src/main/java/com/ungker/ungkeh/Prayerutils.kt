package com.ungker.ungkeh

import android.os.Handler
import android.os.Looper
import android.content.Context
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Bundle
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.Locale
import java.util.TimeZone
import kotlin.math.*

data class PrayerTimes(
    val subuh: String,
    val dzuhur: String,
    val ashar: String,
    val maghrib: String,
    val isya: String,
    val subuhSec: Double,
    val dzuhurSec: Double,
    val asharSec: Double,
    val maghribSec: Double,
    val isyaSec: Double,
    val syuruqDecimal: Double,   // untuk arc matahari
    val maghribDecimal: Double,  // untuk arc matahari
) {
    /** Kunci cocok dengan `LocaleManager.prayerLabel`. */
    fun detik() = mapOf("Subuh" to subuhSec, "Dzuhur" to dzuhurSec, "Ashar" to asharSec, "Maghrib" to maghribSec, "Isya" to isyaSec)
}

/** [province] berisi kode negara dua huruf untuk kota di luar Indonesia. */
data class CityLocation(val name: String, val lat: Double, val lng: Double, val zona: String, val province: String) {
    val keterangan: String
        get() = if (province.length == 2) Locale.Builder().setRegion(province).build().getDisplayCountry(Locale.forLanguageTag(LocaleManager.getLanguage())) else province
}

private const val WIB = "Asia/Jakarta"
private const val WITA = "Asia/Makassar"
private const val WIT = "Asia/Jayapura"
val ZONA_INDONESIA = setOf(WIB, "Asia/Pontianak", WITA, WIT)

/** Bisa dipilih tanpa internet; kota lain dicari lewat [cariKota]. */
val KOTA: List<CityLocation> = listOf(
    CityLocation("Banda Aceh",      5.5483,  95.3238, WIB, "Aceh"),
    CityLocation("Medan",           3.5952,  98.6722, WIB, "Sumatera Utara"),
    CityLocation("Padang",         -0.9471, 100.4172, WIB, "Sumatera Barat"),
    CityLocation("Pekanbaru",       0.5335, 101.4474, WIB, "Riau"),
    CityLocation("Batam",           1.0746, 104.0305, WIB, "Kepulauan Riau"),
    CityLocation("Jambi",          -1.6102, 103.6131, WIB, "Jambi"),
    CityLocation("Palembang",      -2.9761, 104.7754, WIB, "Sumatera Selatan"),
    CityLocation("Bengkulu",       -3.7928, 102.2608, WIB, "Bengkulu"),
    CityLocation("Bandar Lampung", -5.3971, 105.2668, WIB, "Lampung"),
    CityLocation("Pangkalpinang",  -2.1337, 106.1164, WIB, "Bangka Belitung"),
    CityLocation("Jakarta",        -6.2088, 106.8456, WIB, "DKI Jakarta"),
    CityLocation("Bogor",          -6.5971, 106.8060, WIB, "Jawa Barat"),
    CityLocation("Bandung",        -6.9175, 107.6191, WIB, "Jawa Barat"),
    CityLocation("Bekasi",         -6.2383, 106.9756, WIB, "Jawa Barat"),
    CityLocation("Depok",          -6.4025, 106.7942, WIB, "Jawa Barat"),
    CityLocation("Tangerang",      -6.1783, 106.6319, WIB, "Banten"),
    CityLocation("Serang",         -6.1204, 106.1503, WIB, "Banten"),
    CityLocation("Semarang",       -6.9932, 110.4203, WIB, "Jawa Tengah"),
    CityLocation("Solo",           -7.5642, 110.8317, WIB, "Jawa Tengah"),
    CityLocation("Yogyakarta",     -7.7956, 110.3695, WIB, "DI Yogyakarta"),
    CityLocation("Surabaya",       -7.2575, 112.7521, WIB, "Jawa Timur"),
    CityLocation("Malang",         -7.9654, 112.6326, WIB, "Jawa Timur"),
    CityLocation("Kediri",         -7.8480, 112.0178, WIB, "Jawa Timur"),
    CityLocation("Denpasar",       -8.6705, 115.2126, WITA, "Bali"),
    CityLocation("Mataram",        -8.5833, 116.1167, WITA, "NTB"),
    CityLocation("Kupang",        -10.1789, 123.6070, WITA, "NTT"),
    CityLocation("Pontianak",       0.0263, 109.3425, WIB, "Kalimantan Barat"),
    CityLocation("Palangkaraya",   -2.2136, 113.9108, WIB, "Kalimantan Tengah"),
    CityLocation("Banjarmasin",    -3.3194, 114.5908, WITA, "Kalimantan Selatan"),
    CityLocation("Samarinda",      -0.5022, 117.1536, WITA, "Kalimantan Timur"),
    CityLocation("Balikpapan",     -1.2654, 116.8312, WITA, "Kalimantan Timur"),
    CityLocation("Tarakan",         3.3013, 117.5783, WITA, "Kalimantan Utara"),
    CityLocation("Makassar",       -5.1477, 119.4327, WITA, "Sulawesi Selatan"),
    CityLocation("Parepare",       -4.0135, 119.6298, WITA, "Sulawesi Selatan"),
    CityLocation("Kendari",        -3.9985, 122.5127, WITA, "Sulawesi Tenggara"),
    CityLocation("Palu",           -0.8917, 119.8707, WITA, "Sulawesi Tengah"),
    CityLocation("Gorontalo",       0.5435, 123.0600, WITA, "Gorontalo"),
    CityLocation("Manado",          1.4748, 124.8421, WITA, "Sulawesi Utara"),
    CityLocation("Ternate",         0.7833, 127.3667, WIT, "Maluku Utara"),
    CityLocation("Ambon",          -3.6954, 128.1814, WIT, "Maluku"),
    CityLocation("Sorong",         -0.8833, 131.2500, WIT, "Papua Barat"),
    CityLocation("Manokwari",      -0.8615, 134.0650, WIT, "Papua Barat Daya"),
    CityLocation("Jayapura",       -2.5337, 140.7181, WIT, "Papua"),

    CityLocation("Makkah", 21.4225, 39.8262, "Asia/Riyadh", "SA"),
    CityLocation("Madinah", 24.4672, 39.6111, "Asia/Riyadh", "SA"),
    CityLocation("Riyadh", 24.7136, 46.6753, "Asia/Riyadh", "SA"),
    CityLocation("Jeddah", 21.5433, 39.1728, "Asia/Riyadh", "SA"),
    CityLocation("Dubai", 25.2048, 55.2708, "Asia/Dubai", "AE"),
    CityLocation("Abu Dhabi", 24.4539, 54.3773, "Asia/Dubai", "AE"),
    CityLocation("Doha", 25.2854, 51.5310, "Asia/Qatar", "QA"),
    CityLocation("Kuwait City", 29.3759, 47.9774, "Asia/Kuwait", "KW"),
    CityLocation("Manama", 26.2285, 50.5860, "Asia/Bahrain", "BH"),
    CityLocation("Muscat", 23.5880, 58.3829, "Asia/Muscat", "OM"),
    CityLocation("Amman", 31.9539, 35.9106, "Asia/Amman", "JO"),
    CityLocation("Al-Quds", 31.7683, 35.2137, "Asia/Jerusalem", "PS"),
    CityLocation("Gaza", 31.5017, 34.4668, "Asia/Gaza", "PS"),
    CityLocation("Beirut", 33.8938, 35.5018, "Asia/Beirut", "LB"),
    CityLocation("Baghdad", 33.3152, 44.3661, "Asia/Baghdad", "IQ"),
    CityLocation("Istanbul", 41.0082, 28.9784, "Europe/Istanbul", "TR"),
    CityLocation("Ankara", 39.9334, 32.8597, "Europe/Istanbul", "TR"),
    CityLocation("Cairo", 30.0444, 31.2357, "Africa/Cairo", "EG"),
    CityLocation("Khartoum", 15.5007, 32.5599, "Africa/Khartoum", "SD"),
    CityLocation("Tunis", 36.8065, 10.1815, "Africa/Tunis", "TN"),
    CityLocation("Algiers", 36.7538, 3.0588, "Africa/Algiers", "DZ"),
    CityLocation("Casablanca", 33.5731, -7.5898, "Africa/Casablanca", "MA"),
    CityLocation("Lagos", 6.5244, 3.3792, "Africa/Lagos", "NG"),
    CityLocation("Nairobi", -1.2921, 36.8219, "Africa/Nairobi", "KE"),
    CityLocation("Cape Town", -33.9249, 18.4241, "Africa/Johannesburg", "ZA"),
    CityLocation("Kuala Lumpur", 3.1390, 101.6869, "Asia/Kuala_Lumpur", "MY"),
    CityLocation("Johor Bahru", 1.4927, 103.7414, "Asia/Kuala_Lumpur", "MY"),
    CityLocation("Kota Kinabalu", 5.9804, 116.0735, "Asia/Kuching", "MY"),
    CityLocation("Singapore", 1.3521, 103.8198, "Asia/Singapore", "SG"),
    CityLocation("Bandar Seri Begawan", 4.9031, 114.9398, "Asia/Brunei", "BN"),
    CityLocation("Bangkok", 13.7563, 100.5018, "Asia/Bangkok", "TH"),
    CityLocation("Manila", 14.5995, 120.9842, "Asia/Manila", "PH"),
    CityLocation("Dhaka", 23.8103, 90.4125, "Asia/Dhaka", "BD"),
    CityLocation("Karachi", 24.8607, 67.0011, "Asia/Karachi", "PK"),
    CityLocation("Lahore", 31.5204, 74.3587, "Asia/Karachi", "PK"),
    CityLocation("Islamabad", 33.6844, 73.0479, "Asia/Karachi", "PK"),
    CityLocation("Delhi", 28.6139, 77.2090, "Asia/Kolkata", "IN"),
    CityLocation("Mumbai", 19.0760, 72.8777, "Asia/Kolkata", "IN"),
    CityLocation("Hong Kong", 22.3193, 114.1694, "Asia/Hong_Kong", "HK"),
    CityLocation("Taipei", 25.0330, 121.5654, "Asia/Taipei", "TW"),
    CityLocation("Tokyo", 35.6762, 139.6503, "Asia/Tokyo", "JP"),
    CityLocation("Osaka", 34.6937, 135.5023, "Asia/Tokyo", "JP"),
    CityLocation("Seoul", 37.5665, 126.9780, "Asia/Seoul", "KR"),
    CityLocation("Sydney", -33.8688, 151.2093, "Australia/Sydney", "AU"),
    CityLocation("Melbourne", -37.8136, 144.9631, "Australia/Melbourne", "AU"),
    CityLocation("Perth", -31.9505, 115.8605, "Australia/Perth", "AU"),
    CityLocation("London", 51.5074, -0.1278, "Europe/London", "GB"),
    CityLocation("Birmingham", 52.4862, -1.8904, "Europe/London", "GB"),
    CityLocation("Manchester", 53.4808, -2.2426, "Europe/London", "GB"),
    CityLocation("Paris", 48.8566, 2.3522, "Europe/Paris", "FR"),
    CityLocation("Amsterdam", 52.3676, 4.9041, "Europe/Amsterdam", "NL"),
    CityLocation("Brussels", 50.8503, 4.3517, "Europe/Brussels", "BE"),
    CityLocation("Berlin", 52.5200, 13.4050, "Europe/Berlin", "DE"),
    CityLocation("Frankfurt", 50.1109, 8.6821, "Europe/Berlin", "DE"),
    CityLocation("Vienna", 48.2082, 16.3738, "Europe/Vienna", "AT"),
    CityLocation("Rome", 41.9028, 12.4964, "Europe/Rome", "IT"),
    CityLocation("Madrid", 40.4168, -3.7038, "Europe/Madrid", "ES"),
    CityLocation("Stockholm", 59.3293, 18.0686, "Europe/Stockholm", "SE"),
    CityLocation("Moscow", 55.7558, 37.6173, "Europe/Moscow", "RU"),
    CityLocation("New York", 40.7128, -74.0060, "America/New_York", "US"),
    CityLocation("Washington", 38.9072, -77.0369, "America/New_York", "US"),
    CityLocation("Chicago", 41.8781, -87.6298, "America/Chicago", "US"),
    CityLocation("Houston", 29.7604, -95.3698, "America/Chicago", "US"),
    CityLocation("Los Angeles", 34.0522, -118.2437, "America/Los_Angeles", "US"),
    CityLocation("Toronto", 43.6532, -79.3832, "America/Toronto", "CA"),
    CityLocation("Vancouver", 49.2827, -123.1207, "America/Vancouver", "CA"),
)

/**
 * Perhitungan cadangan saat jadwal internet belum ada. [tz] dalam jam, boleh pecahan.
 */
fun hitungWaktuSholat(
    year: Int, month: Int, day: Int,
    lat: Double, lng: Double, tz: Double,
    cara: Cara = Cara.KEMENAG,
): PrayerTimes {
    // ── 1. Julian Day Number ─────────────────────────────────────────────────
    val y = if (month <= 2) year - 1 else year
    val m = if (month <= 2) month + 12 else month
    val a = y / 100
    val b = 2 - a + a / 4
    val jd = (365.25 * (y + 4716)).toLong() + (30.6001 * (m + 1)).toInt() + day + b - 1524.5

    // ── 2. Julian Century ────────────────────────────────────────────────────
    val t = (jd - 2451545.0) / 36525.0

    // ── 3. Posisi Matahari ───────────────────────────────────────────────────
    val l0  = ((280.46646 + 36000.76983 * t + 0.0003032 * t * t) % 360 + 360) % 360
    val msr = ((357.52911 + 35999.05029 * t - 0.0001537 * t * t) % 360).toRadians()
    val c   = (1.914602 - 0.004817 * t - 0.000014 * t * t) * sin(msr) +
            (0.019993 - 0.000101 * t) * sin(2 * msr) + 0.000289 * sin(3 * msr)
    val sunLon  = l0 + c
    val omega   = (125.04 - 1934.136 * t).toRadians()
    val lam     = (sunLon - 0.00569 - 0.00478 * sin(omega)).toRadians()

    // ── 4. Deklinasi & Equation of Time ─────────────────────────────────────
    val eps0 = 23 + 26.0 / 60 + 21.448 / 3600 - (46.8150 / 3600) * t - (0.00059 / 3600) * t * t + (0.001813 / 3600) * t * t * t
    val eps  = (eps0 + 0.00256 * cos(omega)).toRadians()
    val dec  = asin(sin(eps) * sin(lam))   // deklinasi matahari (radian)

    val yy   = tan(eps / 2).pow(2)
    val l0r  = l0.toRadians()
    val e    = 0.016708634 - 0.000042037 * t
    val eqT  = 4 * Math.toDegrees(
        yy * sin(2 * l0r) - 2 * e * sin(msr) + 4 * e * yy * sin(msr) * cos(2 * l0r) -
                0.5 * yy * yy * sin(4 * l0r) - 1.25 * e * e * sin(2 * msr)
    )  // dalam menit

    // ── 5. Transit (Dhuhur) ─────────────────────────────────────────────────
    val transit = 12.0 + tz - lng / 15.0 - eqT / 60.0

    val latR = lat.toRadians()

    fun hourAngle(elevDeg: Double): Double {
        val cosHA = (sin(elevDeg.toRadians()) - sin(latR) * sin(dec)) / (cos(latR) * cos(dec))
        return Math.toDegrees(acos(cosHA.coerceIn(-1.0, 1.0))) / 15.0
    }

    // ── 6. Waktu-waktu sholat ────────────────────────────────────────────────
    val setengahSiang = hourAngle(-0.8333)
    val tSyuruq  = transit - setengahSiang
    val asrElev  = Math.toDegrees(atan(1.0 / (1.0 + tan(abs(latR - dec)))))
    val tAshar   = transit + hourAngle(asrElev)
    val tMaghrib = transit + setengahSiang

    // Di lintang tinggi langit musim panas tidak pernah gelap penuh; Subuh dan Isya dibatasi sebagian malam (sudut/60),
    // sama dengan AlAdhan. shortcut: di dalam lingkar kutub matahari bisa tak terbit sama sekali dan hasilnya tidak bermakna
    val malam = 24 - 2 * setengahSiang
    val tSubuh = tSyuruq - min(hourAngle(-cara.subuh) - setengahSiang, cara.subuh / 60 * malam)
    val tIsya  = tMaghrib + if (cara.isyaMenit > 0) cara.isyaMenit / 60.0
        else min(hourAngle(-cara.isya) - setengahSiang, cara.isya / 60 * malam)

    return waktuDariMenit(listOf(tSubuh, tSyuruq, transit, tAshar, tMaghrib, tIsya).mapIndexed { i, jam ->
        ((jam * 60).roundToInt() + if (i == 1) -cara.koreksi else cara.koreksi).mod(1440)
    })
}

/** Menit sejak tengah malam: Subuh, terbit, Dzuhur, Ashar, Maghrib, Isya. */
fun waktuDariMenit(m: List<Int>): PrayerTimes {
    fun jam(i: Int) = String.format(Locale.US, "%02d:%02d", m[i] / 60, m[i] % 60)
    return PrayerTimes(
        subuh = jam(0), dzuhur = jam(2), ashar = jam(3), maghrib = jam(4), isya = jam(5),
        subuhSec = m[0] * 60.0, dzuhurSec = m[2] * 60.0, asharSec = m[3] * 60.0, maghribSec = m[4] * 60.0, isyaSec = m[5] * 60.0,
        syuruqDecimal = m[1] / 60.0, maghribDecimal = m[4] / 60.0,
    )
}

/** Fungsi pembantu untuk mengecek apakah waktu saat ini berada dalam jendela sholat secara presisi */
fun checkPrayerWindow(prayerTimes: Map<String, Double>, nowSec: Double, windowSec: Double): String? {
    for ((name, pSec) in prayerTimes) {
        // Handle midnight wrap-around for the window
        if (nowSec >= pSec && nowSec <= pSec + windowSec) return name
        // Jika window melampaui 24 jam (misal Isya jam 23:55, window 10 menit -> sampai 00:05)
        if (pSec + windowSec > 86400.0) {
            val overflow = (pSec + windowSec) - 86400.0
            if (nowSec >= 0 && nowSec <= overflow) return name
        }
    }
    return null
}

/** Mengambil detik saat ini dalam timezone yang spesifik agar sinkron dengan perhitungan sholat */
fun getNowSecInTz(tz: java.util.TimeZone): Double {
    val cal = java.util.Calendar.getInstance(tz)
    return cal.get(java.util.Calendar.HOUR_OF_DAY) * 3600.0 +
           cal.get(java.util.Calendar.MINUTE) * 60.0 +
           cal.get(java.util.Calendar.SECOND) +
           cal.get(java.util.Calendar.MILLISECOND) / 1000.0
}

private fun Double.toRadians(): Double = this * PI / 180.0

/** Ambil lokasi GPS dari LocationManager */
fun getGpsLocation(
    context: Context,
    onSuccess: (lat: Double, lng: Double, zona: String, label: String) -> Unit,
    onFail: () -> Unit
) {
    try {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!hasFine && !hasCoarse) { onFail(); return }

        // Zona waktu mengikuti HP: batas WIB/WITA/WIT tidak lurus menurut longitude
        val zona = java.util.TimeZone.getDefault().id
        fun lapor(loc: Location) {
            CoroutineScope(Dispatchers.IO).launch {
                val label = namaTempat(context, loc.latitude, loc.longitude)
                withContext(Dispatchers.Main) { onSuccess(loc.latitude, loc.longitude, zona, label) }
            }
        }

        // Coba last known location dulu (sangat cepat, tidak perlu tunggu)
        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
        var bestLocation: Location? = null
        val now = System.currentTimeMillis()
        val maxAgeMs = 30 * 60 * 1000L // 30 menit

        for (p in providers) {
            if (lm.isProviderEnabled(p)) {
                @Suppress("MissingPermission")
                val loc = lm.getLastKnownLocation(p)
                if (loc != null) {
                    val age = now - loc.time
                    if (age < maxAgeMs && (bestLocation == null || loc.accuracy < bestLocation.accuracy)) {
                        bestLocation = loc
                    }
                }
            }
        }
        if (bestLocation != null) {
            lapor(bestLocation)
            return
        }

        // Fallback: minta update aktif dari semua penyedia; salah satunya bisa menyala tetapi tidak pernah menjawab
        val aktif = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER).filter(lm::isProviderEnabled)
        if (aktif.isEmpty()) { onFail(); return }

        val utama = Handler(Looper.getMainLooper())
        val listener = object : LocationListener {
            fun berhenti() { lm.removeUpdates(this); utama.removeCallbacksAndMessages(null) }
            override fun onLocationChanged(loc: Location) { berhenti(); lapor(loc) }
            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(p: String?, s: Int, e: Bundle?) {}
            override fun onProviderEnabled(p: String) {}
            override fun onProviderDisabled(p: String) {}
        }
        utama.postDelayed({ listener.berhenti(); onFail() }, 30_000L)
        @Suppress("MissingPermission")
        aktif.forEach { lm.requestLocationUpdates(it, 0L, 0f, listener, Looper.getMainLooper()) } // pemanggil bisa dari thread background
    } catch (_: SecurityException) { onFail() }
    catch (_: Exception)           { onFail() }
}

/** Kota terdekat dari daftar (sekitar 30 km), kalau tidak ada tanya Geocoder. Memblokir. */
private fun namaTempat(context: Context, lat: Double, lng: Double): String {
    val dekat = KOTA.minBy { hypot(lat - it.lat, lng - it.lng) }
    if (hypot(lat - dekat.lat, lng - dekat.lng) < 0.3) return dekat.name
    @Suppress("DEPRECATION")
    return runCatching {
        Geocoder(context, Locale.forLanguageTag(LocaleManager.getLanguage())).getFromLocation(lat, lng, 1)?.firstOrNull()
            ?.run { locality ?: subAdminArea ?: adminArea }
    }.getOrNull()
        ?: LocaleManager.L("location_mine")
}

/** Kota di seluruh dunia lewat Open-Meteo, bukan Geocoder: yang ini juga memberi zona waktu dan jalan di HP tanpa layanan Google. Memblokir. */
fun cariKota(nama: String): List<CityLocation> = runCatching {
    val hasil = JSONObject(unduhTeks("https://geocoding-api.open-meteo.com/v1/search?count=8&language=${LocaleManager.getLanguage()}&name=" + Uri.encode(nama)))
        .optJSONArray("results") ?: return emptyList()
    List(hasil.length(), hasil::getJSONObject).map { k ->
        CityLocation(
            k.getString("name"), k.getDouble("latitude"), k.getDouble("longitude"), k.optString("timezone"),
            listOf(k.optString("admin1"), k.optString("country")).filter { it.isNotEmpty() }.joinToString(),
        )
    }.filter { TimeZone.getTimeZone(it.zona).id == it.zona } // zona tak dikenal diam-diam menjadi GMT
}.getOrDefault(emptyList())
