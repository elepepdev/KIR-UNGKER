package com.ungker.ungkeh

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val LocalIsDarkMode = compositionLocalOf { false }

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

private val LightColors = lightColorScheme(
    primary = LightTheme.green, onPrimary = LightTheme.onGreen,
    primaryContainer = LightTheme.greenBg, onPrimaryContainer = LightTheme.textPrimary,
    secondary = LightTheme.textSecond, onSecondary = Color.White,
    secondaryContainer = LightTheme.bgCardAlt, onSecondaryContainer = LightTheme.textPrimary,
    background = LightTheme.bgPage, onBackground = LightTheme.textPrimary,
    surface = LightTheme.bgPage, onSurface = LightTheme.textPrimary,
    surfaceVariant = LightTheme.bgCardAlt, onSurfaceVariant = LightTheme.textSecond,
    surfaceContainerLowest = LightTheme.bgCard, surfaceContainerLow = LightTheme.bgCard,
    surfaceContainer = LightTheme.bgCard, surfaceContainerHigh = LightTheme.bgCard,
    surfaceContainerHighest = LightTheme.bgCardAlt,
    outline = LightTheme.textMuted, outlineVariant = LightTheme.border,
    error = LightTheme.red, onError = Color.White,
)

private val DarkColors = darkColorScheme(
    primary = DarkTheme.green, onPrimary = DarkTheme.onGreen,
    primaryContainer = DarkTheme.greenBg, onPrimaryContainer = DarkTheme.textPrimary,
    secondary = DarkTheme.textSecond, onSecondary = DarkTheme.bgPage,
    secondaryContainer = DarkTheme.bgCardAlt, onSecondaryContainer = DarkTheme.textPrimary,
    background = DarkTheme.bgPage, onBackground = DarkTheme.textPrimary,
    surface = DarkTheme.bgPage, onSurface = DarkTheme.textPrimary,
    surfaceVariant = DarkTheme.bgCardAlt, onSurfaceVariant = DarkTheme.textSecond,
    surfaceContainerLowest = DarkTheme.bgCard, surfaceContainerLow = DarkTheme.bgCard,
    surfaceContainer = DarkTheme.bgCard, surfaceContainerHigh = DarkTheme.bgCard,
    surfaceContainerHighest = DarkTheme.bgCardAlt,
    outline = DarkTheme.textMuted, outlineVariant = DarkTheme.border,
    error = DarkTheme.red, onError = DarkTheme.bgPage,
)

private val Gabarito = FontFamily(Font(R.font.gabarito_semibold, FontWeight.SemiBold))

/** Teks Al-Qur'an. Beratnya selalu Normal: tebal buatan merusak bentuk harakat. */
val AyatStyle = TextStyle(
    fontFamily = FontFamily(Font(R.font.amiri_quran)),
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
    CompositionLocalProvider(LocalIsDarkMode provides isDarkMode) {
        MaterialTheme(
            colorScheme = if (isDarkMode) DarkColors else LightColors,
            typography = UngkerTypography,
            shapes = UngkerShapes,
            content = content,
        )
    }
}

@Composable
fun cardBg()      = if (LocalIsDarkMode.current) DarkTheme.bgCard      else LightTheme.bgCard
@Composable
fun cardAltBg()   = if (LocalIsDarkMode.current) DarkTheme.bgCardAlt   else LightTheme.bgCardAlt
@Composable
fun pageBg()      = if (LocalIsDarkMode.current) DarkTheme.bgPage      else LightTheme.bgPage
@Composable
fun textPrimC()   = if (LocalIsDarkMode.current) DarkTheme.textPrimary else LightTheme.textPrimary
@Composable
fun textSecC()    = if (LocalIsDarkMode.current) DarkTheme.textSecond  else LightTheme.textSecond
@Composable
fun textMutC()    = if (LocalIsDarkMode.current) DarkTheme.textMuted   else LightTheme.textMuted
@Composable
fun trackBg()     = if (LocalIsDarkMode.current) DarkTheme.bgTrack     else LightTheme.bgTrack
@Composable
fun greenAccent() = if (LocalIsDarkMode.current) DarkTheme.green       else LightTheme.green
@Composable
fun greenBgC()    = if (LocalIsDarkMode.current) DarkTheme.greenBg     else LightTheme.greenBg
@Composable
fun dividerC()    = if (LocalIsDarkMode.current) DarkTheme.divider     else LightTheme.divider
/** Teks "hampir benar"; kuning Ashar terlalu pucat di latar terang. */
@Composable
fun hampirC()    = if (LocalIsDarkMode.current) Color(0xFFF4B223) else Color(0xFF9A5B00)
@Composable
fun borderC()     = if (LocalIsDarkMode.current) DarkTheme.border      else LightTheme.border
