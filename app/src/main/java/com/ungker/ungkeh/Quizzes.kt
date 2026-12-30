package com.ungker.ungkeh

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.activity.compose.BackHandler
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.key
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

data class SambungQuizState(
    val surahName: String = "",
    val verses   : List<String> = emptyList(),
    val totalQ   : Int = 0,
    val isMushafTab: Boolean = false 
)

private const val QUIZ_AUTOCHECK_DELAY_MS    = 500L
private const val QUIZ_NEXT_QUESTION_DELAY_MS = 1_200L

@Composable
fun StableFlowLayout(
    modifier: Modifier = Modifier,
    hSpacing: Dp = 0.dp,
    vSpacing: Dp = 0.dp,
    arabRtl: Boolean = false,
    centered: Boolean = false,
    content: @Composable () -> Unit
) {
    Layout(
        modifier = modifier,
        content = content
    ) { measurables, constraints ->
        val placeables = measurables.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
        val hSpacingPx = hSpacing.roundToPx()
        val vSpacingPx = vSpacing.roundToPx()

        val rows = mutableListOf<List<androidx.compose.ui.layout.Placeable>>()
        val rowWidths = mutableListOf<Int>()
        val rowHeights = mutableListOf<Int>()

        var currentRow = mutableListOf<androidx.compose.ui.layout.Placeable>()
        var currentRowWidth = 0
        var currentRowHeight = 0

        placeables.forEach { placeable ->
            val spacing = if (currentRow.isEmpty()) 0 else hSpacingPx
            if (currentRowWidth + placeable.width + spacing > constraints.maxWidth && currentRow.isNotEmpty()) {
                rows.add(currentRow)
                rowWidths.add(currentRowWidth)
                rowHeights.add(currentRowHeight)
                currentRow = mutableListOf()
                currentRowWidth = 0
                currentRowHeight = 0
            }

            if (currentRow.isNotEmpty()) {
                currentRowWidth += hSpacingPx
            }
            currentRow.add(placeable)
            currentRowWidth += placeable.width
            currentRowHeight = maxOf(currentRowHeight, placeable.height)
        }

        if (currentRow.isNotEmpty()) {
            rows.add(currentRow)
            rowWidths.add(currentRowWidth)
            rowHeights.add(currentRowHeight)
        }

        val totalHeight = rowHeights.sum() + (if (rows.isEmpty()) 0 else (rows.size - 1) * vSpacingPx)
        layout(constraints.maxWidth, totalHeight.coerceAtLeast(constraints.minHeight)) {
            var y = 0
            rows.forEachIndexed { index, row ->
                var x = if (centered) {
                    (constraints.maxWidth - rowWidths[index]) / 2
                } else if (arabRtl) {
                    constraints.maxWidth
                } else {
                    0
                }
                
                if (arabRtl) {
                    row.forEach { placeable ->
                        x -= placeable.width
                        placeable.place(x, y)
                        x -= hSpacingPx
                    }
                } else {
                    row.forEach { placeable ->
                        placeable.place(x, y)
                        x += placeable.width + hSpacingPx
                    }
                }
                y += rowHeights[index] + vSpacingPx
            }
        }
    }
}

@Composable
fun SambungAyatScreen(
    dbHelper : QuranDatabaseHelper,
    onBack   : () -> Unit,
    isMushafTab: Boolean = false 
) {
    var quizState by remember { mutableStateOf<SambungQuizState?>(null) }

    BackHandler { if (quizState != null) quizState = null else onBack() }

    AnimatedContent(quizState, transitionSpec = { geser(maju = targetState != null) }, label = "Kuis") { kuis ->
        if (kuis == null) QuizSetup(dbHelper, onBack = onBack, isMushafTab = isMushafTab) { quizState = it }
        else SambungQuizPlay(kuis, dbHelper, onBack = { quizState = null })
    }
}

@Composable
fun QuizSetup(
    dbHelper: QuranDatabaseHelper,
    onBack: () -> Unit,
    isMushafTab: Boolean,
    onStart: (SambungQuizState) -> Unit
) {
    var surahs by remember { mutableStateOf(emptyList<ChapterMeta>()) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedSurah by remember { mutableStateOf<ChapterMeta?>(null) }
    BackHandler(enabled = selectedSurah != null) { selectedSurah = null }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            surahs = dbHelper.getAllChaptersMeta()
        }
    }

    val filteredSurahs = remember(searchQuery, surahs) {
        surahs.filter { 
            it.nameLatin.contains(searchQuery, ignoreCase = true) || 
            it.id.toString() == searchQuery 
        }
    }

    val surah = selectedSurah
    Column(Modifier.fillMaxSize().background(pageBg()).statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { if (surah != null) selectedSurah = null else onBack() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = LocaleManager.L("back"))
            }
            Ganti(surah?.nameLatin ?: LocaleManager.L("quiz_select_surah")) { Text(it, style = MaterialTheme.typography.titleLarge) }
        }
        AnimatedContent(surah, transitionSpec = { geser(maju = targetState != null) }, label = "Surah") { dipilih -> Column {
            if (dipilih != null) {
                QuizConfig(dipilih, isMushafTab = isMushafTab, onStart = onStart)
                return@Column
            }
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(LocaleManager.L("quiz_search_placeholder")) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                shape = MaterialTheme.shapes.medium,
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true
            )
            LazyColumn(
                modifier = Modifier.fillMaxSize().imePadding(),
                contentPadding = PaddingValues(top = 8.dp, bottom = 8.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding())
            ) {
                items(filteredSurahs, key = { it.id }) { BarisSurah(it, Modifier.animateItem()) { selectedSurah = it } }
                if (filteredSurahs.isEmpty() && surahs.isNotEmpty()) {
                    item { Text(LocaleManager.L("quiz_not_found"), color = textSecC(), modifier = Modifier.padding(20.dp)) }
                }
            }
        } }
    }
}

@Composable
private fun BarisSurah(surah: ChapterMeta, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 64.dp).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("${surah.id}", style = MaterialTheme.typography.titleMedium, color = greenAccent(), modifier = Modifier.width(44.dp))
        Column(Modifier.weight(1f)) {
            Text(surah.nameLatin, style = MaterialTheme.typography.titleMedium)
            Text(LocaleManager.LF("quiz_verse_count", surah.verseCount), style = MaterialTheme.typography.bodyMedium, color = textSecC())
        }
        Text(surah.name, style = AyatStyle.copy(fontSize = 22.sp, lineHeight = 44.sp))
    }
}

@Composable
fun QuizConfig(
    surah: ChapterMeta,
    isMushafTab: Boolean,
    onStart: (SambungQuizState) -> Unit
) {
    var fromInput by remember { mutableStateOf("1") }
    var toInput   by remember { mutableStateOf("${surah.verseCount}") }
    var jumlahSoal by remember { mutableIntStateOf(10) }
    var errorMsg   by remember { mutableStateOf<String?>(null) }
    
    val rangeMax = surah.verseCount
    val currentFrom = fromInput.toIntOrNull() ?: 1
    val currentTo = toInput.toIntOrNull() ?: rangeMax
    val availableAyahCount = (currentTo - currentFrom + 1).coerceAtLeast(0)

    LaunchedEffect(currentFrom, currentTo, jumlahSoal) {
        if (currentFrom < 1 || currentFrom > rangeMax) {
            errorMsg = LocaleManager.LF("quiz_error_range", rangeMax)
        } else if (currentTo < currentFrom) {
            errorMsg = LocaleManager.L("quiz_error_order")
        } else if (currentTo > rangeMax) {
            errorMsg = LocaleManager.LF("quiz_error_max", rangeMax)
        } else if (jumlahSoal > availableAyahCount) {
            errorMsg = LocaleManager.LF("quiz_error_count", availableAyahCount)
        } else {
            errorMsg = null
        }
    }

    Column(
        Modifier.fillMaxSize().imePadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        Text(LocaleManager.L("quiz_config_tip"), style = MaterialTheme.typography.bodyLarge, color = textSecC())

        Spacer(Modifier.height(32.dp))
        Text(LocaleManager.L("quiz_verse_range"), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(
                Triple("quiz_from_ayah", fromInput) { v: String -> fromInput = v },
                Triple("quiz_to_ayah", toInput) { v: String -> toInput = v },
            ).forEach { (label, isi, ubah) ->
                OutlinedTextField(
                    value = isi,
                    onValueChange = { if (it.length <= 3) ubah(it.filter { c -> c.isDigit() }) },
                    label = { Text(LocaleManager.L(label)) },
                    modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.medium,
                    singleLine = true,
                    isError = errorMsg != null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
        }

        Spacer(Modifier.height(32.dp))
        Text(LocaleManager.L("quiz_question_count"), style = MaterialTheme.typography.titleMedium)
        if (availableAyahCount > 0) {
            Text(LocaleManager.LF("quiz_available_verses", availableAyahCount), style = MaterialTheme.typography.bodyMedium, color = textSecC())
        }
        Spacer(Modifier.height(8.dp))

        val durations = remember(availableAyahCount) {
            val defaults = listOf(5, 10, 15, 20)
            val possible = defaults.filter { it <= availableAyahCount }.toMutableList()
            if (!possible.contains(availableAyahCount) && availableAyahCount in 1..25) {
                possible.add(availableAyahCount)
            }
            if (possible.isEmpty() && availableAyahCount > 0) possible.add(availableAyahCount)
            possible.sorted().distinct()
        }

        LaunchedEffect(durations) {
            if (durations.isNotEmpty() && !durations.contains(jumlahSoal)) {
                jumlahSoal = durations.last()
            }
        }

        StableFlowLayout(hSpacing = 8.dp, modifier = Modifier.fillMaxWidth()) {
            durations.forEach { num ->
                FilterChip(
                    selected = jumlahSoal == num,
                    onClick = { jumlahSoal = num },
                    label = { Text(LocaleManager.LF("quiz_question_option", num), style = MaterialTheme.typography.titleMedium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = greenAccent(),
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            }
        }

        Ganti(errorMsg) {
            if (it != null) Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 16.dp))
        }

        Spacer(Modifier.height(32.dp))
        Button(
            onClick = {
                onStart(SambungQuizState(
                    surahName = surah.name,
                    totalQ    = jumlahSoal,
                    isMushafTab = isMushafTab
                ).copy(
                    verses = listOf("__CONFIG__", surah.id.toString(), currentFrom.toString(), currentTo.toString(), jumlahSoal.toString())
                ))
            },
            modifier = TombolPenuh,
            shape = MaterialTheme.shapes.medium,
            enabled = errorMsg == null && fromInput.isNotBlank() && toInput.isNotBlank()
        ) {
            Text(LocaleManager.L("quiz_start_button"), style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
fun SambungQuizPlay(
    state    : SambungQuizState,
    dbHelper : QuranDatabaseHelper,
    onBack   : () -> Unit,
    onFinish : () -> Unit = onBack
) {
    var verses   by remember { mutableStateOf(state.verses) }
    var isLoading by remember { mutableStateOf(verses.firstOrNull() == "__CONFIG__") }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        if (verses.firstOrNull() == "__CONFIG__") {
            val surahId  = verses.getOrNull(1)?.toIntOrNull() ?: 1
            val fromAyah = verses.getOrNull(2)?.toIntOrNull() ?: 1
            val toAyah   = verses.getOrNull(3)?.toIntOrNull() ?: Int.MAX_VALUE
            val count    = verses.getOrNull(4)?.toIntOrNull() ?: 10
            withContext(Dispatchers.IO) {
                val (_, v) = dbHelper.getQuizVerses(surahId, fromAyah, toAyah,
                    count)
                withContext(Dispatchers.Main) {
                    verses   = v
                    isLoading = false
                }
            }
        }
    }

    var currentIdx   by remember { mutableIntStateOf(0) }
    var score        by remember { mutableIntStateOf(0) }
    var isFinished   by remember { mutableStateOf(false) }
    var isSuccess    by remember { mutableStateOf(false) }
    var isError      by remember { mutableStateOf(false) }

    // 0 memuat, 1 kosong, 2 selesai, 3 bermain
    Ganti(if (isLoading) 0 else if (verses.isEmpty()) 1 else if (isFinished) 2 else 3) { tahap ->
        if (tahap == 0) {
            Box(Modifier.fillMaxSize().background(pageBg()), Alignment.Center) { CircularProgressIndicator() }
            return@Ganti
        }

        if (tahap == 1) {
            Column(Modifier.fillMaxSize().background(pageBg()).padding(24.dp), verticalArrangement = Arrangement.Center) {
                Text(LocaleManager.L("quiz_no_verses"), style = MaterialTheme.typography.headlineSmall)
                Text(LocaleManager.L("quiz_no_verses_desc"), style = MaterialTheme.typography.bodyLarge, color = textSecC())
                Spacer(Modifier.height(24.dp))
                Button(onClick = onBack, modifier = TombolPenuh, shape = MaterialTheme.shapes.medium) {
                    Text(LocaleManager.L("mushaf_back"), style = MaterialTheme.typography.titleMedium)
                }
            }
            return@Ganti
        }

        if (tahap == 2) {
            val lulus = score >= verses.size * 0.7
            val latar = if (lulus) MaterialTheme.colorScheme.primary else Waktu.DZUHUR.warna
            val teks = if (lulus) MaterialTheme.colorScheme.onPrimary else Waktu.DZUHUR.diAtasnya
            CompositionLocalProvider(LocalContentColor provides teks) {
                Column(Modifier.fillMaxSize().background(latar).safeDrawingPadding().padding(24.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                        Text(LocaleManager.L(if (lulus) "quiz_amazing" else "quiz_keep_practicing"), style = MaterialTheme.typography.displayMedium)
                        Spacer(Modifier.height(8.dp))
                        Text(LocaleManager.LF("quiz_result_correct", score, verses.size), style = MaterialTheme.typography.titleLarge)
                        if (state.isMushafTab) Text(LocaleManager.L("quiz_training_mode"), style = MaterialTheme.typography.bodyLarge)
                    }
                    Button(
                        onClick = onFinish,
                        colors = ButtonDefaults.buttonColors(containerColor = teks, contentColor = latar),
                        modifier = TombolPenuh,
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Text(LocaleManager.L("quiz_done"), style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
            return@Ganti
        }

        val view = LocalView.current
        Column(Modifier.fillMaxSize().background(pageBg()).statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 20.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = LocaleManager.L("back")) }
                Column(Modifier.weight(1f)) {
                    Text(LocaleManager.LF("surah_format", state.surahName), style = MaterialTheme.typography.titleLarge)
                    Text(LocaleManager.LF("quiz_question_num", currentIdx + 1, verses.size), style = MaterialTheme.typography.bodyMedium, color = textSecC())
                }
            }
            val progress by animateFloatAsState((currentIdx + if (isSuccess) 1 else 0).toFloat() / verses.size, label = "progress")
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp).height(6.dp),
                trackColor = trackBg()
            )

            Ganti(currentIdx, Modifier.weight(1f), gerak = { geser(maju = true) }) { soal -> Column(Modifier.fillMaxSize()) {
                val lulus = isSuccess || soal < currentIdx // soal yang sedang meninggalkan layar tetap bertanda benar
                val correctWords = remember(soal, verses) {
                    verses[soal].split(Regex("\\s+"))
                        .map { it.trim() }
                        .filter { token ->
                            token.any { c -> c.code in 0x0621..0x063A || c.code in 0x0641..0x064A || c.code in 0x0671..0x06D3 }
                        }
                }
                val shuffledWords = remember(soal, verses) { correctWords.shuffled() }
                val selectedWords = remember(soal, verses) { mutableStateListOf<String>() }
                val availableWords = remember(soal, verses) { mutableStateListOf<String>().apply { addAll(shuffledWords) } }

                LaunchedEffect(selectedWords.size) {
                    if (selectedWords.size == correctWords.size && correctWords.isNotEmpty() && !isSuccess && !isError) {
                        delay(QUIZ_AUTOCHECK_DELAY_MS)
                        val benar = selectedWords.toList() == correctWords
                        view.getarHasil(benar)
                        if (benar) {
                            isSuccess = true
                            score++

                            if (!state.isMushafTab) {
                                CreditUtils.addCredit(context, 60_000L, verseCount = 1)
                            }

                            delay(QUIZ_NEXT_QUESTION_DELAY_MS)
                            if (currentIdx < verses.size - 1) {
                                currentIdx++
                                isSuccess = false
                            } else {
                                isFinished = true
                            }
                        } else {
                            isError = true
                        }
                    }
                }

                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp)) {
                    Text(
                        LocaleManager.L(if (lulus) "quiz_correct" else if (isError) "lock_puzzle_error" else "quiz_instruction"),
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (lulus) greenAccent() else if (isError) MaterialTheme.colorScheme.error else textSecC(),
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                    Spacer(Modifier.height(12.dp))
                    Box(Modifier.fillMaxWidth().heightIn(min = 148.dp).background(cardAltBg(), MaterialTheme.shapes.large).padding(12.dp)) {
                        if (selectedWords.isEmpty()) {
                            Text(
                                LocaleManager.L("quiz_tap_hint"), color = textSecC(), textAlign = TextAlign.Center,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                        UbinUbin(selectedWords, susunan = true, benar = { i, word -> if (isError || lulus) word == correctWords[i] else null }) { i ->
                            // Mengubah susunan saat jeda "benar" akan membatalkan perpindahan soal
                            if (!lulus) {
                                availableWords.add(selectedWords.removeAt(i))
                                isError = false
                            }
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                    UbinUbin(availableWords, susunan = false) { i -> selectedWords.add(availableWords.removeAt(i)) }
                }

                AnimatedVisibility(isError) {
                    Button(
                        onClick = {
                            availableWords.clear()
                            availableWords.addAll(shuffledWords)
                            selectedWords.clear()
                            isError = false
                        },
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp).then(TombolPenuh),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Text(LocaleManager.L("quiz_try_again"), style = MaterialTheme.typography.titleMedium)
                    }
                }
            } }
        }
    }
}

/**
 * Ubin kata untuk Susun Ayat dan layar kunci; sisanya meluncur mengisi tempat saat satu ubin diambil.
 * [susunan] dibaca dari kanan. [benar] null berarti belum diperiksa.
 */
@Composable
fun UbinUbin(kata: List<String>, susunan: Boolean, benar: (Int, String) -> Boolean? = { _, _ -> null }, onAmbil: (Int) -> Unit) {
    StableFlowLayout(Modifier.fillMaxWidth(), hSpacing = 8.dp, vSpacing = 8.dp, arabRtl = susunan, centered = !susunan) {
        val muncul = mutableMapOf<String, Int>()
        kata.forEachIndexed { i, word ->
            // Kata yang sama bisa muncul dua kali dalam satu ayat
            val ke = (muncul[word] ?: 0) + 1
            muncul[word] = ke
            key(word, ke) { UbinKata(word, benar(i, word), susunan) { onAmbil(i) } }
        }
    }
}

@Composable
private fun UbinKata(word: String, benar: Boolean?, dariKanan: Boolean, onClick: () -> Unit) {
    val tanda by animateColorAsState(when (benar) {
        true -> MaterialTheme.colorScheme.primary
        false -> MaterialTheme.colorScheme.error
        null -> borderC()
    }, label = "tanda")
    val masuk = remember { Animatable(0f) }
    LaunchedEffect(Unit) { masuk.animateTo(1f, tween(180)) }
    Surface(onClick = onClick, modifier = Modifier.meluncur(dariKanan).graphicsLayer { alpha = masuk.value; scaleX = 0.8f + 0.2f * masuk.value; scaleY = scaleX }, color = cardBg(), contentColor = textPrimC(), shape = MaterialTheme.shapes.medium, border = BorderStroke(if (benar == null) 1.dp else 2.dp, tanda)) {
        Row(Modifier.padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            if (benar != null) Icon(
                if (benar) Icons.Default.Check else Icons.Default.Close,
                contentDescription = LocaleManager.L(if (benar) "lock_word_right" else "lock_word_wrong"),
                tint = tanda,
                modifier = Modifier.padding(end = 6.dp).size(20.dp)
            )
            Text(word, style = AyatStyle.copy(fontSize = 24.sp, lineHeight = 52.sp))
        }
    }
}

fun View.getarHasil(benar: Boolean) {
    performHapticFeedback(
        if (Build.VERSION.SDK_INT >= 30) (if (benar) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.REJECT)
        else if (benar) HapticFeedbackConstants.VIRTUAL_KEY else HapticFeedbackConstants.LONG_PRESS
    )
}
