package com.ungker.ungkeh

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.GregorianCalendar

class StreakTest {
    private val hariIni = GregorianCalendar(2027, Calendar.JANUARY, 1)

    @Test
    fun unreadTodayKeepsStreakButAGapBreaksIt() {
        val lalu = setOf("2026-12-31", "2026-12-30", "2026-12-28")
        assertEquals(2, hitungStreak(lalu, hariIni))
        assertEquals(3, hitungStreak(lalu + "2027-01-01", hariIni))
        assertEquals(0, hitungStreak(setOf("2026-12-30"), hariIni))
    }
}
