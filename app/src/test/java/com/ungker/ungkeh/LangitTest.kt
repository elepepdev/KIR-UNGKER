package com.ungker.ungkeh

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LangitTest {
    private fun jam(h: Int, m: Int = 0) = h * 3600.0 + m * 60

    private fun waktu(isya: Double = jam(19)) = PrayerTimes(
        subuh = "", syuruq = "", dzuhur = "", ashar = "", maghrib = "", isya = "",
        subuhSec = jam(4), dzuhurSec = jam(12), asharSec = jam(15), maghribSec = jam(18), isyaSec = isya,
        syuruqDecimal = 6.0, maghribDecimal = 18.0, nowDecimal = 0.0,
    )

    @Test
    fun colourFollowsThePrayerPeriod() {
        val harapan = mapOf(
            jam(4) to Waktu.SUBUH, jam(5, 59) to Waktu.SUBUH, jam(6) to Waktu.DZUHUR, jam(14, 59) to Waktu.DZUHUR,
            jam(15) to Waktu.ASHAR, jam(18) to Waktu.MAGHRIB, jam(19) to Waktu.ISYA,
            jam(23, 59) to Waktu.ISYA, 0.0 to Waktu.ISYA, jam(3, 59) to Waktu.ISYA,
        )
        harapan.forEach { (now, w) -> assertEquals("jam ${now / 3600}", w, hitungLangit(waktu(), now).waktu) }
    }

    @Test
    fun countdownCrossesMidnight() {
        val l = hitungLangit(waktu(), jam(23))
        assertEquals(Waktu.SUBUH, l.berikutnya)
        assertEquals(jam(5), l.detikMenujuBerikutnya, 0.001)
        assertFalse(l.siang)
    }

    @Test
    fun prayerThatJustStartedIsNotNext() {
        assertEquals(Waktu.ASHAR, hitungLangit(waktu(), jam(12)).berikutnya)
    }

    @Test
    fun ishaAfterMidnight() {
        val t = waktu(isya = jam(0, 30))
        assertEquals(Waktu.MAGHRIB, hitungLangit(t, jam(0, 10)).waktu)
        assertEquals(jam(1), hitungLangit(t, jam(23, 30)).detikMenujuBerikutnya, 0.001)
        assertEquals(Waktu.ISYA, hitungLangit(t, jam(1)).waktu)
    }

    @Test
    fun sunIsAtItsPeakMidday() {
        val l = hitungLangit(waktu(), jam(12))
        assertTrue(l.siang)
        assertEquals(0.5f, l.posisi, 0.001f)
        assertEquals(0.5f, hitungLangit(waktu(), 0.0).posisi, 0.001f)
    }

    /** Ashar 15:24:20 tertulis 15:24, jadi hitung mundurnya juga ke 15:24. */
    @Test
    fun countdownMatchesTheMinutesShown() {
        val t = waktu().copy(asharSec = jam(15, 24) + 20)
        assertEquals(1, jadwalPada(t, jam(15, 23) + 5, "").menitLagi)
        assertEquals(1, jadwalPada(t, jam(15, 23) + 59, "").menitLagi)
        assertEquals(84, jadwalPada(t, jam(14) + 40, "").menitLagi)
        assertEquals(Waktu.MAGHRIB, jadwalPada(t, jam(15, 24), "").langit.berikutnya)
    }
}
