package com.ungker.ungkeh

import android.app.Activity
import android.os.Build
import android.view.WindowManager
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

/**
 * Menyembunyikan status bar dan tombol navigasi; usapan dari tepi memunculkannya sebentar.
 * Dialog punya window sendiri, jadi harus memanggilnya lagi supaya bar tidak muncul selama dialog terbuka.
 */
@Composable
fun LayarPenuh() {
    val view = LocalView.current
    DisposableEffect(view) {
        val dialog = (view.parent as? DialogWindowProvider)?.window
        val window = dialog ?: (view.context as? Activity)?.window
        if (window != null) {
            // Tanpa ini Android 9-14 menyisakan pita hitam di sisi kamera
            if (dialog == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                window.attributes = window.attributes.apply {
                    layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }
            WindowCompat.getInsetsController(window, window.decorView).apply {
                systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                hide(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose { }
    }
}

/** Area yang harus dihindari isi: lubang kamera, dan bar sistem bila tetap tampil (misalnya layar terbagi). */
val tepiLayar: WindowInsets
    @Composable get() = WindowInsets.systemBars.union(WindowInsets.displayCutout)

@Composable
fun Modifier.hindariAtas() = windowInsetsPadding(tepiLayar.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))

/** Dipasang setelah latar, supaya warnanya tetap sampai tepi saat layar mendatar. */
@Composable
fun Modifier.hindariSamping() = windowInsetsPadding(tepiLayar.only(WindowInsetsSides.Horizontal))
