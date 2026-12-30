package com.ungker.ungkeh

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingTest {
    @Test
    fun langkahMengikutiVersiAndroidDanMerek() {
        assertFalse(Langkah.NOTIFIKASI in langkahOnboarding(24, false))
        assertFalse(Langkah.MEREK in langkahOnboarding(36, false))
        assertTrue(langkahOnboarding(33, true).containsAll(Langkah.entries))
    }

    @Test
    fun izinYangSudahAdaDilewati() {
        val semua = langkahOnboarding(36, false)
        assertEquals(Langkah.AKSESIBILITAS, langkahBerikutnya(semua, Langkah.MULAI) { it == Langkah.OVERLAY || it == Langkah.PEMAKAIAN })
        // Langkah izin yang dilewati pengguna tidak menghalangi langkah berikutnya
        assertEquals(Langkah.PEMAKAIAN, langkahBerikutnya(semua, Langkah.OVERLAY) { false })
        assertEquals(Langkah.PENGGUNA, langkahBerikutnya(semua, Langkah.PENGGUNA) { false })
    }
}
