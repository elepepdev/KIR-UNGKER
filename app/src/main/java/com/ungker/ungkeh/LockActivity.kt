package com.ungker.ungkeh

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.view.WindowCompat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ─── Status pencocokan huruf Arab per karakter ────────────────────────────────
enum class CharMatchStatus {
    EXACT,    // huruf cocok persis          → hijau tua
    PHONETIC, // substitusi fonetik oleh STT → kuning
    SKIP,     // kata dilewati user (gap)    → merah
    MISS      // belum terdeteksi            → hitam
}

object TimerConstants {
    const val GAME_COOLDOWN_MS      = 2L * 60 * 1000   // 2 menit cooldown game
    const val GAME_CREDIT_MS        = 2L * 60 * 1000   // +2 menit credit dari game
    const val VOICE_CREDIT_MS       = 5L * 60 * 1000   // +5 menit credit dari suara
    const val AUTOCHECK_DELAY_MS     = 600L             // delay cek otomatis setelah semua kata dipilih
    const val FINISH_DELAY_MS        = 2_000L          // delay sebelum finish setelah sukses
    const val AUTOSUBMIT_DELAY_MS    = 800L             // auto-submit setelah speaking benar
    const val STT_ERROR_SHORT_DELAY  = 150L             // retry delay untuk error ringan
    const val STT_ERROR_LONG_DELAY   = 1000L            // retry delay untuk error berat
    const val STT_RESTART_DELAY      = 800L             // restart STT setelah results
    const val PARTIAL_DEBOUNCE_MS    = 150L             // debounce partial speech results
}

val PHONETIC_SUBSTITUTIONS: Map<Char, Set<Char>> = mapOf(
    'ث' to setOf('ت', 'س', 'ذ'),
    'ذ' to setOf('ز', 'د', 'ث', 'ظ'),
    'ظ' to setOf('ض', 'ذ', 'ز', 'ط'),
    'ض' to setOf('د', 'ظ', 'ط'),
    'ط' to setOf('ت', 'ض', 'ظ'),
    'ص' to setOf('س', 'ز'),
    'ق' to setOf('ك', 'غ'),
    'غ' to setOf('ق', 'ك'),
    'خ' to setOf('ح', 'ك'),
    'ع' to setOf('ا', 'ه'),
    'ح' to setOf('ه', 'خ'),
    'ت' to setOf('ث', 'ط'),
    'س' to setOf('ث', 'ص', 'ز'),
    'ز' to setOf('ذ', 'ظ', 'ص', 'س'),
    'د' to setOf('ذ', 'ض'),
    'ك' to setOf('ق', 'خ', 'غ'),
    'ه' to setOf('ح', 'ع'),
)

class LockActivity : ComponentActivity() {

    private var targetPackage by mutableStateOf<String?>(null)
    private var creditOverrideMs: Long = -1L
    private var startCooldownKey: String? = null
    private val serviceScope = CoroutineScope(Dispatchers.Main + Job())

    override fun onRestart() {
        super.onRestart()
        UngkerService.isLockActivityVisible = true
    }

    override fun onStop() {
        super.onStop()
        UngkerService.isLockActivityVisible = false
    }

    // singleInstance: peluncuran berikutnya datang lewat onNewIntent, bukan onCreate
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readIntent()
    }

    private fun readIntent() {
        targetPackage    = intent.getStringExtra("target_package")
        creditOverrideMs = intent.getLongExtra("credit_override_ms", -1L)
        startCooldownKey = intent.getStringExtra("start_cooldown_key")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        readIntent()

        setupLockScreenFlags()

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (targetPackage == null) {
                    finish()
                } else {
                    Toast.makeText(this@LockActivity, LocaleManager.L("lock_tutorial_toast"), Toast.LENGTH_SHORT).show()
                }
            }
        })

        UngkerService.isLockActivityVisible = true

        setContent {
            val sp = remember { getSharedPreferences("UNGKER_PREF", Context.MODE_PRIVATE) }
            val isDarkMode = remember { sp.getBoolean("dark_mode", false) }
            UngkerTheme(isDarkMode) {
                val context = LocalContext.current
                var forceGameMode by remember { mutableStateOf(false) }
                var isOffline by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) { isOffline = !isOnline(context) }

                val onBack: (() -> Unit)? = if (targetPackage == null) ({ finish() }) else null
                if (isOffline || forceGameMode) SusunKataGame(onBack)
                else LayarPengunciSuara(onBack, onSwitchToGame = { forceGameMode = true })
            }
        }
    }

    private fun hadiahMs(isGameMode: Boolean) = when {
        creditOverrideMs > 0 -> creditOverrideMs
        isGameMode -> TimerConstants.GAME_CREDIT_MS
        else -> TimerConstants.VOICE_CREDIT_MS
    }

    private fun judulKunci(): String =
        targetPackage?.let { LocaleManager.LF("lock_app_locked", namaAplikasi(it) ?: LocaleManager.L("social_lock_fallback_app")) }
            ?: LocaleManager.L("lock_add_time")

    @Composable
    private fun LayarBerhasil(isGameMode: Boolean) {
        Column(
            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.primary).safeDrawingPadding().padding(24.dp),
            verticalArrangement = Arrangement.Center
        ) {
            CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onPrimary) {
                Text(LocaleManager.LF("lock_success_reward", hadiahMs(isGameMode) / 60_000L), style = MaterialTheme.typography.displayMedium)
                Spacer(Modifier.height(8.dp))
                Text(LocaleManager.L("lock_all_done"), style = MaterialTheme.typography.titleLarge)
            }
        }
    }

    private fun isOnline(context: Context): Boolean {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = connectivityManager.activeNetwork ?: return false
        val activeNetwork = connectivityManager.getNetworkCapabilities(network) ?: return false
        return when {
            activeNetwork.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> true
            activeNetwork.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> true
            else -> false
        }
    }

    private fun setupLockScreenFlags() {
        @Suppress("DEPRECATION")
        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
            WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
            WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as android.app.KeyguardManager
            keyguardManager.requestDismissKeyguard(this, null)
        }
    }

    @Composable
    private fun SusunKataGame(onBack: (() -> Unit)?) {
        val context = LocalContext.current
        val dbHelper = remember { QuranDatabaseHelper(context) }
        val sharedPref = remember { context.getSharedPreferences("UNGKER_PREF", Context.MODE_PRIVATE) }

        var isSuccess by remember { mutableStateOf(false) }
        val lastGameTime = sharedPref.getLong("last_game_success_time", 0L)
        val cooldownMillis = TimerConstants.GAME_COOLDOWN_MS
        val isCoolingDown = !isSuccess && (System.currentTimeMillis() - lastGameTime < cooldownMillis)

        if (isCoolingDown) {
            var remainingSeconds by remember { mutableLongStateOf((cooldownMillis - (System.currentTimeMillis() - lastGameTime)) / 1000) }
            LaunchedEffect(Unit) {
                while (true) {
                    val currentLastTime = sharedPref.getLong("last_game_success_time", 0L)
                    val diff = System.currentTimeMillis() - currentLastTime
                    if (diff >= cooldownMillis) {
                        recreate()
                        break
                    }
                    remainingSeconds = (cooldownMillis - diff) / 1000
                    delay(1000)
                }
            }
            KerangkaKunci(
                judul = LocaleManager.L("lock_game_cooldown_heading"),
                onBack = onBack,
                aksi = {
                    // recreate() kembali ke layar suara, yang butuh internet
                    if (remember { isOnline(context) }) {
                        Button(onClick = { recreate() }, modifier = TombolPenuh, shape = MaterialTheme.shapes.medium) {
                            Icon(Icons.Default.Mic, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(LocaleManager.L("lock_use_voice"), style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            ) {
                Text(LocaleManager.LF("lock_game_cooldown_desc", remainingSeconds), style = MaterialTheme.typography.headlineSmall)
            }
            return
        }

        var daftarAyatTarget by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
        var indexAyatSekarang by remember { mutableIntStateOf(0) }

        LaunchedEffect(Unit) {
            withContext(Dispatchers.IO) {
                val list = mutableListOf<Pair<String, String>>()
                repeat(3) {
                    try {
                        list.add(dbHelper.getRandomShortVerseJuz30())
                    } catch (e: Exception) {
                        list.add(Pair("Al-Fatihah", "الحمد لله رب العالمين"))
                    }
                }
                withContext(Dispatchers.Main) { daftarAyatTarget = list }
            }
        }

        KerangkaKunci(
            judul = judulKunci(),
            keterangan = LocaleManager.LF("lock_task_game", 3, hadiahMs(true) / 60_000L),
            selesai = if (isSuccess) 3 else indexAyatSekarang,
            total = 3,
            onBack = onBack
        ) {
            val currentTarget = daftarAyatTarget.getOrNull(indexAyatSekarang)
            if (currentTarget == null) {
                CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
                return@KerangkaKunci
            }
            key(indexAyatSekarang) {
                val correctWords = remember {
                    dbHelper.cleanVerseForQuiz(currentTarget.second).split(Regex("\\s+")).filter { it.isNotBlank() }
                }
                val selectedWords = remember { mutableStateListOf<String>() }
                val availableWords = remember { mutableStateListOf<String>().apply { addAll(correctWords.shuffled()) } }
                var isError by remember { mutableStateOf(false) }

                LaunchedEffect(selectedWords.size) {
                    if (selectedWords.size == correctWords.size && correctWords.isNotEmpty() && !isSuccess && !isError) {
                        delay(TimerConstants.AUTOCHECK_DELAY_MS)
                        if (selectedWords.toList() != correctWords) {
                            isError = true
                        } else if (indexAyatSekarang < daftarAyatTarget.size - 1) {
                            indexAyatSekarang++
                        } else {
                            isSuccess = true
                            handleGameSuccess(context, isGameMode = true, verseCount = daftarAyatTarget.size)
                        }
                    }
                }

                Text(LocaleManager.LF("lock_surah_label", currentTarget.first), style = MaterialTheme.typography.titleLarge)
                Text(
                    LocaleManager.L(if (isError) "lock_puzzle_error" else "lock_puzzle_instruction"),
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (isError) MaterialTheme.colorScheme.error else textSecC(),
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                )
                Spacer(Modifier.height(16.dp))
                Box(
                    Modifier.fillMaxWidth().heightIn(min = 148.dp)
                        .background(cardAltBg(), MaterialTheme.shapes.large)
                        .padding(12.dp)
                ) {
                    StableFlowLayout(modifier = Modifier.fillMaxWidth(), arabRtl = true, hSpacing = 8.dp, vSpacing = 8.dp) {
                        selectedWords.forEachIndexed { i, word ->
                            UbinKata(word, benar = if (isError) word == correctWords[i] else null) {
                                if (!isSuccess) {
                                    availableWords.add(selectedWords.removeAt(i))
                                    isError = false
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
                StableFlowLayout(modifier = Modifier.fillMaxWidth(), centered = true, hSpacing = 8.dp, vSpacing = 8.dp) {
                    availableWords.forEachIndexed { i, word ->
                        UbinKata(word) {
                            selectedWords.add(availableWords.removeAt(i))
                            isError = false
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = isSuccess, enter = fadeIn()) { LayarBerhasil(isGameMode = true) }
    }

    /** [benar] null berarti belum diperiksa. */
    @Composable
    private fun UbinKata(word: String, benar: Boolean? = null, onClick: () -> Unit) {
        val tanda = when (benar) {
            true -> MaterialTheme.colorScheme.primary
            false -> MaterialTheme.colorScheme.error
            null -> borderC()
        }
        Surface(onClick = onClick, color = cardBg(), contentColor = textPrimC(), shape = MaterialTheme.shapes.medium, border = BorderStroke(if (benar == null) 1.dp else 2.dp, tanda)) {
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

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    private fun handleGameSuccess(context: Context, isGameMode: Boolean = false, verseCount: Int = 1) {
        val sharedPref = context.getSharedPreferences("UNGKER_PREF", Context.MODE_PRIVATE)
        val currentCredit = sharedPref.getLong("remaining_credit", 0L)
        val maxCreditLimit = 3_600_000L
        val addMillis = hadiahMs(isGameMode)
        val newCredit = minOf(maxCreditLimit, currentCredit + addMillis)
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val hour     = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val lastDayStr = sharedPref.getString("last_verse_date", "") ?: ""
        val currentDaily = if (lastDayStr == todayStr) sharedPref.getInt("daily_verses", 0) else 0
        val lastFocusDate = sharedPref.getString("last_focus_date", "") ?: ""
        val currentFocusMs = if (lastFocusDate == todayStr) sharedPref.getLong("focus_time_today_ms", 0L) else 0L
        val newFocusMs = currentFocusMs + addMillis
        sharedPref.edit {
            putLong("remaining_credit", newCredit)
            putInt("total_verses", sharedPref.getInt("total_verses", 0) + verseCount)
            putInt("daily_verses", currentDaily + verseCount)
            putString("last_verse_date", todayStr)
            putLong("focus_time_today_ms", newFocusMs)
            putString("last_focus_date", todayStr)
            
            val sessions = sharedPref.getStringSet("reading_sessions", emptySet())?.toMutableSet() ?: mutableSetOf()
            val type = if (isGameMode) "game" else "voice"
            sessions.add("${todayStr}_${hour}_${type}")
            putStringSet("reading_sessions", sessions)

            if (isGameMode) putLong("last_game_success_time", System.currentTimeMillis())
            startCooldownKey?.let { key -> putLong(key, System.currentTimeMillis()) }
            // Tulis timestamp dismiss agar UngkerService masuk grace period (8 detik)
            // dan tidak langsung menampilkan LockActivity lagi sebelum kredit terbaca
            putLong("lock_dismissed_at", System.currentTimeMillis())
        }
        serviceScope.launch {
            delay(TimerConstants.FINISH_DELAY_MS)
            val pm = context.packageManager
            val intentBack = targetPackage?.let { pm.getLaunchIntentForPackage(it) }
            if (intentBack != null) {
                intentBack.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intentBack)
            }
            finish()
        }
    }

    @Composable
    private fun LayarPengunciSuara(onBack: (() -> Unit)?, onSwitchToGame: () -> Unit) {
        val context = LocalContext.current
        val missColor = textPrimC()
        val samarColor = if (LocalIsDarkMode.current) Color(0xFFF4B223) else Color(0xFF9A5B00)
        val lewatColor = MaterialTheme.colorScheme.error

        val dbHelper = remember { QuranDatabaseHelper(context) }
        var daftarAyatTarget by remember { mutableStateOf<List<String>>(emptyList()) }
        var indexAyatSekarang by remember { mutableIntStateOf(0) }
        var namaSurah by remember { mutableStateOf("") }
        var ayatAktif by remember { mutableStateOf("") }
        var charStatusMap by remember { mutableStateOf(mapOf<Int, Map<Int, CharMatchStatus>>()) }
        var teksHasilSuara by remember { mutableStateOf(LocaleManager.L("lock_voice_ready")) }
        var sedangMerekam by remember { mutableStateOf(false) }
        var percobaan by remember { mutableIntStateOf(0) }
        var sttUnavailable by remember { mutableStateOf(false) }
        var isSuccess by remember { mutableStateOf(false) }
        var levelSuara by remember { mutableFloatStateOf(0f) }

        LaunchedEffect(Unit) {
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                sttUnavailable = true
                teksHasilSuara = LocaleManager.L("lock_voice_unavailable")
                return@LaunchedEffect
            }
            withContext(Dispatchers.IO) {
                val (surah, ayatSet) = dbHelper.getRandomVerseSet()
                withContext(Dispatchers.Main) {
                    namaSurah = surah
                    daftarAyatTarget = ayatSet
                    if (ayatSet.isNotEmpty()) ayatAktif = ayatSet[0]
                }
            }
        }

        val speechRecognizer = remember(sttUnavailable) { 
            if (sttUnavailable) null else SpeechRecognizer.createSpeechRecognizer(context) 
        }
        val recIntent = remember {
            Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-SA")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            }
        }

        fun updateProgress(hasilRaw: String) {
            if (hasilRaw.length <= 1) return
            val hasilNorm   = dbHelper.normalizeArabic(hasilRaw)
            val targetWords = dbHelper.cleanVerseForQuiz(ayatAktif).split(Regex("\\s+")).filter { it.isNotBlank() }
            val userWords   = hasilNorm.split(Regex("\\s+")).filter { it.isNotBlank() }
            if (userWords.isEmpty()) return

            val prefixes = listOf("وال","فال","بال","كال","لل","ال","و","ف","ب","ل","ك")
            fun stripPrefix(w: String): String {
                for (p in prefixes) { if (w.startsWith(p) && w.length > p.length) return w.substring(p.length) }
                return w
            }

            fun phoneticEditDistance(a: String, b: String): Float {
                val m = a.length; val n = b.length
                val dp = FloatArray(n + 1) { it.toFloat() }
                for (i in 1..m) {
                    var prev = dp[0]; dp[0] = i.toFloat()
                    for (j in 1..n) {
                        val temp = dp[j]
                        val cost = when {
                            a[i-1] == b[j-1] -> 0f
                            PHONETIC_SUBSTITUTIONS[a[i-1]]?.contains(b[j-1]) == true || PHONETIC_SUBSTITUTIONS[b[j-1]]?.contains(a[i-1]) == true -> 0.3f
                            else -> 1f
                        }
                        dp[j] = minOf(dp[j] + 1f, dp[j-1] + 1f, prev + cost)
                        prev = temp
                    }
                }
                return dp[n]
            }

            fun wordMatchScore(target: String, user: String): Float {
                if (target.isEmpty() || user.isEmpty()) return 0f
                if (target == user) return 1f
                val lenRatio = minOf(target.length, user.length).toFloat() / maxOf(target.length, user.length)
                if ((target.contains(user) || user.contains(target)) && lenRatio >= 0.80f) return 0.85f * lenRatio
                val ed     = phoneticEditDistance(target, user)
                val maxLen = maxOf(target.length, user.length).toFloat()
                val sim    = 1f - ed / maxLen
                return if (lenRatio < 0.65f) sim * 0.5f else sim
            }

            fun buildAlignment(targets: List<String>, users: List<String>): Map<Int, String?> {
                val result  = mutableMapOf<Int, String?>()
                var userPtr = 0
                for (tIdx in targets.indices) {
                    val tNorm  = targets[tIdx]
                    val tStrip = stripPrefix(tNorm)
                    var best   = 0f
                    var bestUIdx = -1
                    val lookahead = minOf(userPtr + 4, users.size)
                    for (uIdx in userPtr until lookahead) {
                        val uNorm  = users[uIdx]
                        val uStrip = stripPrefix(uNorm)
                        val s = maxOf(wordMatchScore(tNorm, uNorm), wordMatchScore(tStrip, uStrip))
                        if (s > best) { best = s; bestUIdx = uIdx }
                    }
                    if (best >= 0.30f && bestUIdx >= 0) {
                        result[tIdx] = users[bestUIdx]
                        userPtr = bestUIdx + 1
                    } else { result[tIdx] = null }
                }
                return result
            }

            fun charStatusForWord(targetNorm: String, matchedWord: String?): Map<Int, CharMatchStatus> {
                if (matchedWord == null) return targetNorm.indices.associateWith { CharMatchStatus.MISS }
                val userNorm = dbHelper.normalizeArabic(matchedWord)
                if (targetNorm == userNorm) return targetNorm.indices.associateWith { CharMatchStatus.EXACT }
                val wordScore = maxOf(wordMatchScore(targetNorm, userNorm), wordMatchScore(stripPrefix(targetNorm), stripPrefix(userNorm)))
                if (wordScore >= 0.30f) return targetNorm.indices.associateWith { CharMatchStatus.EXACT }
                if (wordScore >= 0.10f) {
                    return targetNorm.mapIndexed { i, targetChar ->
                        val isExact = userNorm.contains(targetChar)
                        val isPhonetic = PHONETIC_SUBSTITUTIONS[targetChar]?.any { userNorm.contains(it) } == true
                        i to when { isExact -> CharMatchStatus.EXACT; isPhonetic -> CharMatchStatus.PHONETIC; else -> CharMatchStatus.MISS }
                    }.toMap()
                }
                return targetNorm.indices.associateWith { CharMatchStatus.MISS }
            }

            val targetNorms = targetWords.map { dbHelper.normalizeArabic(it) }
            val alignment   = buildAlignment(targetNorms, userWords)
            val newMap = mutableMapOf<Int, Map<Int, CharMatchStatus>>()
            targetNorms.forEachIndexed { wordIdx, targetNorm ->
                val freshMap = charStatusForWord(targetNorm, alignment[wordIdx])
                val prevMap  = charStatusMap[wordIdx] ?: emptyMap()
                newMap[wordIdx] = targetNorm.indices.associateWith { i ->
                    val fresh = freshMap[i] ?: CharMatchStatus.MISS
                    val prev  = prevMap[i]  ?: CharMatchStatus.MISS
                    when {
                        prev  == CharMatchStatus.SKIP     -> CharMatchStatus.SKIP
                        fresh == CharMatchStatus.EXACT    || prev == CharMatchStatus.EXACT    -> CharMatchStatus.EXACT
                        fresh == CharMatchStatus.PHONETIC || prev == CharMatchStatus.PHONETIC -> CharMatchStatus.PHONETIC
                        else -> CharMatchStatus.MISS
                    }
                }
            }

            fun wordIsPassed(wordIdx: Int): Boolean {
                val cmap = newMap[wordIdx] ?: return false
                val tNorm = targetNorms.getOrNull(wordIdx) ?: return false
                if (tNorm.isEmpty()) return false
                val matched = cmap.values.count { it == CharMatchStatus.EXACT || it == CharMatchStatus.PHONETIC }
                return matched.toFloat() / tNorm.length >= 0.6f
            }
            val highestMatchedIdx = targetNorms.indices.lastOrNull { wordIsPassed(it) } ?: -1
            if (highestMatchedIdx > 0) {
                for (wordIdx in 0 until highestMatchedIdx) {
                    if (!wordIsPassed(wordIdx)) {
                        val tNorm = targetNorms.getOrNull(wordIdx) ?: continue
                        val prevMap = newMap[wordIdx] ?: emptyMap()
                        if (prevMap.values.all { it == CharMatchStatus.MISS || it == CharMatchStatus.SKIP }) {
                            newMap[wordIdx] = tNorm.indices.associateWith { CharMatchStatus.SKIP }
                        }
                    }
                }
            }
            charStatusMap = newMap
        }

        val performCheck = {
            val targetWords = dbHelper.cleanVerseForQuiz(ayatAktif).split(Regex("\\s+")).filter { it.isNotBlank() }
            val totalWords  = targetWords.size
            val isShortVerse = totalWords in 2..4
            val matchedWordCount = targetWords.indices.count { wordIdx ->
                val tNorm   = dbHelper.normalizeArabic(targetWords[wordIdx])
                val cmap    = charStatusMap[wordIdx] ?: emptyMap()
                val correct = cmap.values.count { it == CharMatchStatus.EXACT || it == CharMatchStatus.PHONETIC }
                tNorm.isNotEmpty() && correct.toFloat() / tNorm.length >= 0.4f
            }
            val lulus = if (isShortVerse) matchedWordCount >= 1 else matchedWordCount.toFloat() / totalWords >= 0.50f
            val newAttempts = percobaan + 1
            val mercyKick = isShortVerse && newAttempts >= 3 && matchedWordCount >= 1
            if (lulus || mercyKick) {
                if (mercyKick && !lulus) teksHasilSuara = LocaleManager.L("lock_mercy")
                percobaan = 0
                if (indexAyatSekarang < daftarAyatTarget.size - 1) { indexAyatSekarang++ }
                else { isSuccess = true; handleGameSuccess(context, isGameMode = false, verseCount = daftarAyatTarget.size) }
            } else {
                percobaan = newAttempts
                teksHasilSuara = LocaleManager.LF("lock_not_matched", matchedWordCount, totalWords)
                Toast.makeText(context, LocaleManager.L("lock_repeat_verse"), Toast.LENGTH_SHORT).show()
            }
        }

        var partialDebounceJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
        var autoCheckJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
        var confirmedTranscript by remember { mutableStateOf("") }

        fun checkAndMaybeAutoSubmit() {
            if (!sedangMerekam) return
            val targetWords = dbHelper.cleanVerseForQuiz(ayatAktif).split(Regex("\\s+")).filter { it.isNotBlank() }
            if (targetWords.isEmpty()) return
            val allGreen = targetWords.indices.all { wordIdx ->
                val tNorm = dbHelper.normalizeArabic(targetWords[wordIdx])
                val cmap  = charStatusMap[wordIdx] ?: emptyMap()
                if (tNorm.isEmpty()) return@all true
                val matched = cmap.values.count { it == CharMatchStatus.EXACT || it == CharMatchStatus.PHONETIC }
                matched.toFloat() / tNorm.length >= 0.6f
            }
                if (allGreen) {
                autoCheckJob?.cancel()
                autoCheckJob = serviceScope.launch {
                    delay(TimerConstants.AUTOSUBMIT_DELAY_MS)
                    if (sedangMerekam) {
                        sedangMerekam = false
                        partialDebounceJob?.cancel()
                        speechRecognizer?.stopListening()
                        performCheck()
                    }
                }
            }
        }

        val listener = object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { if (confirmedTranscript.isEmpty()) teksHasilSuara = LocaleManager.LF("lock_listening_verse", (indexAyatSekarang + 1).toString()) }
            override fun onError(error: Int) {
                if (!isOnline(context)) {
                    teksHasilSuara = LocaleManager.L("lock_connection_lost")
                    sedangMerekam = false
                    onSwitchToGame()
                    return
                }
                val ignorable = error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_CLIENT || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
                val delayMs = if (ignorable) TimerConstants.STT_ERROR_SHORT_DELAY else TimerConstants.STT_ERROR_LONG_DELAY
                if (sedangMerekam) { serviceScope.launch { delay(delayMs); if (sedangMerekam) { speechRecognizer?.startListening(recIntent) } } }
            }
            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    val newText = matches[0]
                    if (newText.isNotBlank()) {
                        val combined = if (confirmedTranscript.isBlank()) newText else "$confirmedTranscript $newText"
                        confirmedTranscript = combined; teksHasilSuara = combined
                        partialDebounceJob?.cancel(); updateProgress(combined); checkAndMaybeAutoSubmit()
                    }
                }
                if (sedangMerekam) { serviceScope.launch { delay(TimerConstants.STT_RESTART_DELAY); if (sedangMerekam) { speechRecognizer?.startListening(recIntent) } } }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (matches.isNullOrEmpty() || !sedangMerekam) return
                val partialText = matches[0]
                if (partialText.isBlank()) return
                val previewText = if (confirmedTranscript.isBlank()) partialText else "$confirmedTranscript $partialText"
                teksHasilSuara = previewText
                partialDebounceJob?.cancel()
                partialDebounceJob = serviceScope.launch { delay(TimerConstants.PARTIAL_DEBOUNCE_MS); if (sedangMerekam) { updateProgress(previewText); checkAndMaybeAutoSubmit() } }
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) { levelSuara = (rmsdB / 10f).coerceIn(0f, 1f) }
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        }

        DisposableEffect(speechRecognizer) { speechRecognizer?.setRecognitionListener(listener); onDispose { speechRecognizer?.destroy() } }
        fun mulaiMerekam() {
            confirmedTranscript = ""
            charStatusMap = emptyMap()
            partialDebounceJob?.cancel()
            autoCheckJob?.cancel()
            sedangMerekam = true
            speechRecognizer?.startListening(recIntent)
        }
        val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { if (it) mulaiMerekam() }

        // Auto-restart microphone when switching to the next verse if it was already recording
        LaunchedEffect(indexAyatSekarang) {
            if (sedangMerekam && indexAyatSekarang > 0) {
                delay(600) // Wait for verse transition animation to finish
                speechRecognizer?.startListening(recIntent)
            }
        }

        KerangkaKunci(
            judul = judulKunci(),
            keterangan = if (daftarAyatTarget.isEmpty()) null else LocaleManager.LF("lock_task", daftarAyatTarget.size, hadiahMs(false) / 60_000L),
            selesai = if (isSuccess) daftarAyatTarget.size else indexAyatSekarang,
            total = daftarAyatTarget.size,
            tengah = true,
            onBack = onBack,
            aksi = {
                Text(
                    teksHasilSuara,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (sttUnavailable) MaterialTheme.colorScheme.error else textSecC(),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().heightIn(max = 76.dp).verticalScroll(rememberScrollState())
                )
                if (sttUnavailable) {
                    // Tanpa pengenal suara, susun kata adalah satu-satunya jalan keluar
                    Button(onClick = onSwitchToGame, modifier = TombolPenuh, shape = MaterialTheme.shapes.medium) {
                        Text(LocaleManager.L("lock_voice_alternative"), style = MaterialTheme.typography.titleMedium)
                    }
                } else {
                    TombolRekam(sedangMerekam, levelSuara) {
                        if (sedangMerekam) {
                            sedangMerekam = false
                            partialDebounceJob?.cancel()
                            autoCheckJob?.cancel()
                            speechRecognizer?.stopListening()
                            performCheck()
                        } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                            mulaiMerekam()
                        } else {
                            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                    TextButton(onClick = onSwitchToGame, modifier = Modifier.fillMaxWidth()) { Text(LocaleManager.L("lock_cannot_speak")) }
                }
            }
        ) {
            AnimatedContent(
                targetState = indexAyatSekarang,
                transitionSpec = { (slideInHorizontally { it } + fadeIn()).togetherWith(slideOutHorizontally { -it } + fadeOut()) },
                label = "AyatTransition"
            ) { targetIndex ->
                if (targetIndex < daftarAyatTarget.size) {
                    val currentVerse = daftarAyatTarget[targetIndex]
                    LaunchedEffect(targetIndex) { ayatAktif = currentVerse; charStatusMap = emptyMap(); confirmedTranscript = ""; percobaan = 0; partialDebounceJob?.cancel(); autoCheckJob?.cancel() }
                    val benarColor = greenAccent()
                    val annotatedVerse = buildAnnotatedString {
                        dbHelper.cleanVerseForQuiz(currentVerse).split(Regex("\\s+")).forEachIndexed { wordIdx, word ->
                            val wordNorm = dbHelper.normalizeArabic(word)
                            val cmap = charStatusMap[wordIdx] ?: emptyMap()
                            val matchedCount = cmap.values.count { it == CharMatchStatus.EXACT || it == CharMatchStatus.PHONETIC }
                            val wordRatio = if (wordNorm.isNotEmpty()) matchedCount.toFloat() / wordNorm.length else 0f
                            val isSkipped = wordRatio < 0.4f && cmap.values.any { it == CharMatchStatus.SKIP }
                            when {
                                wordRatio >= 0.4f -> withStyle(SpanStyle(color = benarColor)) { append(word) }
                                isSkipped -> withStyle(SpanStyle(color = lewatColor)) { append(word) }
                                else -> word.forEachIndexed { charIdx, c ->
                                    val color = when (cmap[charIdx] ?: CharMatchStatus.MISS) {
                                        CharMatchStatus.EXACT -> benarColor
                                        CharMatchStatus.PHONETIC -> samarColor
                                        CharMatchStatus.SKIP -> lewatColor
                                        CharMatchStatus.MISS -> missColor
                                    }
                                    withStyle(SpanStyle(color = color)) { append(c) }
                                }
                            }
                            append(" ")
                        }
                    }
                    Column(Modifier.fillMaxWidth()) {
                        Text(
                            LocaleManager.LF("lock_surah_label", namaSurah),
                            style = MaterialTheme.typography.titleLarge,
                            color = textSecC(),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(annotatedVerse, style = AyatStyle.copy(fontSize = 34.sp, lineHeight = 74.sp, textAlign = TextAlign.Center), modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }

        AnimatedVisibility(visible = isSuccess, enter = fadeIn()) { LayarBerhasil(isGameMode = false) }
    }

    /** Saat mendengarkan, tombol membulat dan lingkarannya ikut kerasnya suara, tanda mikrofon benar-benar menangkap. */
    @Composable
    private fun TombolRekam(merekam: Boolean, level: Float, onClick: () -> Unit) {
        val sudut by animateDpAsState(if (merekam) 30.dp else 14.dp, label = "sudut")
        val warna by animateColorAsState(if (merekam) Waktu.ASHAR.warna else MaterialTheme.colorScheme.primary, label = "warna")
        val tebal by animateDpAsState(if (merekam) 12.dp * level else 0.dp, label = "level")
        Button(
            onClick = onClick,
            modifier = TombolPenuh.drawBehind {
                val t = tebal.toPx()
                drawRoundRect(warna.copy(alpha = 0.35f), Offset(-t, -t), Size(size.width + 2 * t, size.height + 2 * t), CornerRadius(sudut.toPx() + t))
            },
            shape = RoundedCornerShape(sudut),
            colors = ButtonDefaults.buttonColors(containerColor = warna, contentColor = if (merekam) Waktu.ASHAR.diAtasnya else MaterialTheme.colorScheme.onPrimary)
        ) {
            Icon(if (merekam) Icons.Default.Check else Icons.Default.Mic, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(LocaleManager.L(if (merekam) "lock_finish_check" else "lock_start_reading"), style = MaterialTheme.typography.titleMedium)
        }
    }
}
