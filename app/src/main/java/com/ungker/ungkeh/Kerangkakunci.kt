package com.ungker.ungkeh

import android.app.Activity
import android.content.Context
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** Ukuran tombol di semua layar kunci. */
val TombolPenuh = Modifier.fillMaxWidth().heightIn(min = 56.dp)

fun Context.namaAplikasi(paket: String): String? = try {
    packageManager.getApplicationLabel(packageManager.getApplicationInfo(paket, 0)).toString()
} catch (_: Exception) { null }

/**
 * Kerangka semua layar kunci: langit dan alasan terkunci di atas, [isi] di tengah,
 * [aksi] menempel di bawah (di atas keyboard).
 * [penuh] mewarnai seluruh layar dengan warna waktu sholat.
 */
@Composable
fun KerangkaKunci(
    judul: String,
    keterangan: String? = null,
    selesai: Int = 0,
    total: Int = 0,
    penuh: Boolean = false,
    tengah: Boolean = false,
    onBack: (() -> Unit)? = null,
    aksi: @Composable ColumnScope.() -> Unit = {},
    isi: @Composable ColumnScope.() -> Unit,
) {
    val langit = rememberJadwal().langit
    val waktu = langit.waktu
    val activity = LocalContext.current as? Activity
    SideEffect { activity?.setStatusBarIcons(waktu.diAtasnya == Color.White) }

    // Saat ruang sempit (keyboard terbuka, layar mendatar) langit mengalah untuk isi
    val pendek = LocalConfiguration.current.screenHeightDp < 480
    val sempit = pendek || WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val tinggiLangit by animateDpAsState(
        when {
            sempit -> if (onBack != null) 48.dp else 0.dp
            penuh -> 200.dp
            else -> 112.dp
        }, label = "langit"
    )

    // Di layar mendatar semuanya digulir bersama; bagian yang menempel akan menghabiskan ruang ayat
    val gulir = rememberScrollState()
    Column(
        Modifier.fillMaxSize().background(if (penuh) halus(waktu.tanah) else pageBg()).imePadding()
            .then(if (pendek) Modifier.verticalScroll(gulir) else Modifier)
    ) {
        BidangLangit(langit, Modifier.fillMaxWidth()) {
            Box(Modifier.hindariAtas().height(tinggiLangit)) {
                if (onBack != null) IconButton(onClick = onBack, modifier = Modifier.padding(start = 4.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = LocaleManager.L("back"))
                }
            }
        }
        CompositionLocalProvider(LocalContentColor provides halus(waktu.diAtasnya)) {
            Column(Modifier.fillMaxWidth().luntur(halus(waktu.tanah), jauh = 48.dp).background(halus(waktu.tanah)).hindariSamping().padding(horizontal = 24.dp, vertical = 16.dp)) {
                Text(judul, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
                if (keterangan != null) Text(keterangan, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 4.dp))
                if (total > 1) Row(
                    Modifier.fillMaxWidth().padding(top = 16.dp).semantics {
                        progressBarRangeInfo = ProgressBarRangeInfo(selesai.toFloat(), 0f..total.toFloat(), total - 1)
                    },
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    repeat(total) { i ->
                        val terisi by animateFloatAsState(if (i < selesai) 1f else 0.3f, tween(400), label = "terisi")
                        Box(Modifier.weight(1f).height(6.dp).background(waktu.diAtasnya.copy(alpha = terisi), CircleShape))
                    }
                }
            }
        }
        CompositionLocalProvider(LocalContentColor provides if (penuh) halus(waktu.diAtasnya) else textPrimC()) {
            Column(
                (if (pendek) Modifier else Modifier.weight(1f).verticalScroll(gulir)).fillMaxWidth().hindariSamping().padding(start = 24.dp, end = 24.dp, top = if (penuh) 24.dp else 44.dp, bottom = 24.dp),
                verticalArrangement = if (tengah) Arrangement.Center else Arrangement.Top,
                content = isi,
            )
            Column(
                Modifier.fillMaxWidth().hindariSamping().navigationBarsPadding().padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                content = aksi,
            )
        }
    }
}
