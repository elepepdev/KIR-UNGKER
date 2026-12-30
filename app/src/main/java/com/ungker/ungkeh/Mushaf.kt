package com.ungker.ungkeh

import android.os.Build
import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.TextDecrease
import androidx.compose.material.icons.filled.TextIncrease
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.ungker.ungkeh.data.PreferenceManager
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

// ─── Konstanta dan Helper ───────────────────────────────────────────────────

val JUZ_PAGE_START = intArrayOf(
    1, 22, 42, 62, 82, 102, 121, 142, 162, 182,
    201, 222, 242, 262, 282, 302, 322, 342, 362, 382,
    402, 422, 442, 462, 482, 502, 522, 542, 562, 582
)

fun getJuzOfPage(page: Int): Int {
    var juz = 1
    for (i in JUZ_PAGE_START.indices) {
        if (page >= JUZ_PAGE_START[i]) juz = i + 1 else break
    }
    return juz
}

fun akhirJuz(juz: Int) = JUZ_PAGE_START.getOrNull(juz)?.minus(1) ?: JUMLAH_HALAMAN

private const val JUMLAH_HALAMAN = 604
private const val DAFTAR = -1
private const val SUSUN_AYAT = -2
private val UKURAN_AYAT = 20..44
private const val LANGKAH_UKURAN = 4

private fun bacaPenanda(sp: SharedPreferences) =
    sp.getStringSet("mushaf_bookmarks", emptySet())?.mapNotNull { it.toIntOrNull() }?.toSet() ?: emptySet()

@Composable
fun QuranScreen(bawah: Dp, onHideNavBar: (Boolean) -> Unit) {
    val context  = LocalContext.current
    val dbHelper = remember(context) { QuranDatabaseHelper(context) }
    var halaman by rememberSaveable { mutableIntStateOf(DAFTAR) }
    var showSambungAyat by rememberSaveable { mutableStateOf(false) }

    // Nomor halaman saat membaca, selain itu DAFTAR atau SUSUN_AYAT
    val layar = if (halaman != DAFTAR) halaman else if (showSambungAyat) SUSUN_AYAT else DAFTAR
    LaunchedEffect(layar != DAFTAR) { onHideNavBar(layar != DAFTAR) }
    DisposableEffect(Unit) { onDispose { onHideNavBar(false) } }

    AnimatedContent(
        layar, transitionSpec = { geser(maju = targetState != DAFTAR) }, label = "Quran",
        contentKey = { it.coerceAtMost(0) } // ganti halaman ditangani PembacaMushaf
    ) { l ->
        when (l) {
            DAFTAR -> DaftarMushaf(bawah, onBuka = { halaman = it }, onSusunAyat = { showSambungAyat = true })
            SUSUN_AYAT -> SambungAyatScreen(dbHelper = dbHelper, onBack = { showSambungAyat = false }, isMushafTab = true)
            else -> PembacaMushaf(l, dbHelper, onHalaman = { halaman = it }, onBack = { halaman = DAFTAR })
        }
    }
}

@Composable
private fun DaftarMushaf(bawah: Dp, onBuka: (Int) -> Unit, onSusunAyat: () -> Unit) {
    val context = LocalContext.current
    val sp = remember { context.getSharedPreferences("UNGKER_PREF", Context.MODE_PRIVATE) }
    val terakhir = remember { sp.getInt("mushaf_last_page", -1) }
    val penanda = remember { bacaPenanda(sp).sorted() }
    var streak by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { streak = withContext(Dispatchers.IO) { getReadingStreak(context) } }

    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(top = 20.dp, bottom = 20.dp + bawah)) {
        item {
            Column(Modifier.padding(horizontal = 20.dp)) {
                Text(LocaleManager.L("mushaf_title"), style = MaterialTheme.typography.headlineLarge)
                Spacer(Modifier.height(16.dp))
                val mulai = if (terakhir == -1) 1 else terakhir
                val waktu = rememberJadwal().langit.waktu
                Surface(onClick = { onBuka(mulai) }, modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = waktu.warna, contentColor = waktu.diAtasnya) {
                    Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(LocaleManager.L(if (terakhir == -1) "mushaf_start" else "mushaf_continue"), style = MaterialTheme.typography.titleMedium)
                            Text(LocaleManager.LF("mushaf_page_number", mulai), style = MaterialTheme.typography.displaySmall)
                            Text(LocaleManager.LF("mushaf_juz_of", getJuzOfPage(mulai)), style = MaterialTheme.typography.bodyLarge)
                        }
                        Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(40.dp))
                    }
                }
                Spacer(Modifier.height(20.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = if (streak > 0) warnaWaktu(Waktu.MAGHRIB) else textMutC())
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(if (streak > 0) LocaleManager.LF("home_streak_days", streak) else LocaleManager.L("quran_streak_start"), style = MaterialTheme.typography.titleMedium)
                        Text(LocaleManager.L(if (streak > 0) "quran_streak_desc" else "quran_streak_start_desc"), style = MaterialTheme.typography.bodyMedium, color = textSecC())
                    }
                }
                Spacer(Modifier.height(20.dp))
                KeHalaman(onBuka)
                if (penanda.isNotEmpty()) {
                    Spacer(Modifier.height(20.dp))
                    Text(LocaleManager.L("mushaf_bookmark"), style = MaterialTheme.typography.titleMedium)
                    StableFlowLayout(Modifier.fillMaxWidth(), hSpacing = 8.dp) {
                        penanda.forEach { hal ->
                            AssistChip(
                                onClick = { onBuka(hal) },
                                label = { Text(LocaleManager.LF("mushaf_page_number", hal)) },
                                leadingIcon = { Icon(Icons.Default.Bookmark, contentDescription = null, tint = greenAccent(), modifier = Modifier.size(18.dp)) }
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Baris(LocaleManager.L("mushaf_puzzle"), LocaleManager.L("mushaf_puzzle_desc"), onSusunAyat) {
                Icon(Icons.Default.Extension, contentDescription = null, tint = greenAccent())
            }
            HorizontalDivider(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), color = dividerC())
        }
        items(30) { i ->
            val awal = JUZ_PAGE_START[i]
            Baris(LocaleManager.LF("mushaf_juz_of", i + 1), LocaleManager.LF("mushaf_page_range", awal, akhirJuz(i + 1)), { onBuka(awal) }) {
                if (terakhir != -1 && getJuzOfPage(terakhir) == i + 1) {
                    Text(LocaleManager.L("mushaf_last_read"), style = MaterialTheme.typography.titleMedium, color = greenAccent())
                }
            }
        }
    }
}

@Composable
fun Baris(judul: String, keterangan: String, onClick: () -> Unit, ujung: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 64.dp).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(judul, style = MaterialTheme.typography.titleMedium)
            Text(keterangan, style = MaterialTheme.typography.bodyMedium, color = textSecC())
        }
        ujung()
    }
}

@Composable
private fun KeHalaman(onBuka: (Int) -> Unit) {
    var isi by remember { mutableStateOf("") }
    val hal = isi.toIntOrNull()?.takeIf { it in 1..JUMLAH_HALAMAN }
    OutlinedTextField(
        value = isi,
        onValueChange = { isi = it.filter { c -> c.isDigit() }.take(3) },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(LocaleManager.L("mushaf_go_to_page")) },
        singleLine = true,
        isError = isi.isNotEmpty() && hal == null,
        shape = MaterialTheme.shapes.medium,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Go),
        keyboardActions = KeyboardActions(onGo = { hal?.let(onBuka) }),
        trailingIcon = {
            IconButton(onClick = { hal?.let(onBuka) }, enabled = hal != null) {
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = LocaleManager.L("mushaf_open"))
            }
        }
    )
}

/** Membaca memenuhi layar: bar sistem dan bar aplikasi hilang saat menggulir, muncul lagi saat diketuk atau di akhir halaman. */
@Composable
private fun PembacaMushaf(halaman: Int, dbHelper: QuranDatabaseHelper, onHalaman: (Int) -> Unit, onBack: () -> Unit) {
    val window = (LocalContext.current as Activity).window
    var bar by remember { mutableStateOf(true) }
    var maju by remember { mutableStateOf(true) }

    BackHandler(onBack = onBack)
    DisposableEffect(bar) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (!bar) controller.hide(WindowInsetsCompat.Type.systemBars())
        onDispose { controller.show(WindowInsetsCompat.Type.systemBars()) }
    }

    // Halaman berikutnya datang dari kiri, seperti membuka mushaf
    AnimatedContent(targetState = halaman, transitionSpec = {
        if (maju) (slideInHorizontally { -it } + fadeIn()).togetherWith(slideOutHorizontally { it } + fadeOut())
        else (slideInHorizontally { it } + fadeIn()).togetherWith(slideOutHorizontally { -it } + fadeOut())
    }, label = "Page") { hal ->
        HalamanMushaf(hal, dbHelper, bar, onBar = { bar = it }, onBack = onBack, onNav = { maju = it > hal; bar = true; onHalaman(it) })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HalamanMushaf(page: Int, dbHelper: QuranDatabaseHelper, bar: Boolean, onBar: (Boolean) -> Unit, onBack: () -> Unit, onNav: (Int) -> Unit) {
    val context = LocalContext.current
    val sp = remember { context.getSharedPreferences("UNGKER_PREF", Context.MODE_PRIVATE) }
    var pageVerses by remember { mutableStateOf<List<Verse>>(emptyList()) }
    var bismillah by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var ukuran by remember { mutableIntStateOf(sp.getInt("mushaf_font_size", 28).coerceIn(UKURAN_AYAT)) }
    val gulir = rememberScrollState()
    val dekatAkhir = with(LocalDensity.current) { 48.dp.roundToPx() }

    var secondsRemaining by rememberSaveable { mutableIntStateOf(45) }
    var hasAwardedCredit by rememberSaveable { mutableStateOf(false) }
    val isNearBottom by remember { derivedStateOf { pageVerses.isNotEmpty() && gulir.value >= gulir.maxValue - dekatAkhir } }

    LaunchedEffect(page) {
        // Auto bookmark current page
        sp.edit { putInt("mushaf_last_page", page) }
        try {
            bismillah = withContext(Dispatchers.IO) { dbHelper.getVersesFromSurah(1).second.firstOrNull().orEmpty() }
            pageVerses = dbHelper.getVersesByPage(page)
            if (pageVerses.isEmpty()) errorMessage = LocaleManager.L("mushaf_error_empty")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            errorMessage = LocaleManager.LF("mushaf_error_load", e.message.orEmpty())
        }
        while (secondsRemaining > 0) {
            delay(1000)
            secondsRemaining--
        }
    }

    LaunchedEffect(Unit) {
        var sebelum = 0
        snapshotFlow { gulir.value }.collect { v ->
            if (v == 0 && sebelum > 0 || v > sebelum && isNearBottom) onBar(true) else if (v > sebelum) onBar(false)
            sebelum = v
        }
    }

    fun tandaiDibaca() {
        if (secondsRemaining > 0 || !isNearBottom || hasAwardedCredit) return
        hasAwardedCredit = true
        val prefs = PreferenceManager(context)

        // Selalu catat sesi membaca untuk streak, apapun kondisinya
        val todayStr = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())
        val hour     = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val sessions = sp.getStringSet("reading_sessions", emptySet())?.toMutableSet() ?: mutableSetOf()
        // Format: "yyyyMMdd_HH_read" — pakai yyyyMMdd tanpa tanda hubung agar split("_") aman
        sessions.add("${todayStr}_${hour}_read")
        sp.edit { putStringSet("reading_sessions", sessions) }

        if (UnlockManager.isUnlockChallengeActive(prefs)) {
            // Sedang dalam unlock challenge: catat halaman untuk unlock, tidak dapat kredit waktu
            UnlockManager.recordPageRead(prefs)
        } else {
            // Normal: update statistik ayat
            CreditUtils.updateStatsOnly(context, verseCount = pageVerses.size)
        }
    }

    // Tinggi bar sistem dianggap tetap, supaya ayat tidak melompat saat bar disembunyikan
    val atas = WindowInsets.statusBarsIgnoringVisibility.asPaddingValues().calculateTopPadding()
    val bawah = WindowInsets.navigationBarsIgnoringVisibility.asPaddingValues().calculateBottomPadding()

    Box(Modifier.fillMaxSize().background(pageBg())) {
        val pesan = errorMessage
        Ganti(if (pesan != null) 2 else if (pageVerses.isEmpty()) 0 else 1) { keadaan -> Box(Modifier.fillMaxSize()) {
        if (keadaan == 2 && pesan != null) {
            Text(pesan, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.error, modifier = Modifier.align(Alignment.Center).padding(24.dp))
        } else if (keadaan == 0) {
            CircularProgressIndicator(Modifier.align(Alignment.Center))
        } else {
            Column(
                Modifier.fillMaxSize().verticalScroll(gulir)
                    .clickable(remember { MutableInteractionSource() }, indication = null, onClickLabel = LocaleManager.L("mushaf_toggle_bars")) { onBar(!bar) }
                    .padding(start = 20.dp, end = 20.dp, top = atas + 72.dp, bottom = bawah + 96.dp)
            ) {
                pageVerses.groupBy { it.surahId }.values.forEach { ayat ->
                    Text(
                        LocaleManager.LF("surah_format", ayat[0].surahName),
                        style = MaterialTheme.typography.titleLarge, color = greenAccent(), textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).semantics { heading() }
                    )
                    val gaya = AyatStyle.copy(fontSize = ukuran.sp, lineHeight = (ukuran * 2.15f).sp, textDirection = TextDirection.Rtl)
                    if (ayat[0].ayahId == 1 && ayat[0].surahId != 1 && ayat[0].surahId != 9) {
                        Text(bismillah, style = gaya.copy(textAlign = TextAlign.Center), modifier = Modifier.fillMaxWidth())
                    }
                    Text(teksAyat(ayat, greenAccent()), style = gaya.copy(textAlign = TextAlign.Justify), modifier = Modifier.fillMaxWidth())
                }
            }
        }
        } }

        AnimatedVisibility(bar, enter = slideInVertically { -it }, exit = slideOutVertically { -it }) {
            Row(Modifier.fillMaxWidth().background(cardBg()).padding(top = atas).height(64.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, LocaleManager.L("back")) }
                Column(Modifier.weight(1f)) {
                    Text(LocaleManager.LF("mushaf_page_number", page), style = MaterialTheme.typography.titleMedium, maxLines = 1)
                    Text(LocaleManager.LF("mushaf_juz_of", getJuzOfPage(page)), style = MaterialTheme.typography.bodyMedium, color = textSecC(), maxLines = 1)
                }
                fun ubahUkuran(baru: Int) { ukuran = baru; sp.edit { putInt("mushaf_font_size", baru) } }
                IconButton(onClick = { ubahUkuran(ukuran - LANGKAH_UKURAN) }, enabled = ukuran - LANGKAH_UKURAN in UKURAN_AYAT) { Icon(Icons.Default.TextDecrease, LocaleManager.L("mushaf_smaller")) }
                IconButton(onClick = { ubahUkuran(ukuran + LANGKAH_UKURAN) }, enabled = ukuran + LANGKAH_UKURAN in UKURAN_AYAT) { Icon(Icons.Default.TextIncrease, LocaleManager.L("mushaf_larger")) }
                var penanda by remember { mutableStateOf(bacaPenanda(sp)) }
                IconToggleButton(checked = page in penanda, onCheckedChange = {
                    penanda = if (it) penanda + page else penanda - page
                    sp.edit { putStringSet("mushaf_bookmarks", penanda.map(Int::toString).toSet()) }
                }) { Ganti(page in penanda) { Icon(if (it) Icons.Default.Bookmark else Icons.Default.BookmarkBorder, LocaleManager.L("mushaf_bookmark")) } }
            }
        }

        AnimatedVisibility(bar, Modifier.align(Alignment.BottomCenter), enter = slideInVertically { it }, exit = slideOutVertically { it }) {
            Row(Modifier.fillMaxWidth().background(cardBg()).padding(bottom = bawah).padding(horizontal = 8.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { onNav(page + 1) }, enabled = page < JUMLAH_HALAMAN) {
                    Icon(Icons.Default.ChevronLeft, LocaleManager.L("mushaf_next_page"))
                    if (page < JUMLAH_HALAMAN) Text("${page + 1}", style = MaterialTheme.typography.titleMedium)
                }
                Button(
                    onClick = ::tandaiDibaca,
                    enabled = !hasAwardedCredit && secondsRemaining == 0 && isNearBottom,
                    modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.buttonColors(disabledContainerColor = cardAltBg(), disabledContentColor = textPrimC())
                ) {
                    AnimatedVisibility(hasAwardedCredit) { Icon(Icons.Default.Check, contentDescription = null, Modifier.padding(end = 8.dp)) }
                    Ganti(if (hasAwardedCredit) "mushaf_finish" else if (!isNearBottom) "mushaf_scroll_down" else if (secondsRemaining > 0) "mushaf_reading" else "mushaf_read") {
                        Text(LocaleManager.LF(it, secondsRemaining), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                    }
                }
                TextButton(onClick = { onNav(page - 1) }, enabled = page > 1) {
                    if (page > 1) Text("${page - 1}", style = MaterialTheme.typography.titleMedium)
                    Icon(Icons.Default.ChevronRight, LocaleManager.L("mushaf_prev_page"))
                }
            }
        }
    }
}

// Di database tanda waqaf dipisah spasi; tanpa ini tandanya melayang di antara dua kata
private val SPASI_WAQAF = Regex("\\s+(?=[\u06D6-\u06DC])")

/** Ayat mengalir seperti di mushaf; nomornya di dalam tanda akhir ayat (U+06DD), yang digambar Amiri Quran melingkari angka. */
fun teksAyat(ayat: List<Verse>, warnaNomor: Color, sdk: Int = Build.VERSION.SDK_INT) = buildAnnotatedString {
    ayat.forEach { v ->
        append(v.text.replace(SPASI_WAQAF, ""))
        append('\u00A0')
        withStyle(SpanStyle(color = warnaNomor)) {
            val nomor = v.ayahId.toString().map { '\u0660' + (it - '0') }.joinToString("")
            // Android lama menggambar angkanya di samping U+06DD, bukan di dalamnya, jadi pakai kurung mushaf.
            // shortcut: hanya Android 7 dan 15 yang diuji; ubah batas 28 bila versi di antaranya terbukti lain
            append(if (sdk < 28) "\uFD3F$nomor\uFD3E" else "\u06DD$nomor")
        }
        append(' ')
    }
}
