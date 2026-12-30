package com.ungker.ungkeh

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector2D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.round
import kotlinx.coroutines.launch

// Semua gerak di sini mengikuti skala animasi sistem: bila dimatikan, perubahannya langsung.

/** Isi kecil yang saling menggantikan. */
fun memudar() = ContentTransform(fadeIn(tween(220, 60)), fadeOut(tween(120)), sizeTransform = SizeTransform(clip = false))

/** Layar penuh berlatar sama: yang lama tetap utuh sampai tertutup, supaya langitnya tidak berkedip. */
fun menutup() = fadeIn(tween(250)) togetherWith fadeOut(tween(1, 250))

/** Masuk lebih dalam ([maju]) atau kembali. */
fun geser(maju: Boolean): ContentTransform {
    val arah = if (maju) 1 else -1
    return (slideInHorizontally { arah * it / 6 } + fadeIn(tween(220, 60))) togetherWith
        (slideOutHorizontally { -arah * it / 6 } + fadeOut(tween(120)))
}

@Composable
fun <T> Ganti(kini: T, modifier: Modifier = Modifier, gerak: () -> ContentTransform = ::memudar, isi: @Composable (T) -> Unit) {
    AnimatedContent(kini, modifier, transitionSpec = { gerak() }, label = "Ganti") { isi(it) }
}

/** Angka yang bergulir saat nilainya berubah. */
@Composable
fun AngkaHidup(teks: String, style: TextStyle, modifier: Modifier = Modifier, color: Color = LocalContentColor.current) {
    AnimatedContent(teks, modifier, transitionSpec = {
        (slideInVertically { it / 2 } + fadeIn()) togetherWith (slideOutVertically { -it / 2 } + fadeOut()) using SizeTransform(clip = false)
    }, label = "Angka") { Text(it, style = style, color = color) }
}

/**
 * Meluncur ke tempat barunya di dalam induk; pemanggil harus memberi `key` supaya elemennya dikenali.
 * [kanan] menahan tepi kanan saat lebarnya berubah, untuk susunan dari kanan.
 */
fun Modifier.meluncur(kanan: Boolean): Modifier = composed {
    val scope = rememberCoroutineScope()
    var tujuan by remember { mutableStateOf(IntOffset.Zero) }
    var gerak by remember { mutableStateOf<Animatable<IntOffset, AnimationVector2D>?>(null) }
    onPlaced { tujuan = it.positionInParent().round() + IntOffset(if (kanan) it.size.width else 0, 0) }.offset {
        val a = gerak ?: Animatable(tujuan, IntOffset.VectorConverter).also { gerak = it }
        if (a.targetValue != tujuan) scope.launch { a.animateTo(tujuan, spring(stiffness = Spring.StiffnessMediumLow)) }
        a.value - tujuan
    }
}
