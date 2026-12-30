package com.ungker.ungkeh

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** Langit yang sama dengan Hari ini, supaya perpindahannya terasa menyambung. */
@Composable
fun SplashScreenComposable(onSplashFinished: () -> Unit) {
    val langit = rememberJadwal().langit
    val activity = LocalContext.current as? Activity
    SideEffect { activity?.setStatusBarIcons(langit.waktu.diAtasnya == Color.White) }
    LaunchedEffect(Unit) {
        delay(1200)
        onSplashFinished()
    }
    Column(Modifier.fillMaxSize().background(langit.waktu.tanah)) {
        BidangLangit(langit, Modifier.fillMaxWidth().weight(0.4f)) {}
        CompositionLocalProvider(LocalContentColor provides langit.waktu.diAtasnya) {
            Column(Modifier.fillMaxWidth().weight(0.6f).navigationBarsPadding().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("بِسْمِ اللَّهِ الرَّحْمَنِ الرَّحِيمِ", style = AyatStyle, textAlign = TextAlign.Center)
                Text("UNGKER", style = MaterialTheme.typography.displayLarge)
                Text("YoUNG KEeper for Recitation", style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                Spacer(Modifier.weight(1f))
                Text("v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
