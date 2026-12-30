package com.ungker.ungkeh

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val LocalIsDarkMode = compositionLocalOf { false }

/** 0 = terang, 1 = gelap; di antaranya hanya selama tombol mode gelap baru ditekan. */
private val LocalGelap = compositionLocalOf { 0f }

// Arah desain dan alasan warna: plan/README.md
object DarkTheme {
    val bgPage      = Color(0xFF101830)
    val bgCard      = Color(0xFF1A2440)
    val bgCardAlt   = Color(0xFF25304F)
    val bgTrack     = Color(0xFF34416A)
    val textPrimary = Color(0xFFF5F8FC)
    val textSecond  = Color(0xFFB4BFD8)
    val textMuted   = Color(0xFF8D99B8)
    val green       = Color(0xFF4CC79A)
    val onGreen     = Color(0xFF06281C)
    val greenBg     = Color(0xFF123D3A)
    val red         = Color(0xFFF2798F)
    val border      = Color(0xFF34416A)
    val divider     = Color(0xFF25304F)
}

object LightTheme {
    val bgPage      = Color(0xFFF5F8FC)
    val bgCard      = Color.White
    val bgCardAlt   = Color(0xFFE6EDF7)
    val bgTrack     = Color(0xFFDCE5F2)
    val textPrimary = Color(0xFF17213A)
    val textSecond  = Color(0xFF4A5672)
    val textMuted   = Color(0xFF5C6884)
    val green       = Color(0xFF0C7A57)
    val onGreen     = Color.White
    val greenBg     = Color(0xFFE3F5ED)
    val red         = Color(0xFFC4314B)
    val border      = Color(0xFFCFDAEA)
    val divider     = Color(0xFFE0E8F3)
}

// Color.lerp membulatkan lewat ruang warna lain, jadi kedua ujungnya dikembalikan apa adanya
private fun campur(terang: Color, malam: Color, gelap: Float) = when (gelap) { 0f -> terang; 1f -> malam; else -> lerp(terang, malam, gelap) }

private fun skema(gelap: Float) = (if (gelap < 0.5f) lightColorScheme() else darkColorScheme()).copy(
    primary = campur(LightTheme.green, DarkTheme.green, gelap),
    onPrimary = campur(LightTheme.onGreen, DarkTheme.onGreen, gelap),
    primaryContainer = campur(LightTheme.greenBg, DarkTheme.greenBg, gelap),
    onPrimaryContainer = campur(LightTheme.textPrimary, DarkTheme.textPrimary, gelap),
    secondary = campur(LightTheme.textSecond, DarkTheme.textSecond, gelap),
    onSecondary = campur(Color.White, DarkTheme.bgPage, gelap),
    secondaryContainer = campur(LightTheme.bgCardAlt, DarkTheme.bgCardAlt, gelap),
    onSecondaryContainer = campur(LightTheme.textPrimary, DarkTheme.textPrimary, gelap),
    background = campur(LightTheme.bgPage, DarkTheme.bgPage, gelap),
    onBackground = campur(LightTheme.textPrimary, DarkTheme.textPrimary, gelap),
    surface = campur(LightTheme.bgPage, DarkTheme.bgPage, gelap),
    onSurface = campur(LightTheme.textPrimary, DarkTheme.textPrimary, gelap),
    surfaceVariant = campur(LightTheme.bgCardAlt, DarkTheme.bgCardAlt, gelap),
    onSurfaceVariant = campur(LightTheme.textSecond, DarkTheme.textSecond, gelap),
    surfaceContainerLowest = campur(LightTheme.bgCard, DarkTheme.bgCard, gelap),
    surfaceContainerLow = campur(LightTheme.bgCard, DarkTheme.bgCard, gelap),
    surfaceContainer = campur(LightTheme.bgCard, DarkTheme.bgCard, gelap),
    surfaceContainerHigh = campur(LightTheme.bgCard, DarkTheme.bgCard, gelap),
    surfaceContainerHighest = campur(LightTheme.bgCardAlt, DarkTheme.bgCardAlt, gelap),
    outline = campur(LightTheme.textMuted, DarkTheme.textMuted, gelap),
    outlineVariant = campur(LightTheme.border, DarkTheme.border, gelap),
    error = campur(LightTheme.red, DarkTheme.red, gelap),
    onError = campur(Color.White, DarkTheme.bgPage, gelap),
)

private val Gabarito = FontFamily(Font(R.font.gabarito_semibold, FontWeight.SemiBold))

/** Teks Al-Qur'an. Beratnya selalu Normal: tebal buatan merusak bentuk harakat. */
val AyatStyle = TextStyle(
    fontFamily = FontFamily(Font(R.font.scheherazade_new)),
    fontWeight = FontWeight.Normal,
    fontSize = 28.sp,
    lineHeight = 60.sp,
)

private fun judul(size: Int, line: Int) = TextStyle(
    fontFamily = Gabarito,
    fontWeight = FontWeight.SemiBold,
    fontSize = size.sp,
    lineHeight = line.sp,
    fontFeatureSettings = "tnum", // angka hitung mundur tidak bergoyang
)

private val UngkerTypography = Typography(
    displayLarge = judul(56, 60),
    displayMedium = judul(44, 48),
    displaySmall = judul(36, 40),
    headlineLarge = judul(32, 38),
    headlineMedium = judul(28, 34),
    headlineSmall = judul(24, 30),
    titleLarge = judul(21, 28),
    titleMedium = judul(17, 24),
)

private val UngkerShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(22.dp),
)

/** Satu-satunya tema aplikasi; dipakai semua activity. */
@Composable
fun UngkerTheme(isDarkMode: Boolean, content: @Composable () -> Unit) {
    val gelap by animateFloatAsState(if (isDarkMode) 1f else 0f, tween(300), label = "gelap")
    CompositionLocalProvider(LocalIsDarkMode provides isDarkMode, LocalGelap provides gelap) {
        MaterialTheme(
            colorScheme = remember(gelap) { skema(gelap) },
            typography = UngkerTypography,
            shapes = UngkerShapes,
            content = { LayarPenuh(); content() },
        )
    }
}

@Composable
fun campurTema(terang: Color, malam: Color) = campur(terang, malam, LocalGelap.current)

@Composable
fun cardBg()      = campur(LightTheme.bgCard, DarkTheme.bgCard, LocalGelap.current)
@Composable
fun cardAltBg()   = campur(LightTheme.bgCardAlt, DarkTheme.bgCardAlt, LocalGelap.current)
@Composable
fun pageBg()      = campur(LightTheme.bgPage, DarkTheme.bgPage, LocalGelap.current)
@Composable
fun textPrimC()   = campur(LightTheme.textPrimary, DarkTheme.textPrimary, LocalGelap.current)
@Composable
fun textSecC()    = campur(LightTheme.textSecond, DarkTheme.textSecond, LocalGelap.current)
@Composable
fun textMutC()    = campur(LightTheme.textMuted, DarkTheme.textMuted, LocalGelap.current)
@Composable
fun trackBg()     = campur(LightTheme.bgTrack, DarkTheme.bgTrack, LocalGelap.current)
@Composable
fun greenAccent() = campur(LightTheme.green, DarkTheme.green, LocalGelap.current)
@Composable
fun greenBgC()    = campur(LightTheme.greenBg, DarkTheme.greenBg, LocalGelap.current)
@Composable
fun dividerC()    = campur(LightTheme.divider, DarkTheme.divider, LocalGelap.current)
/** Teks "hampir benar"; kuning Ashar terlalu pucat di latar terang. */
@Composable
fun hampirC()    = campur(Color(0xFF9A5B00), Color(0xFFF4B223), LocalGelap.current)
@Composable
fun borderC()     = campur(LightTheme.border, DarkTheme.border, LocalGelap.current)
