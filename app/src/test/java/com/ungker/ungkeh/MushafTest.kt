package com.ungker.ungkeh

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Test

class MushafTest {
    @Test
    fun ayatNumberSitsInsideEndMarkAndWaqafSticksToItsWord() {
        val teks = teksAyat(listOf(Verse(2, 16, "ا \u06D6 ب", "x"), Verse(2, 17, "ج", "x")), Color.Black, sdk = 35).text
        assertEquals("ا\u06D6 ب\u00A0\u06DD\u0661\u0666 ج\u00A0\u06DD\u0661\u0667 ", teks)
    }

    @Test
    fun tajwidColoursKeepTheTextWhole() {
        val w = mapOf('g' to Color.Red)
        val hasil = teksBertajwid(Verse(2, 1, "ab \u06D6 cde", "x", "0,1,g 1,4,b 6,7,g"), w)
        assertEquals("ab\u06D6 cde", hasil.text)
        assertEquals(listOf("a", "d"), hasil.spanStyles.filter { it.item.color == Color.Red }.map { hasil.text.substring(it.start, it.end) })
    }

    @Test
    fun juzRangesCoverEveryPageOnce() {
        assertEquals((1..604).toList(), (1..30).flatMap { JUZ_PAGE_START[it - 1]..akhirJuz(it) })
        (1..30).forEach { assertEquals(it, getJuzOfPage(akhirJuz(it))) }
    }

    @Test
    fun oldAndroidPutsAyatNumberInOrnateBrackets() {
        val teks = teksAyat(listOf(Verse(1, 12, "a", "x")), Color.Green, sdk = 24).text
        assertEquals("a\u00A0\uFD3F\u0661\u0662\uFD3E ", teks)
    }
}
