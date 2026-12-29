package com.ungker.ungkeh

import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.activity.compose.BackHandler
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.automirrored.filled.MenuBook
import android.content.Context
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.edit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import com.ungker.ungkeh.data.PreferenceManager
import com.ungker.ungkeh.UnlockManager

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

@Composable
fun QuranScreen(onHideNavBar: (Boolean) -> Unit = {}) {
    val context  = LocalContext.current
    val dbHelper = remember(context) { QuranDatabaseHelper(context) }
    var showMushaf      by remember { mutableStateOf(false) }
    var showSambungAyat by remember { mutableStateOf(false) }

    when {
        showMushaf      -> MushafScreen(dbHelper = dbHelper, onBack = { showMushaf = false }, onHideNavBar = onHideNavBar)
        showSambungAyat -> SambungAyatScreen(dbHelper = dbHelper, onBack = { showSambungAyat = false }, onHideNavBar = onHideNavBar, isMushafTab = true)
        else -> QuranHubScreen(onMushaf = { showMushaf = true }, onSambungAyat = { showSambungAyat = true })
    }
}

@Composable
fun QuranHubScreen(onMushaf: () -> Unit, onSambungAyat: () -> Unit) {
    val context = LocalContext.current
    var readingStreak by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) { withContext(Dispatchers.IO) { readingStreak = getReadingStreak(context) } }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(modifier = Modifier.height(32.dp))
        Text(LocaleManager.L("mushaf_title"), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = textPrimC())
        Text(LocaleManager.L("mushaf_subtitle"), style = MaterialTheme.typography.bodyMedium, color = textSecC())
        Spacer(modifier = Modifier.height(20.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = if (readingStreak > 0) Color(0xFFFFF3E0) else cardBg()),
            elevation = CardDefaults.cardElevation(1.dp)
        ) {
            Row(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(52.dp).background(if (readingStreak > 0) Color(0xFFFFE0B2) else greenBgC(), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(if (readingStreak > 0) Icons.Default.LocalFireDepartment else Icons.AutoMirrored.Filled.MenuBook, null, tint = if (readingStreak > 0) Color(0xFFE65100) else greenAccent(), modifier = Modifier.size(20.dp))
                        if (readingStreak > 0) Text("$readingStreak", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = Color(0xFFE65100))
                    }
                }
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(if (readingStreak > 0) LocaleManager.LF("home_streak_days", readingStreak) else LocaleManager.L("quran_streak_start"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = if (readingStreak > 0) Color(0xFFE65100) else textPrimC())
                    Text(if (readingStreak > 0) LocaleManager.L("quran_streak_desc") else LocaleManager.L("quran_streak_start_desc"), style = MaterialTheme.typography.bodySmall, color = textSecC())
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Card(modifier = Modifier.fillMaxWidth().clickable { onMushaf() }, colors = CardDefaults.cardColors(containerColor = cardBg()), shape = RoundedCornerShape(24.dp), elevation = CardDefaults.cardElevation(2.dp)) {
            Row(modifier = Modifier.padding(24.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(64.dp).background(greenBgC(), RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) { Icon(Icons.AutoMirrored.Filled.MenuBook, null, tint = greenAccent(), modifier = Modifier.size(32.dp)) }
                Spacer(modifier = Modifier.width(20.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(LocaleManager.L("mushaf_page_title"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = textPrimC())
                    Text(LocaleManager.L("mushaf_read_desc"), style = MaterialTheme.typography.bodySmall, color = textSecC())
                }
                Icon(Icons.Default.ChevronRight, null, tint = greenAccent())
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Card(modifier = Modifier.fillMaxWidth().clickable { onSambungAyat() }, colors = CardDefaults.cardColors(containerColor = cardBg()), shape = RoundedCornerShape(24.dp), elevation = CardDefaults.cardElevation(2.dp)) {
            Row(modifier = Modifier.padding(24.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(64.dp).background(Color(0xFFFFF3E0), RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) { Icon(Icons.Default.Extension, null, tint = Color(0xFFE65100), modifier = Modifier.size(32.dp)) }
                Spacer(modifier = Modifier.width(20.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(LocaleManager.L("mushaf_puzzle"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = textPrimC())
                    Text(LocaleManager.L("mushaf_puzzle_desc"), style = MaterialTheme.typography.bodySmall, color = textSecC())
                }
                Icon(Icons.Default.ChevronRight, null, tint = Color(0xFFE65100))
            }
        }
    }
}

@Composable
fun MushafScreen(dbHelper: QuranDatabaseHelper, onBack: () -> Unit, onHideNavBar: (Boolean) -> Unit = {}) {
    var selectedPage by remember { mutableIntStateOf(-1) }
    var navForward by remember { mutableStateOf(true) }

    LaunchedEffect(selectedPage) {
        onHideNavBar(selectedPage != -1)
    }

    // Tanpa ini tombol Back menutup aplikasi
    BackHandler { if (selectedPage != -1) selectedPage = -1 else onBack() }

    if (selectedPage != -1) {
        AnimatedContent(targetState = selectedPage, transitionSpec = {
            if (navForward) (slideInHorizontally { -it } + fadeIn()).togetherWith(slideOutHorizontally { it } + fadeOut())
            else (slideInHorizontally { it } + fadeIn()).togetherWith(slideOutHorizontally { -it } + fadeOut())
        }, label = "Page") { animatedPage ->
            MushafPageReader(
                page = animatedPage,
                dbHelper = dbHelper,
                onBack = { selectedPage = -1 },
                onNav = { newPage -> navForward = newPage > selectedPage; selectedPage = newPage }
            )
        }
    } else {
        MushafPagePicker(onBack = onBack, onOpenPage = { selectedPage = it })
    }
}

@Composable
private fun PillLabel(icon: ImageVector, text: String, color: Color) {
    Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = color, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(text, style = MaterialTheme.typography.labelMedium, color = color, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun MushafPagePicker(onBack: () -> Unit, onOpenPage: (Int) -> Unit) {
    val context = LocalContext.current
    val sp = remember { context.getSharedPreferences("UNGKER_PREF", Context.MODE_PRIVATE) }
    var bookmarks by remember { mutableStateOf(sp.getStringSet("mushaf_bookmarks", emptySet())?.mapNotNull { it.toIntOrNull() }?.toSet() ?: emptySet()) }
    var lastPage  by remember { mutableIntStateOf(sp.getInt("mushaf_last_page", -1)) }
    var searchQuery by remember { mutableStateOf("") }

    val filteredPages = remember(searchQuery) {
        val q = searchQuery.trim()
        if (q.isBlank()) (1..604).toList()
        else (1..604).filter { it.toString().startsWith(q) }
    }

    Column(modifier = Modifier.fillMaxSize().background(pageBg()).navigationBarsPadding()) {
        Row(modifier = Modifier.fillMaxWidth().padding(start = 4.dp, top = 12.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = textPrimC()) }
            Text(LocaleManager.L("mushaf_page_title"), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = textPrimC(), modifier = Modifier.weight(1f))
            
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (lastPage != -1) {
                    Surface(onClick = { onOpenPage(lastPage) }, shape = RoundedCornerShape(10.dp), color = Color(0xFFFFF3E0)) {
                        PillLabel(Icons.Default.History, LocaleManager.LF("mushaf_continue_page_btn", lastPage), Color(0xFFE65100))
                    }
                }
                if (bookmarks.isNotEmpty()) {
                    Surface(onClick = { onOpenPage(bookmarks.max()) }, shape = RoundedCornerShape(10.dp), color = greenBgC()) {
                        PillLabel(Icons.Default.Bookmark, LocaleManager.L("mushaf_bookmark"), greenAccent())
                    }
                }
            }
        }
        OutlinedTextField(value = searchQuery, onValueChange = { searchQuery = it.take(10) }, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), placeholder = { Text(LocaleManager.L("mushaf_search_placeholder"), color = textMutC()) }, leadingIcon = { Icon(Icons.Default.Search, null, tint = textSecC()) }, singleLine = true, shape = RoundedCornerShape(14.dp))
        LazyVerticalGrid(columns = GridCells.Fixed(4), modifier = Modifier.weight(1f), contentPadding = PaddingValues(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            var lastJuz = -1
            filteredPages.forEach { pageNum ->
                val pageJuz = getJuzOfPage(pageNum)
                if (searchQuery.isBlank() && pageJuz != lastJuz && JUZ_PAGE_START.contains(pageNum)) {
                    lastJuz = pageJuz
                    item(key = "sep_$pageJuz", span = { GridItemSpan(4) }) {
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            HorizontalDivider(modifier = Modifier.weight(1f), color = dividerC())
                            Surface(color = greenAccent(), shape = RoundedCornerShape(20.dp), modifier = Modifier.padding(horizontal = 10.dp)) {
                                Text(text = LocaleManager.LF("mushaf_juz_of", pageJuz), modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp), color = MaterialTheme.colorScheme.onPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            HorizontalDivider(modifier = Modifier.weight(1f), color = dividerC())
                        }
                    }
                }
                val isBookmarked = bookmarks.contains(pageNum)
                item(key = "p_$pageNum") {
                    Card(modifier = Modifier.fillMaxWidth().aspectRatio(1f).clickable { onOpenPage(pageNum) }, colors = CardDefaults.cardColors(containerColor = if (isBookmarked) greenBgC() else cardBg()), shape = RoundedCornerShape(12.dp), border = BorderStroke(if (isBookmarked) 2.dp else 1.dp, if (isBookmarked) greenAccent() else borderC())) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                if (isBookmarked) Icon(Icons.Default.Bookmark, null, tint = greenAccent(), modifier = Modifier.size(12.dp))
                                Text(LocaleManager.L("mushaf_page_label"), fontSize = 10.sp, color = if (isBookmarked) greenAccent() else textSecC())
                                Text(pageNum.toString(), fontWeight = FontWeight.Bold, color = if (isBookmarked) greenAccent() else textPrimC())
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MushafPageReader(page: Int, dbHelper: QuranDatabaseHelper, onBack: () -> Unit, onNav: (Int) -> Unit) {
    val context = LocalContext.current
    val sp = remember { context.getSharedPreferences("UNGKER_PREF", Context.MODE_PRIVATE) }
    var pageVerses by remember { mutableStateOf<List<Verse>>(emptyList()) }
    var isPageLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val scrollState = rememberLazyListState()

    var secondsRemaining by remember(page) { mutableIntStateOf(45) }
    var hasAwardedCredit by remember(page) { mutableStateOf(false) }

    val isNearBottom by remember {
        derivedStateOf {
            val layoutInfo = scrollState.layoutInfo
            val totalItemsCount = layoutInfo.totalItemsCount
            val lastVisibleItemIndex = (layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) + 1
            lastVisibleItemIndex >= totalItemsCount - 1 && totalItemsCount > 0
        }
    }

    LaunchedEffect(page) {
        isPageLoading = true
        errorMessage = null
        // Auto bookmark current page
        sp.edit { putInt("mushaf_last_page", page) }
        
        withContext(Dispatchers.IO) {
            try {
                val list = dbHelper.getVersesByPage(page)
                if (list.isEmpty()) {
                    withContext(Dispatchers.Main) { 
                        errorMessage = LocaleManager.L("mushaf_error_empty")
                        isPageLoading = false 
                    }
                } else {
                    withContext(Dispatchers.Main) { 
                        pageVerses = list
                        isPageLoading = false 
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    errorMessage = LocaleManager.LF("mushaf_error_load", e.message.orEmpty())
                    isPageLoading = false
                }
            }
        }

        secondsRemaining = 45
        while(secondsRemaining > 0) {
            delay(1000)
            secondsRemaining--
        }
    }

    var bookmarks by remember { mutableStateOf(sp.getStringSet("mushaf_bookmarks", emptySet())?.mapNotNull { it.toIntOrNull() }?.toSet() ?: emptySet()) }
    val isBookmarked = bookmarks.contains(page)
    fun toggleBookmark() {
        val newSet = if (isBookmarked) bookmarks - page else bookmarks + page
        bookmarks = newSet; sp.edit {putStringSet("mushaf_bookmarks", newSet.map { it.toString() }.toSet())}
    }

    Scaffold(
        containerColor = pageBg(),
        topBar = {
            Row(modifier = Modifier.fillMaxWidth().background(cardBg()).padding(horizontal = 4.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onBack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = textPrimC()) }
                Column(modifier = Modifier.weight(1f)) { 
                    Text(LocaleManager.LF("mushaf_page_number", page), fontWeight = FontWeight.Bold, color = textPrimC())
                    Text(LocaleManager.LF("mushaf_juz_of", getJuzOfPage(page)), style = MaterialTheme.typography.bodySmall, color = greenAccent())
                }
                IconButton(onClick = { if (page > 1) onNav(page - 1) }, enabled = page > 1) { Icon(Icons.Default.ChevronLeft, LocaleManager.L("mushaf_prev_page"), tint = if (page > 1) greenAccent() else textMutC()) }
                IconButton(onClick = { if (page < 604) onNav(page + 1) }, enabled = page < 604) { Icon(Icons.Default.ChevronRight, LocaleManager.L("mushaf_next_page"), tint = if (page < 604) greenAccent() else textMutC()) }
                IconButton(onClick = { toggleBookmark() }) { Icon(if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder, LocaleManager.L("mushaf_bookmark"), tint = if (isBookmarked) greenAccent() else textSecC()) }
            }
        },
        bottomBar = {
            val juzIdx = JUZ_PAGE_START.indexOfLast { it <= page }
            val juzStart = if (juzIdx == -1) 1 else JUZ_PAGE_START[juzIdx]
            val juzEnd = if (juzIdx != -1 && juzIdx < JUZ_PAGE_START.size - 1) JUZ_PAGE_START[juzIdx + 1] - 1 else 604
            val juzProgress = (page - juzStart).toFloat() / (juzEnd - juzStart).coerceAtLeast(1).toFloat()
            val currentJuz = if (juzIdx == -1) 1 else juzIdx + 1

            Surface(
                modifier = Modifier.fillMaxWidth().height(80.dp),
                color = cardBg(),
                tonalElevation = 8.dp,
                shadowElevation = 8.dp,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(LocaleManager.LF("mushaf_progress_juz", currentJuz), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = textPrimC())
                            Spacer(Modifier.weight(1f))
                            Text("${(juzProgress * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = greenAccent(), fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(8.dp))
                        Box(modifier = Modifier.fillMaxWidth().height(10.dp).background(trackBg(), RoundedCornerShape(5.dp))) {
                            Box(modifier = Modifier.fillMaxWidth(juzProgress).fillMaxHeight().background(
                                Brush.horizontalGradient(listOf(Color(0xFF52B788), Color(0xFF2D6A4F))),
                                RoundedCornerShape(5.dp)
                            ))
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(LocaleManager.LF("mushaf_page_of", page, juzEnd), style = MaterialTheme.typography.labelSmall, color = textSecC())
                    }
                }
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    if (secondsRemaining == 0 && isNearBottom && !hasAwardedCredit) {
                        hasAwardedCredit = true
                        val prefs = PreferenceManager(context) // Get PreferenceManager instance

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
                },
                containerColor = if (hasAwardedCredit || (secondsRemaining == 0 && isNearBottom)) greenAccent() else cardAltBg(),
                contentColor = if (hasAwardedCredit || (secondsRemaining == 0 && isNearBottom)) MaterialTheme.colorScheme.onPrimary else textPrimC(),
                icon = { Icon(if (hasAwardedCredit) Icons.Default.Check else if (!isNearBottom) Icons.Default.KeyboardArrowDown else Icons.Default.Star, null) },
                text = {
                    Text(
                        if (hasAwardedCredit) LocaleManager.L("mushaf_finish")
                        else if (!isNearBottom) LocaleManager.L("mushaf_scroll_down")
                        else if (secondsRemaining > 0) "${LocaleManager.L("mushaf_reading")} ($secondsRemaining)"
                        else LocaleManager.L("mushaf_read"),
                        fontWeight = FontWeight.Bold
                    )
                },
                modifier = Modifier.offset(y = (-10).dp).navigationBarsPadding()
            )
        }
    ) { innerPadding ->
        if (isPageLoading) {
            Box(Modifier.fillMaxSize().padding(innerPadding), Alignment.Center) { 
                CircularProgressIndicator(color = greenAccent()) 
            }
        } else if (errorMessage != null) {
            Box(Modifier.fillMaxSize().padding(innerPadding).padding(24.dp), Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Warning, null, tint = Color.Red, modifier = Modifier.size(48.dp))
                    Spacer(Modifier.height(16.dp))
                    Text(
                        errorMessage!!,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.Red,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(24.dp))
                    Button(
                        onClick = { onBack() },
                        colors = ButtonDefaults.buttonColors(containerColor = greenAccent())
                    ) {
                        Text(LocaleManager.L("mushaf_back"))
                    }
                }
            }
        } else {
            LazyColumn(
                state = scrollState,
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                itemsIndexed(pageVerses) { _, verse ->
                    Text(text = verse.text, style = AyatStyle.copy(textAlign = TextAlign.Right, color = textPrimC()), modifier = Modifier.fillMaxWidth())
                    Surface(color = greenBgC(), shape = CircleShape, modifier = Modifier.padding(top = 8.dp)) { Text("${verse.surahName} : ${verse.ayahId}", modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall, color = greenAccent()) }
                    HorizontalDivider(modifier = Modifier.padding(top = 16.dp), color = dividerC())
                }
            }
        }
    }
}
