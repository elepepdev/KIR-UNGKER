package com.ungker.ungkeh

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

class JadwalTest {
    private fun cocok(harapan: String, t: PrayerTimes) {
        fun menit(s: String) = s.take(2).toInt() * 60 + s.takeLast(2).toInt()
        val hasil = listOf(t.subuh, t.dzuhur, t.ashar, t.maghrib, t.isya)
        harapan.split(" ").zip(hasil).forEach { (h, a) ->
            assertTrue("harapan $harapan, hasil $hasil", Math.abs(menit(h) - menit(a)) <= 1)
        }
    }

    /** Angka harapan dari AlAdhan, diambil 30 Desember 2026. */
    @Test
    fun offlineTimesMatchTheOnlineOnes() {
        cocok("04:19 11:59 15:26 18:13 19:29", hitungWaktuSholat(2027, 1, 1, -6.21, 106.85, 7.0)) // Jakarta, ditambah koreksi 3 menit
        cocok("05:36 12:23 15:27 17:49 19:19", hitungWaktuSholat(2026, 12, 30, 21.43, 39.83, 3.0, Cara(18.5, 0.0, isyaMenit = 90)))
        cocok("05:49 12:24 15:15 17:34 18:58", hitungWaktuSholat(2026, 12, 30, 28.61, 77.21, 5.5, Cara(18.0, 18.0)))
        cocok("05:58 11:59 14:19 16:38 18:00", hitungWaktuSholat(2026, 12, 30, 40.71, -74.01, -5.0, Cara(15.0, 15.0)))
    }

    @Test
    fun summerNightThatNeverGetsDark() =
        cocok("02:31 12:58 17:17 21:07 23:18", hitungWaktuSholat(2027, 5, 31, 51.51, -0.13, 1.0, Cara.LIGA_MUSLIM_DUNIA))

    @Test
    fun everyCityHasAKnownTimeZone() = KOTA.forEach { assertEquals(it.name, it.zona, TimeZone.getTimeZone(it.zona).id) }

    @Test
    fun defaultCityFollowsThePhone() {
        assertEquals("Jakarta", kotaBawaan("Asia/Jakarta").name)
        assertEquals("London", kotaBawaan("Europe/London").name)
        assertEquals("Jakarta", kotaBawaan("Pacific/Fiji").name)
    }
}
