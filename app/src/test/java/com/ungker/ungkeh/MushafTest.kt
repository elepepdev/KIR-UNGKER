package com.ungker.ungkeh

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Test

class MushafTest {
    @Test
    fun ayatNumberSitsInsideEndMarkAndWaqafSticksToItsWord() {
        val teks = teksAyat(listOf(Verse(2, 16, "ا \u06D6 ب", "x"), Verse(2, 17, "ج", "x")), Color.Black).text
        assertEquals("ا\u06D6 ب\u00A0\u06DD\u0661\u0666 ج\u00A0\u06DD\u0661\u0667 ", teks)
    }

    @Test
    fun juzRangesCoverEveryPageOnce() {
        assertEquals((1..604).toList(), (1..30).flatMap { JUZ_PAGE_START[it - 1]..akhirJuz(it) })
        (1..30).forEach { assertEquals(it, getJuzOfPage(akhirJuz(it))) }
    }
}
