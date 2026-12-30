package com.ungker.ungkeh

import android.content.Context
import android.content.SharedPreferences
import java.util.Locale
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

object LocaleManager {
    private lateinit var prefs: SharedPreferences
    var currentLang by mutableStateOf("en")
        private set
    
    // All texts: key → Pair(English, Indonesian)
    private val strings = mapOf(
        // === ONBOARDING - INTRO PAGES ===
        "select_language" to Pair("Select Language", "Pilih Bahasa"),
        "welcome_title" to Pair("Welcome to Ungker", "Selamat Datang di Ungker"),
        "welcome_desc" to Pair("Ungker helps you control your screen time and focus on what truly matters.", "Ungker membantumu mengendalikan waktu layar dan fokus pada hal yang benar-benar penting."),
        "lock_app_title" to Pair("Block Distracting Apps", "Kunci Aplikasi Pengganggu"),
        "lock_app_desc" to Pair("Ungker automatically locks social media and games once you pass your daily limit.", "Ungker otomatis mengunci media sosial dan game saat kamu melewati batas waktu harian."),
        "read_quran_title" to Pair("Read the Qur'an, Unlock Access", "Baca Al-Qur'an, Buka Kunci"),
        "read_quran_desc" to Pair("To unlock, simply read a few verses of the Qur'an. Productive and full of blessings.", "Untuk membuka kunci, cukup baca beberapa ayat Al-Qur'an. Produktif sekaligus berkah."),
        "prayer_title" to Pair("Prayer Time Reminders", "Pengingat Waktu Sholat"),
        "prayer_desc" to Pair("The screen locks automatically at prayer times, so your phone doesn't distract you from your obligation.", "Layar terkunci otomatis saat waktu sholat tiba. Jangan sampai HP melalaikanmu dari kewajiban."),

        // === ONBOARDING - ACCESSIBILITY ===
        "accessibility_title" to Pair("Enable Accessibility", "Aktifkan Aksesibilitas"),
        "accessibility_subtitle" to Pair("REQUIRED so the lock screen works on every phone", "WAJIB agar layar kunci bekerja di semua HP"),

        // === ONBOARDING - BATTERY ===
        "battery_title" to Pair("Disable Battery Optimization", "Matikan Optimasi Baterai"),
        "battery_subtitle" to Pair("REQUIRED so Ungker stays active in the background and isn't killed by the system.", "WAJIB agar Ungker tetap aktif di latar belakang dan tidak dimatikan oleh sistem."),

        // === ONBOARDING - GPS ===
        "gps_title" to Pair("Location (Optional)", "Lokasi (Opsional)"),
        "gps_subtitle" to Pair("For accurate prayer times. Without it, Jakarta is used and you can pick a city later.", "Agar waktu sholat akurat. Tanpa izin ini dipakai Jakarta, dan kota bisa dipilih nanti."),

        // === ONBOARDING - TIME LIMIT ===
        "time_limit_title" to Pair("Daily Time Limit", "Batas Waktu Harian"),
        "time_limit_desc" to Pair("Set how long you can use social media each day.", "Tentukan berapa lama kamu boleh memakai media sosial setiap hari."),

        // === ONBOARDING - ROLE ===
        "role_title" to Pair("Who is using this app?", "Siapa pengguna aplikasi ini?"),
        "role_personal_title" to Pair("Personal", "Pribadi"),
        "role_personal_desc" to Pair("I want to control my own screen time", "Saya ingin mengontrol waktu layar saya sendiri"),
        "role_parent_title" to Pair("Parent", "Orang Tua"),
        "role_parent_desc" to Pair("I want to monitor my child's phone usage", "Saya ingin memantau penggunaan HP anak"),

        // === ONBOARDING - PASSWORD ===
        "password_title" to Pair("Set Parent Password", "Atur Password Orang Tua"),
        "password_enter" to Pair("Enter password", "Masukkan password"),

        // === ONBOARDING - NAME ===
        "name_title" to Pair("What is your name?", "Siapa namamu?"),
        "name_placeholder" to Pair("Your name...", "Nama kamu..."),

        // === MAIN TABS ===
        "tab_home" to Pair("Today", "Hari ini"),
        "tab_screen" to Pair("Screen", "Layar"),
        "tab_apps" to Pair("Apps", "Aplikasi"),
        "tab_quran" to Pair("Qur'an", "Al-Qur'an"),
        "tab_stats" to Pair("Stats", "Statistik"),
        "tab_profile" to Pair("Profile", "Profil"),

        // === HOME SCREEN ===
        "home_remaining_time" to Pair("Access time left", "Sisa waktu akses"),
        "home_add_time" to Pair("Read to add time", "Baca untuk tambah waktu"),
        "home_next_hm" to Pair("in {0} h {1} min", "{0} jam {1} menit lagi"),
        "home_next_m" to Pair("in {0} min", "{0} menit lagi"),
        "home_access_locked" to Pair("Access locked", "Akses terkunci"),
        "home_access_locked_desc" to Pair("Locked apps: {0}. Read the Qur'an to open them.", "{0} aplikasi dikunci. Baca Al-Qur'an untuk membukanya."),
        "home_none_locked" to Pair("No apps locked yet", "Belum ada aplikasi dikunci"),
        "home_none_locked_desc" to Pair("Choose the apps that distract you most.", "Pilih aplikasi yang paling sering mengalihkanmu."),
        "home_choose_apps" to Pair("Choose apps", "Pilih aplikasi"),
        "home_reading" to Pair("Read today", "Bacaan hari ini"),
        "home_verses" to Pair("Verses: {0}", "{0} ayat"),
        "home_reading_total" to Pair("Total verses: {0}", "Total {0} ayat"),
        "home_usage" to Pair("Social media and games", "Medsos dan game"),
        "home_usage_limit" to Pair("Daily limit {0}", "Batas {0} sehari"),
        "home_max_reached" to Pair("You already have the maximum time (1 hour)!", "Waktu sudah maksimal (1 jam)!"),
        "home_cooldown" to Pair("On cooldown! Wait {0}m {1}s", "Masih jeda! Tunggu {0}m {1}d lagi"),
        "home_unprotected_title" to Pair("Apps not locked yet", "Aplikasi belum dikunci"),
        "home_others" to Pair("+{0} others", "+{0} lainnya"),
        "home_read_progress" to Pair("Reading Progress", "Progres Membaca"),
        "home_streak_days" to Pair("{0}-day streak", "Streak {0} hari"),
        "home_compatibility_desc" to Pair("Your phone limits automatic lock screens. Enable the permissions below so UNGKER can work fully.", "Sistem HP-mu membatasi layar kunci otomatis. Aktifkan izin berikut agar UNGKER berfungsi penuh."),
        "home_already_enabled" to Pair("I've Enabled It", "Sudah Saya Aktifkan"),
        "home_searching_location" to Pair("Searching location...", "Mencari lokasi..."),

        // === PRAYER NAMES ===
        "prayer_subuh" to Pair("Fajr", "Subuh"),
        "prayer_dzuhur" to Pair("Dhuhr", "Dzuhur"),
        "prayer_ashar" to Pair("Asr", "Ashar"),
        "prayer_maghrib" to Pair("Maghrib", "Maghrib"),
        "prayer_isya" to Pair("Isha", "Isya"),

        // === JADWAL SHOLAT ===
        "sholat_card_title" to Pair("Prayer Schedule", "Jadwal Sholat"),
        "sholat_picker_title" to Pair("Select City", "Pilih Kota"),
        "sholat_picker_close" to Pair("Close", "Tutup"),

        // === APP LIST ===
        "app_list_main_title" to Pair("FOCUS PROTECTION", "PROTEKSI FOKUS"),
        "app_list_sub_title" to Pair("App List", "Daftar Aplikasi"),
        "app_list_locked_count" to Pair("{0} Locked", "{0} Terkunci"),
        "app_list_installed" to Pair("Installed Apps ({0})", "Aplikasi Terpasang ({0})"),
        "app_list_btn_all" to Pair("ALL", "SEMUA"),
        "app_list_btn_cancel" to Pair("UNBLOCK ALL", "BUKA SEMUA"),

        // === STATISTIC ===
        "stat_title" to Pair("Statistics", "Statistik"),
        "stat_subtitle" to Pair("Monitor your focus progress", "Pantau perkembangan fokusmu"),
        "stat_daily_limit" to Pair("Daily Limit", "Batas Harian"),
        "stat_total_social" to Pair("Total Social Media", "Total Media Sosial"),
        "stat_apps_blocked" to Pair("Blocked Apps", "Aplikasi Terblokir"),
        "stat_less_75" to Pair("< 75%", "< 75%"),
        "stat_75_100" to Pair("75-100%", "75-100%"),
        "stat_over_100" to Pair("> 100%", "> 100%"),
        "stat_detox_desc" to Pair("Streak: {0}. Social media & games kept under {1} a day.", "Streak {0} hari. Medsos & game di bawah {1} per hari."),
        "stat_total_verses" to Pair("Verses Read Today", "Ayat Dibaca Hari Ini"),
        "stat_focus_time" to Pair("Focus Time", "Waktu Fokus"),
        "stat_entertainment" to Pair("Entertainment & Social", "Hiburan & Medsos"),
        "stat_duration_7days" to Pair("Hours per day, last 7 days", "Durasi (jam) 7 hari terakhir"),
        "stat_screen_time_highest" to Pair("Highest Screen Time", "Waktu Layar Tertinggi"),
        "stat_no_data" to Pair("No usage data today.", "Tidak ada data penggunaan hari ini."),
        "stat_reflection_title" to Pair("Time Reflection", "Renungan Waktu"),
        "stat_reflection_quote" to Pair("If I had spent my screen time reading the Qur'an", "Seandainya waktu layarku kupakai untuk membaca Al-Qur'an"),
        "stat_reflection_would" to Pair("I would have read", "Aku bakal dapat"),
        "stat_reflection_juz" to Pair("juz", "juz"),
        "stat_reflection_from" to Pair("from today's {0} minutes of screen time", "dari {0} menit waktu layarmu hari ini"),
        "stat_reflection_approx" to Pair("(1 juz ≈ 35 min reading)", "(1 juz ≈ 35 menit membaca)"),
        "stat_no_data_reflection" to Pair("No usage data today", "Belum ada data penggunaan hari ini"),

        // === MUSHAF ===
        "mushaf_title" to Pair("The Qur'an", "Al-Qur'an"),
        "mushaf_subtitle" to Pair("Select an activity", "Pilih aktivitas yang ingin kamu lakukan"),
        "mushaf_read" to Pair("I've Read It", "Sudah Baca"),
        "mushaf_read_desc" to Pair("Read the Qur'an page by page", "Baca Al-Qur'an per halaman"),
        "mushaf_puzzle" to Pair("Arrange Verses", "Susun Ayat"),
        "mushaf_puzzle_desc" to Pair("Put the pieces of your chosen verses in order", "Susun potongan ayat pilihanmu"),
        "mushaf_page_title" to Pair("Mushaf", "Mushaf"),
        "mushaf_bookmark" to Pair("Bookmark", "Penanda"),
        "mushaf_search_placeholder" to Pair("Search page (1-604)", "Cari halaman (1–604)"),
        "mushaf_page_label" to Pair("Page", "Hal"),
        "mushaf_progress_juz" to Pair("Juz {0} Progress", "Progres Juz {0}"),
        "mushaf_page_of" to Pair("Page {0} of {1}", "Halaman {0} dari {1}"),
        "mushaf_back" to Pair("Back", "Kembali"),

        // === QUIZ / SAMBUNG AYAT ===
        "quiz_title" to Pair("Arrange Verses", "Susun Ayat"),
        "quiz_search_placeholder" to Pair("Search surah or number...", "Cari surah atau nomor..."),
        "quiz_select_surah" to Pair("Choose a Surah You've Memorized", "Pilih Surah Hafalanmu"),
        "quiz_not_found" to Pair("Surah not found", "Surah tidak ditemukan"),
        "quiz_config_title" to Pair("Session Configuration", "Konfigurasi Sesi"),
        "quiz_config_tip" to Pair("Select the range of verses you have memorized for more effective practice.", "Pilih rentang ayat yang sudah kamu hafal agar kuis lebih efektif."),
        "quiz_verse_range" to Pair("Verse Range", "Rentang Ayat"),
        "quiz_from_ayah" to Pair("From verse", "Dari ayat"),
        "quiz_to_ayah" to Pair("To verse", "Sampai ayat"),
        "quiz_question_count" to Pair("Number of Questions", "Jumlah Soal"),
        "quiz_available_verses" to Pair("{0} verses selected", "{0} ayat terpilih"),
        "quiz_start_button" to Pair("START NOW", "MULAI SEKARANG"),
        "quiz_preparing" to Pair("Preparing verses...", "Menyiapkan hafalan..."),
        "quiz_no_verses" to Pair("No matching verses found.", "Tidak ada ayat yang cocok."),
        "quiz_no_verses_desc" to Pair("The verse range may be too short, or the verses are too short to arrange.", "Mungkin rentangnya terlalu pendek, atau ayatnya terlalu pendek untuk disusun."),
        "quiz_amazing" to Pair("Amazing!", "Luar Biasa!"),
        "quiz_keep_practicing" to Pair("Keep Practicing!", "Terus Berlatih!"),
        "quiz_result_correct" to Pair("{0} / {1} verses correct", "{0} / {1} ayat benar"),
        "quiz_training_mode" to Pair("Practice Mode (No Credit)", "Mode Latihan (Tanpa Kredit)"),
        "quiz_done" to Pair("Done", "Selesai"),
        "quiz_question_num" to Pair("Question {0} of {1}", "Soal {0} dari {1}"),
        "surah_format" to Pair("Surah {0}", "Surah {0}"),
        "quiz_instruction" to Pair("Arrange these verse fragments:", "Susunlah potongan ayat ini:"),
        "quiz_tap_hint" to Pair("Tap words below to arrange the verse", "Ketuk kata di bawah untuk menyusun ayat"),
        "quiz_try_again" to Pair("TRY AGAIN", "COBA LAGI"),

        // === PROFILE ===
        "profile_edit_name" to Pair("Edit Name", "Edit Nama"),
        "profile_stat_ayat" to Pair("Verses", "Ayat"),
        "profile_stat_badge" to Pair("Badge", "Badge"),
        "profile_stat_streak" to Pair("Streak", "Streak"),
        "profile_badge_unlocked_count" to Pair("{0}/{1} unlocked", "{0}/{1} terbuka"),

        // === SETTINGS ===
        "settings_deep_friction_title" to Pair("Deep Friction", "Deep Friction"),
        "settings_deep_friction_desc" to Pair("Asks for a reason before opening frequently used apps.", "Menanyakan alasan sebelum membuka aplikasi yang sering digunakan."),
        "settings_sholat_lock_title" to Pair("Prayer Lock", "Kunci Sholat"),
        "settings_sholat_lock_desc" to Pair("Locks the screen automatically at prayer times.", "Mengunci layar otomatis saat waktu sholat tiba."),
        "settings_prayer_notif_title" to Pair("Prayer Reminder", "Pengingat Sholat"),
        "settings_prayer_notif_desc" to Pair("Notification before the adhan", "Notifikasi sebelum adzan"),
        "settings_notif_before" to Pair("Notify {0} minutes before the adhan", "Notifikasi {0} menit sebelum adzan"),
        "settings_notif_example" to Pair("Example: Dhuhr at 12:00, notified {0} minutes earlier", "Contoh: Dzuhur pukul 12.00, notifikasi {0} menit sebelumnya"),

        // === DEEP FRICTION ACTIVITY ===
        "df_question" to Pair("Why do you want to open {0} now?", "Kenapa kamu mau buka {0} sekarang?"),
        "df_placeholder" to Pair("Write your reason here (min. 10 characters)...", "Tulis alasanmu di sini (min. 10 karakter)..."),
        "df_submit" to Pair("Send Reason", "Kirim Alasan"),
        "df_cancel" to Pair("Never mind, close it", "Nggak jadi deh, tutup aja"),
        "df_ai_header" to Pair("A message from a stranger:", "Pesan dari orang tak dikenal:"),
        "df_countdown" to Pair("Opening {0} in...", "Membuka {0} dalam..."),
        "df_success" to Pair("Use it well!", "Selamat menggunakan!"),
        "df_cancel_button" to Pair("Cancel & Close", "Batalkan & Tutup"),

        // === CLAUDE API CLIENT (AI Responses) ===
        "ai_invalid_input" to Pair("Come on, write it properly", "Tulis yang benar dong"),
        "ai_konyol_1" to Pair("Classic excuse, haha. Fine, but don't forget to pray!", "Alasan klasik nih, haha. Tapi ya udah, jangan lupa sholat ya!"),
        "ai_konyol_2" to Pair("Very random, but okay. Don't forget to read the Qur'an too.", "Random banget, tapi oke lah. Jangan sampai lupa ngaji juga."),
        "ai_konyol_3" to Pair("Make your boredom a bit more productive, maybe with some murottal.", "Gabutnya produktif dikit lah, sambil dengerin murottal gitu misalnya."),
        "ai_konyol_4" to Pair("Haha, good one. Still, don't be late for your appointment with the Creator.", "Wkwk ada-ada aja. Tapi tetep, urusan sama Yang Di Atas jangan telat."),
        "ai_konyol_5" to Pair("Funny reason, just don't laugh so long that you miss prayer time.", "Lucu juga alasannya, tapi jangan selucu itu sampai lupa waktu sholat."),
        "ai_konyol_6" to Pair("Okay, forgiven for being honest. But still, pray on time!", "Oke, dimaafin karena jujur. Tapi tetep harus sholat tepat waktu ya!"),
        "ai_konyol_7" to Pair("Sure, champion of randomness. Read some Qur'an once the boredom passes.", "Iya deh si paling random. Inget ngaji ya kalau udah nggak gabut."),
        "ai_konyol_8" to Pair("Hehe, wild. But seriously, don't skip your prayers.", "Hehe, gila sih. Tapi serius, sholatnya jangan ditinggalin ya."),
        "ai_konyol_9" to Pair("Haha, go on then. But remember, the hereafter comes first!", "Hahaha, ya udah sana. Tapi inget, akhirat tetep nomor satu!"),
        "ai_serius_1" to Pair("Having a hard time? Hang in there! Pour your heart out to Allah in prayer.", "Lagi berat ya? Semangat! Jangan lupa curhatnya ke Allah lewat sholat."),
        "ai_serius_2" to Pair("I feel you. Take a deep breath, then calm your heart with the Qur'an.", "Aku paham rasanya. Tarik napas dulu, nanti coba tenangin hati pakai ngaji."),
        "ai_serius_3" to Pair("Being tired is natural, and prayer brings peace. Stay strong!", "Capek itu wajar, tapi sholat itu yang bikin tenang. Semangat ya!"),
        "ai_serius_4" to Pair("Need a break? Fair enough. May your heart feel lighter after prayer.", "Butuh jeda ya? Wajar. Semoga abis sholat hatinya jadi lebih adem."),
        "ai_serius_5" to Pair("Life can be like that sometimes. Make time for the Qur'an to keep your balance.", "Emang kadang hidup sebercanda itu. Sempetin ngaji biar nggak oleng."),
        "ai_serius_6" to Pair("Feeling overwhelmed? Make wudu and pray, it really does feel different.", "Lagi pusing ya? Coba deh wudhu dulu terus sholat, pasti beda rasanya."),
        "ai_serius_7" to Pair("It's okay to rest. Come back as your best self after reading the Qur'an.", "Gapapa rehat dulu. Nanti balik lagi dengan versi terbaikmu setelah ngaji."),
        "ai_serius_8" to Pair("Stay strong! Don't let worldly problems pull you away from prayer.", "Tetap kuat! Jangan sampai masalah dunia bikin kamu jauh dari sholat."),
        "ai_serius_9" to Pair("Be patient, there is always a way. Calm yourself with some recitation.", "Sabar ya, semua pasti ada jalannya. Yuk, tenangin diri lewat tilawah."),
        "ai_umum_1" to Pair("Okay, go ahead if it's important, but don't let prayer time slip by.", "Oke, lanjutin aja kalau penting, tapi sholat jangan sampai kelewat ya."),
        "ai_umum_2" to Pair("Alright, as long as you spend a moment with the Qur'an today.", "Siap, asalkan nanti sempetin ngaji bentar biar makin berkah harinya."),
        "ai_umum_3" to Pair("Sure, but keep an eye on the time and don't forget your worship.", "Boleh kok, tapi tetep inget waktu ya, jangan lupa ibadah juga."),
        "ai_umum_4" to Pair("Go for it, as long as your obligations stay the top priority!", "Gaskeun, asal kewajiban tetep jadi prioritas utama. Semangat!"),
        "ai_umum_5" to Pair("Finish what you need to do, then recharge through prayer.", "Fokus selesaikan urusannya ya, terus nanti healing-nya lewat sholat."),
        "ai_umum_6" to Pair("Valid reason. When you're free, continue with some recitation.", "Valid sih alasannya. Nanti kalau udah senggang, lanjut tilawah ya."),
        "ai_umum_7" to Pair("Alright, just stay productive and don't forget prayer time.", "Sip, yang penting tetep produktif dan nggak lupa waktu sholat."),
        "ai_umum_8" to Pair("Okay, but promise to read a little Qur'an after this.", "Oke deh, tapi janji ya habis ini sempetin baca Al-Qur'an bentar."),
        "ai_umum_9" to Pair("Go ahead for now, and keep your heart calm with dhikr or prayer.", "Lanjut aja dulu, tapi pastiin hati tetep tenang dengan dzikir atau sholat."),

        // === LOCK SERVICES ===
        "service_protecting" to Pair("Protecting your focus...", "Melindungi fokusmu..."),
        "service_app_not_enabled" to Pair("This social media app is not restricted yet.", "Pembatasan untuk aplikasi media sosial ini belum aktif."),

        // === SHOLAT LOCK ===
        "permission_disclosure_title" to Pair("Accessibility Service", "Layanan Aksesibilitas"),
        "permission_disclosure_desc" to Pair("Ungker uses Accessibility Service ONLY to detect foreground apps you are opening. This is required to show the Qur'an lock screen stably on various phone brands (Oppo, Xiaomi, Vivo, etc).\n\nWe GUARANTEE that we do NOT read, collect, or send your screen content anywhere.", "Ungker menggunakan Layanan Aksesibilitas HANYA untuk mendeteksi aplikasi foreground yang sedang kamu buka. Ini diperlukan untuk memunculkan layar kunci Al-Qur'an secara stabil di berbagai merk HP (Oppo, Xiaomi, Vivo, dll).\n\nKami MENJAMIN tidak membaca, mengumpulkan, atau mengirimkan konten layar kamu."),
        "permission_disclosure_agree" to Pair("I UNDERSTAND & AGREE", "SAYA MENGERTI & SETUJU"),
        "permission_disclosure_cancel" to Pair("Cancel", "Batal"),

        // === APP LIST ===
        "app_list_protection_active" to Pair("Protection Active", "Proteksi Aktif"),
        "app_list_no_protection" to Pair("No Protection Yet", "Belum Ada Proteksi"),

        // === SETTINGS ===
        "settings_language" to Pair("Language", "Bahasa"),

        // === SHOLAT LOCK ===
        "sholat_lock_title" to Pair("Prayer Time", "Waktu Sholat"),
        "sholat_lock_desc" to Pair("Time to pray", "Saatnya menunaikan sholat"),

        // === PRAYER NOTIFICATION ===
        "notif_prayer_title" to Pair("{0} is coming up", "Sebentar lagi {0}"),
        "notif_prayer_text" to Pair("{0} minutes before the adhan", "{0} menit sebelum adzan"),

        // === QURAN ===
        "quran_streak_desc" to Pair("Read again today to keep it going", "Baca lagi hari ini agar tidak putus"),
        "quran_streak_start" to Pair("Start your streak", "Mulai Streak-mu"),
        "quran_streak_start_desc" to Pair("Read the mushaf today to begin", "Baca mushaf hari ini untuk memulai"),

        // === MUSHAF ===
        "mushaf_last_page" to Pair("Continue Page", "Lanjut Hal"),
        "mushaf_reading" to Pair("Reading", "Membaca"),
        "mushaf_scroll_down" to Pair("Scroll Down", "Gulir ke Bawah"),
        "mushaf_finish" to Pair("Done", "Selesai"),

        // === LOCK SCREEN ===
        "lock_title" to Pair("Break Time", "Waktu Istirahat"),
        "lock_desc" to Pair("Read the Qur'an first to continue", "Baca Al-Qur'an dulu untuk melanjutkan"),

        // === SOCIAL MEDIA LOCK ===
        "social_lock_title" to Pair("Daily Limit Reached", "Batas Waktu Medsos Tercapai"),
        "social_lock_desc" to Pair("Time to rest and read 5 pages of the Qur'an", "Waktunya istirahat dan mengaji 5 halaman"),
        "social_lock_hard" to Pair("Daily Limit Exceeded", "Batas Harian Terlampaui"),
        "social_lock_hard_desc" to Pair("You've used up the 30-minute bonus. See you tomorrow!", "Bonus 30 menit sudah habis. Sampai jumpa besok!"),

        // === CONFIGURE ===
        "confirm_title" to Pair("Confirm", "Konfirmasi"),
        "confirm_unblock" to Pair("Are you sure you want to unblock this app?", "Apakah kamu yakin mau membuka blokir aplikasi ini?"),
        "confirm_warning" to Pair("Come on, this is for your own good.", "Ayolah, ini untuk kebaikanmu sendiri."),
        "confirm_yes" to Pair("Yes, I'm sure", "Yakin"),
        "confirm_still" to Pair("Unblock anyway", "Tetap buka blokir"),

        // === PROMISE DIALOG ===
        "promise_placeholder" to Pair("Type here...", "Ketik di sini..."),
        "promise_confirm" to Pair("CONFIRM", "KONFIRMASI"),

        // === PARENT PASSWORD ===
        "parent_password_error" to Pair("Wrong password!", "Password salah!"),

        // === GENERAL ===
        "back" to Pair("Back", "Kembali"),

        // === BADGES ===
        "badge_rising_sun" to Pair("Rising Sun", "Rising Sun"),
        "badge_rising_sun_desc" to Pair("Read the mushaf in UNGKER between 04:00 and 06:59", "Membaca mushaf di UNGKER antara jam 04.00–06.59"),
        "badge_too_late" to Pair("Too Late! Go To Sleep", "Too Late! Go To Sleep"),
        "badge_too_late_desc" to Pair("Read the mushaf in UNGKER after 22:00", "Membaca mushaf di UNGKER setelah jam 22.00"),
        "badge_no_brainwash" to Pair("I'm Not Getting Brainwashed!", "I'm Not Getting Brainwashed!"),
        "badge_no_brainwash_desc" to Pair("Keep social media & games under your limit for 3 days in a row", "Penggunaan medsos & game di bawah batas selama 3 hari berturut-turut"),

        // === TIME FORMATS ===
        "time_minutes" to Pair("{0}m", "{0}m"),
        "time_hours_minutes" to Pair("{0}h {1}m", "{0}j {1}m"),

        // === WIDGETS ===
        "theme_light" to Pair("Switch to Light Mode", "Ganti ke Mode Terang"),
        "theme_dark" to Pair("Switch to Dark Mode", "Ganti ke Mode Gelap"),

        // === PROFILE SPECIFIC ===
        "settings_header" to Pair("Settings", "Pengaturan"),
        "active_features" to Pair("Active Features", "Fitur Aktif"),
        "input_name_placeholder" to Pair("Your name...", "Nama kamu..."),
        "button_cancel" to Pair("Cancel", "Batal"),
        "button_save" to Pair("Save", "Simpan"),
        "feature_settings" to Pair("Feature Settings", "Pengaturan Fitur"),
        "feature_settings_desc" to Pair("Manage Deep Friction & Prayer Lock", "Atur Deep Friction & Kunci Sholat"),

        // === PASSWORD DIALOG ===
        "password_placeholder" to Pair("Password", "Password"),
        "password_wrong" to Pair("Wrong password!", "Password salah!"),
        "button_confirm" to Pair("Confirm", "Konfirmasi"),

        // === PROMISE DIALOG SPECIFIC ===
        "promise_title_confirm" to Pair("CONFIRMATION", "KONFIRMASI"),
        "promise_desc_type" to Pair("Type this promise to turn it off:", "Ketik janji berikut untuk menonaktifkan:"),
        "button_batal" to Pair("CANCEL", "BATAL"),

        // === APP LIST SPECIFIC ===
        "app_search_placeholder" to Pair("Search apps...", "Cari aplikasi..."),

        // === ALERT DIALOGS ===
        "dialog_warning_title" to Pair("WARNING", "PERINGATAN"),

        // === PARENT PASSWORD DIALOG ===
        "parent_confirm_title" to Pair("PARENT CONFIRMATION", "KONFIRMASI ORANG TUA"),
        "parent_confirm_desc" to Pair("Enter the parent password to unblock.", "Masukkan password orang tua untuk membuka blokir."),
        "parent_password_field" to Pair("Password", "Password"),
        "parent_unlock_button" to Pair("UNBLOCK", "BUKA BLOKIR"),

        // === PROMISE DIALOG ===
        "promise_dialog_title" to Pair("SPIRITUAL PROMISE", "JANJI SPIRITUAL"),
        "promise_dialog_desc" to Pair("Type this promise to unblock:", "Ketik janji berikut untuk membuka blokir:"),
        "promise_dialog_placeholder" to Pair("Type here...", "Ketik di sini..."),

        // === LOCK ACTIVITY ===
        "lock_game_cooldown_heading" to Pair("The Game Is on Cooldown", "Game Sedang Jeda"),
        "lock_game_cooldown_desc" to Pair("Wait {0} more seconds or use 'Read Aloud'.", "Tunggu {0} detik lagi atau gunakan 'Baca Suara'."),
        "lock_game_try_again" to Pair("Try Again", "Coba Lagi"),
        "lock_puzzle_instruction" to Pair("Arrange these verse fragments:", "Susunlah potongan ayat ini:"),
        "lock_success_title" to Pair("AMAZING!", "MANTAP!"),
        "lock_success_reward" to Pair("+{0} minutes of access time", "+{0} menit waktu akses"),
        "lock_session_title" to Pair("Qur'an Session", "Sesi Mengaji"),

        // === LOCK ACTIVITY ===
        "lock_tutorial_toast" to Pair("Complete the challenge to unlock", "Selesaikan tantangan untuk membuka kunci"),
        "lock_puzzle_error" to Pair("Wrong arrangement, try again!", "Susunan masih salah, coba lagi!"),
        "lock_repeat_verse" to Pair("Repeat this verse until it turns green", "Ulangi ayat ini sampai hijau"),
        "lock_surah_label" to Pair("Surah {0}", "Surah {0}"),
        "lock_cannot_speak" to Pair("Can't speak right now?", "Tidak bisa bersuara sekarang?"),
        "lock_stt_unavailable" to Pair("Not Available", "Tidak Tersedia"),
        "lock_finish_check" to Pair("Done & Check", "Selesai & Cek"),
        "lock_start_reading" to Pair("Start Reading", "Mulai Mengaji"),
        "lock_continue" to Pair("CONTINUE", "LANJUT"),
        "lock_check" to Pair("CHECK", "PERIKSA"),
        "lock_amazing_arabic" to Pair("أحسنت!", "أحسنت!"),
        "lock_all_done" to Pair("Alhamdulillah! All verses completed.", "Alhamdulillah! Semua ayat selesai."),
        "lock_not_matched" to Pair("Not quite right ({0}/{1} words). Try again.", "Belum pas ({0}/{1} kata). Coba ulangi."),
        "lock_voice_unsupported" to Pair("Voice recognition is not supported on this phone", "Pengenalan suara tidak didukung di HP ini"),
        "lock_voice_alternative" to Pair("Play the word game instead", "Mainkan game susun kata saja"),
        "lock_voice_ready" to Pair("Ready to listen...", "Siap mendengarkan..."),
        "lock_voice_unavailable" to Pair("Voice recognition is not available on this device", "Pengenalan suara tidak tersedia di perangkat ini"),
        "lock_listening_verse" to Pair("Listening to verse {0}...", "Mendengarkan ayat {0}..."),
        "lock_connection_lost" to Pair("Connection lost! Switching to quiz mode...", "Koneksi terputus! Mengalihkan ke mode kuis..."),
        "lock_verse_of" to Pair("Verse {0} of {1}", "Ayat {0} dari {1}"),
        "lock_read_this_verse" to Pair("Read this verse", "Bacalah ayat ini"),

        // === MUSHAF ===
        "mushaf_page_number" to Pair("Page {0}", "Halaman {0}"),
        "mushaf_juz_of" to Pair("Juz {0}", "Juz {0}"),
        "mushaf_continue_page_btn" to Pair("Continue Page {0}", "Lanjut Hal {0}"),

        // === ONBOARDING ===
        "onboarding_password_min" to Pair("At least 4 characters", "Minimal 4 karakter"),
        "onboarding_name_example" to Pair("Example: Ahmad", "Contoh: Ahmad"),
        "onboarding_how_to" to Pair("How", "Cara"),
        "onboarding_go_to_settings" to Pair("Go to Settings", "Buka Pengaturan"),
        "onboarding_next" to Pair("Next", "Lanjut"),

        // === MAIN ===
        "home_page_unavailable" to Pair("Page Not Available", "Halaman Belum Tersedia"),

        // === BERANDA WIDGETS ===
        "home_compatibility_detected" to Pair("Your Phone Needs Extra Setup", "HP-mu Perlu Pengaturan Tambahan"),

        // === SOCIAL MEDIA LOCK ===
        "social_lock_enable_now" to Pair("Enable Restriction Now", "Aktifkan Pembatasan Sekarang"),

        // === SERVICE NOTIFICATIONS ===
        "service_usage_perm_click" to Pair("Tap to grant the Usage Access permission", "Ketuk untuk memberikan izin Akses Penggunaan"),

        // === SHOLAT LOCK PLACEHOLDERS ===
        "sholat_parent_password_placeholder" to Pair("Parent Password", "Password Orang Tua"),
        "sholat_pledge_placeholder" to Pair("Type promise here...", "Ketik janji di sini..."),

        // === SHOLAT LOCK PLEDGE ===
        "sholat_pledge_text" to Pair("I promise to go and pray after using this app, and indeed Allah is All-Seeing", "Saya berjanji akan pergi sholat setelah menggunakan aplikasi ini, dan sesungguhnya Allah Maha Melihat"),

        // === SHOLAT LOCK OTHER STRINGS ===
        "sholat_password_title" to Pair("Enter Parent Password", "Masukkan Password Orang Tua"),
        "sholat_password_error" to Pair("Wrong password!", "Password salah!"),
        "sholat_quote" to Pair("\"Indeed, prayer has been decreed upon the believers at specified times.\" (Qur'an 4:103)", "\"Sesungguhnya sholat adalah kewajiban yang ditentukan waktunya atas orang-orang mukmin.\" (QS. An-Nisa: 103)"),
        "sholat_label" to Pair("Prayer", "Sholat"),
        "sholat_unlock_password" to Pair("Correct password! Unlocking...", "Password benar! Membuka kunci..."),
        "sholat_unlock_pledge" to Pair("Alhamdulillah! Unlocking...", "Alhamdulillah! Membuka kunci..."),

        // === SERVICE NOTIFICATIONS ===
        "service_permission_required" to Pair("Permission Required", "Izin Diperlukan"),
        "service_active" to Pair("UNGKER Active", "UNGKER Aktif"),
        "service_not_secured" to Pair("{0} is not secured yet!", "{0} belum diamankan!"),

        // === ONBOARDING ===
        "perm_guide_xiaomi_desc" to Pair("REQUIRED so the lock screen appears automatically on Xiaomi.", "WAJIB agar layar kunci muncul otomatis di Xiaomi."),

        // === PROFILE ===
        "profile_promise_confirm" to Pair("I am turning this setting off with full awareness", "Aku menonaktifkan pengaturan ini dengan kesadaranku sendiri"),
        "profile_photo" to Pair("Profile Photo", "Foto Profil"),

        // === STATISTIC STATUS ===
        "stat_status_normal" to Pair("NORMAL", "WAJAR"),
        "stat_status_warning" to Pair("CAUTION", "WASPADA"),
        "stat_status_exceeded" to Pair("OVER THE LIMIT", "KELEWAT BATAS"),

        // === DAY NAMES ===
        "stat_day_sun" to Pair("Sun", "Min"),
        "stat_day_mon" to Pair("Mon", "Sen"),
        "stat_day_tue" to Pair("Tue", "Sel"),
        "stat_day_wed" to Pair("Wed", "Rab"),
        "stat_day_thu" to Pair("Thu", "Kam"),
        "stat_day_fri" to Pair("Fri", "Jum"),
        "stat_day_sat" to Pair("Sat", "Sab"),

        // === DETOX STREAK ===
        "stat_detox_label" to Pair("Detox Streak", "Streak Detoks Medsos"),

        // === TIME OPTIONS ===
        "time_90min" to Pair("1 Hour 30 Minutes", "1 Jam 30 Menit"),
        "time_90min_desc" to Pair("Fairly relaxed", "Oke lah"),

        // === BADGE ===
        "badge_cabinet" to Pair("Badge Cabinet", "Lemari Badge"),

        // === BERANDA WIDGETS - COMPATIBILITY ===
        "home_compatibility_oem_desc" to Pair("Once the UNGKER switch in settings is on, tap the button above to dismiss this warning.", "Setelah saklar UNGKER di pengaturan aktif, ketuk tombol di atas untuk menghilangkan peringatan ini."),

        // === BERANDA WIDGETS - PERMISSIONS ===
        "home_perm_battery" to Pair("Ignore Battery Optimization", "Abaikan Optimasi Baterai"),
        "home_perm_overlay" to Pair("Full-screen Notifications (Android 14+)", "Notifikasi Layar Penuh (Android 14+)"),
        "home_perm_alarm" to Pair("Exact Alarms (Required)", "Alarm Tepat Waktu (Wajib)"),
        "home_perm_popup" to Pair("Pop-ups While in Background", "Pop-up di Latar Belakang"),
        "home_perm_lock" to Pair("Display on Lock Screen", "Tampil di Layar Kunci"),
        "home_perm_autostart" to Pair("Auto-start", "Mulai Otomatis"),
        "home_perm_floating" to Pair("Floating Windows (Oppo/Realme/Vivo)", "Jendela Mengambang (Oppo/Realme/Vivo)"),
        "home_icon_location" to Pair("Location", "Lokasi"),

        // === QUOTES ===
        "quote_1" to Pair("\"So indeed, with hardship comes ease.\" (Qur'an 94:5)", "\"Maka sesungguhnya bersama kesulitan ada kemudahan.\" (QS. Al-Insyirah: 5)"),
        "quote_2" to Pair("\"And whoever puts their trust in Allah, He is sufficient for them.\" (Qur'an 65:3)", "\"Dan barangsiapa bertawakal kepada Allah, niscaya Allah akan mencukupkan (keperluan)nya.\" (QS. At-Talaq: 3)"),
        "quote_3" to Pair("\"The best of you are those who learn the Qur'an and teach it.\" (Bukhari)", "\"Sebaik-baik kalian adalah orang yang belajar Al-Qur'an dan mengajarkannya.\" (HR. Bukhari)"),
        "quote_4" to Pair("A peaceful heart comes from regular recitation", "Hati yang tenang lahir dari tilawah yang rutin"),

        // === SOCIAL MEDIA LOCK ===
        "social_lock_exit" to Pair("Exit & Close App", "Keluar & Tutup Aplikasi"),
        "social_lock_exit_short" to Pair("Exit app", "Keluar aplikasi"),
        "social_lock_fallback_app" to Pair("This app", "Aplikasi ini"),
        "btn_start_reading" to Pair("Start Reading", "Mulai Membaca"),
        "btn_exit_later" to Pair("Later, exit app", "Nanti saja, keluar aplikasi"),
        "btn_open_mushaf" to Pair("Open Mushaf", "Buka Mushaf"),
        "social_lock_mushaf_hint" to Pair("Tap the button above to open the Mushaf.\nPages you read are detected automatically.", "Ketuk tombol di atas untuk membuka Mushaf.\nHalaman yang dibaca akan otomatis terdeteksi."),
        "btn_unlock" to Pair("Unlock", "Buka Kunci"),
        "btn_close" to Pair("Close", "Tutup"),

        // === ONBOARDING ===
        "onboarding_default_username" to Pair("User#{0}", "Fulan#{0}"),
        "onboarding_lang_title" to Pair("Choose your preferred language", "Pilih bahasa yang kamu inginkan"),
        "onboarding_lang_english" to Pair("English", "English"),
        "onboarding_lang_indonesian" to Pair("Bahasa Indonesia", "Bahasa Indonesia"),

        // === PERMISSIONS ===
        "perm_overlay_title" to Pair("Display Over Apps Permission", "Izin Tampil di Atas Aplikasi"),
        "perm_overlay_desc" to Pair("Ungker needs this permission to display the Qur'an lock screen automatically when you open restricted apps. Without this, blocking won't work.", "Ungker memerlukan izin ini untuk menampilkan layar kunci Al-Qur'an secara otomatis saat kamu membuka aplikasi yang dibatasi. Tanpa izin ini, fitur pemblokiran tidak dapat berfungsi."),
        "perm_usage_title" to Pair("Usage Data Access", "Akses Data Penggunaan"),
        "perm_usage_desc" to Pair("This permission is used ONLY to detect which app you're currently using in the foreground so Ungker knows when to trigger restrictions. We DO NOT collect your app usage data.", "Izin ini digunakan HANYA untuk mendeteksi aplikasi apa yang sedang kamu buka di foreground agar Ungker tahu kapan harus memunculkan pembatasan. Kami TIDAK mengumpulkan data penggunaan aplikasi kamu."),
        "perm_enable_btn" to Pair("Enable Permissions", "Aktifkan Izin"),
        "perm_warning" to Pair("Ungker needs the permissions below to work.", "Ungker membutuhkan izin berikut agar bisa berjalan."),
        "perm_guide_overlay_title" to Pair("Display Over Apps", "Tampil di Atas Aplikasi"),
        "perm_guide_overlay_desc" to Pair("So the lock screen can appear over other apps.", "Agar layar kunci bisa muncul di atas aplikasi lain."),
        "perm_guide_overlay_steps" to Pair("Settings > Apps > Special access > Display over other apps > Ungker > Allow", "Pengaturan > Aplikasi > Akses khusus > Tampil di atas aplikasi lain > Ungker > Izinkan"),
        "perm_guide_usage_title" to Pair("Usage Data Access", "Akses Data Penggunaan"),
        "perm_guide_usage_desc" to Pair("To detect which app is currently active.", "Untuk mendeteksi aplikasi mana yang sedang aktif."),
        "perm_guide_usage_steps" to Pair("Settings > Privacy > Usage Access > Ungker > Enable", "Pengaturan > Privasi > Akses penggunaan > Ungker > Aktifkan"),
        "perm_guide_xiaomi_title" to Pair("Xiaomi: Background Pop-up", "Xiaomi: Pop-up Latar Belakang"),
        "perm_guide_xiaomi_steps" to Pair("Settings > Other Permissions > Display Pop-up While Running In Background > Always Allow", "Pengaturan > Perizinan Lainnya > Tampilkan jendela pop-up saat berjalan di latar belakang > Selalu Izinkan"),
        "perm_guide_notif_title" to Pair("Notification Permission", "Izin Notifikasi"),
        "perm_guide_notif_desc" to Pair("For prayer reminders and lock screen notifications.", "Untuk pengingat sholat dan notifikasi layar kunci."),
        "perm_guide_notif_steps" to Pair("Press the button, then turn on notifications for Ungker.", "Tekan tombol, lalu aktifkan notifikasi untuk Ungker."),
        "perm_guide_accessibility_steps" to Pair("Settings > Accessibility > Installed Services > Ungker > Enable", "Pengaturan > Aksesibilitas > Layanan Terpasang > Ungker > Aktifkan"),
        "perm_guide_battery_steps" to Pair("Settings > Battery > More Settings > Ignore Battery Optimization > Ungker > Allow", "Pengaturan > Baterai > Pengaturan Lainnya > Abaikan Optimasi Baterai > Ungker > Izinkan"),
        "perm_guide_location_steps" to Pair("Press the button to allow location for accurate prayer times.", "Tekan tombol untuk mengizinkan lokasi agar waktu sholat akurat."),
        "perm_btn_must_enable" to Pair("Enable the Required Permissions", "Aktifkan Izin yang Wajib"),

        // === APP SELECTION ===
        "app_select_title" to Pair("Select Apps", "Pilih Aplikasi"),
        "app_select_desc" to Pair("Select at least 1 app you want to limit.", "Pilih minimal 1 aplikasi yang ingin kamu batasi."),
        "app_btn_continue_selected" to Pair("Next ({0} Selected)", "Lanjut ({0} Terpilih)"),
        "app_btn_must_select" to Pair("Select At Least 1 App", "Pilih Minimal 1 Aplikasi"),

        // === TIME OPTIONS ===
        "time_30min" to Pair("30 Minutes", "30 Menit"),
        "time_30min_desc" to Pair("On the way to a sharper mind", "OTW IQ di atas 100, bos"),
        "time_45min" to Pair("45 Minutes", "45 Menit"),
        "time_45min_desc" to Pair("Highly Recommended", "Sangat Direkomendasikan"),
        "time_60min" to Pair("1 Hour", "1 Jam"),
        "time_60min_desc" to Pair("Recommended", "Direkomendasikan"),
        "time_120min" to Pair("2 Hours", "2 Jam"),
        "time_120min_desc" to Pair("Relaxed", "Lumayan longgar"),

        // === APP CATEGORIES ===
        "category_others" to Pair("Others", "Lainnya"),
        "category_social" to Pair("Social Media", "Media Sosial"),
        "category_game" to Pair("Game", "Game"),
        "category_entertainment" to Pair("Entertainment", "Hiburan"),
        "social_lock_time_desc" to Pair("You have used up today's social media time.", "Kamu sudah menghabiskan batas waktu media sosial hari ini."),

        // === HARD LOCK REASONS ===
        "hard_lock_ikhlas_title" to Pair("Masha Allah! You chose to stop for today.", "Masya Allah! Kamu memilih berhenti untuk hari ini."),
        "hard_lock_ikhlas_message" to Pair("Rest well, see you tomorrow.", "Selamat beristirahat, sampai jumpa besok."),
        "hard_lock_limit_title" to Pair("You have reached your time limit today.", "Kamu sudah mencapai batas waktu hari ini."),
        "hard_lock_limit_message" to Pair("Next time, be wiser in using social media.", "Lain kali lebih bijak dalam menggunakan media sosial."),
        "hard_lock_default_title" to Pair("Your time is up...", "Waktumu habis..."),
        "hard_lock_default_message" to Pair("Your social media time is used up for today. Let's move on to something good!", "Waktu media sosialmu sudah habis untuk hari ini. Yuk, lanjutkan kegiatan positif lainnya!"),

        // === ERRORS, LOCK FLOW & NOTIFICATION CHANNELS ===
        "channel_guardian" to Pair("Protection status", "Status perlindungan"),
        "channel_lock" to Pair("Lock screen", "Layar kunci"),
        "channel_lock_desc" to Pair("Shows the app lock screen. Keep this on.", "Menampilkan layar kunci aplikasi. Jangan dinonaktifkan."),
        "channel_warning" to Pair("Warnings", "Peringatan"),
        "channel_warning_desc" to Pair("Alerts about apps that are not restricted yet. Vibrates without sound.", "Peringatan aplikasi yang belum dibatasi. Bergetar tanpa suara."),
        "confirm_unblock_many" to Pair("Are you sure you want to unblock {0} apps?", "Apakah kamu yakin mau membuka blokir {0} aplikasi?"),
        "lock_mercy" to Pair("Good effort! Keep practising.", "Semangat! Terus berlatih ya."),
        "mushaf_error_empty" to Pair("Page not found or the database is empty.", "Halaman tidak ditemukan atau database kosong."),
        "mushaf_error_load" to Pair("Failed to load the Qur'an: {0}", "Gagal memuat Al-Qur'an: {0}"),
        "mushaf_next_page" to Pair("Next page", "Halaman berikutnya"),
        "mushaf_prev_page" to Pair("Previous page", "Halaman sebelumnya"),
        "notif_friction_text" to Pair("Give a reason before opening {0}", "Tulis alasan sebelum membuka {0}"),
        "password_dialog_desc" to Pair("Enter the password to change settings.", "Masukkan password untuk mengubah pengaturan."),
        "password_dialog_title" to Pair("Parent Password", "Password Orang Tua"),
        "perm_granted" to Pair("Granted", "Sudah diizinkan"),
        "quiz_error_count" to Pair("Only {0} verses available. Reduce the number of questions.", "Hanya tersedia {0} ayat. Kurangi jumlah soal."),
        "quiz_error_max" to Pair("The last verse cannot be greater than {0}", "Ayat 'Sampai' maksimal {0}"),
        "quiz_error_order" to Pair("The last verse cannot come before the first verse", "Ayat 'Sampai' tidak boleh lebih kecil dari 'Dari'"),
        "quiz_error_range" to Pair("Invalid verse range (1-{0})", "Rentang ayat tidak valid (1-{0})"),
        "quiz_question_option" to Pair("{0} Questions", "{0} Soal"),
        "quiz_verse_count" to Pair("{0} Verses", "{0} Ayat"),
        "sholat_final_desc" to Pair("Your pledge has been used. This screen closes by itself when the prayer window ends.", "Janjimu sudah terpakai. Layar ini tertutup sendiri saat jendela waktu sholat berakhir."),
        "sholat_remaining" to Pair("{0}m {1}s left", "Sisa {0}m {1}d"),
        "sholat_time_of" to Pair("{0} time", "Waktu {0}"),
        "social_choice_continue" to Pair("Keep Browsing", "Lanjut Bermain"),
        "social_choice_continue_desc" to Pair("+30 minutes of extra time", "+30 menit waktu tambahan"),
        "social_choice_desc" to Pair("You have read 5 pages of the mushaf.", "Kamu telah membaca 5 halaman mushaf."),
        "social_choice_footer" to Pair("Choose mindfully.", "Pilihlah dengan penuh kesadaran."),
        "social_choice_ikhlas" to Pair("Stop for the sake of Allah (Recommended)", "Ikhlas karena Allah (Disarankan)"),
        "social_choice_ikhlas_desc" to Pair("Use social media again tomorrow.", "Gunakan media sosial lagi besok."),
        "social_choice_question" to Pair("Now, what is your intention?", "Sekarang, bagaimana niatmu?"),
        "social_choice_title" to Pair("Alhamdulillah!", "Alhamdulillah!"),
        "social_password_desc" to Pair("Enter the password to unlock the app.", "Masukkan password untuk membuka kunci aplikasi."),
        "social_read_count" to Pair("{0} / 5 pages", "{0} / 5 halaman"),
        "social_read_desc" to Pair("Open the Mushaf and read 5 pages of the Qur'an.", "Buka Mushaf dan baca 5 halaman Al-Qur'an."),
        "social_read_done" to Pair("Done! Continue to the next step", "Selesai! Lanjut ke langkah berikutnya"),
        "social_read_title" to Pair("Read 5 Pages of the Mushaf", "Baca 5 Halaman Mushaf"),
        "social_warn_desc" to Pair("{0} is not on Ungker's block list yet. Enable the restriction to keep your focus protected.", "{0} belum masuk daftar blokir Ungker. Aktifkan pembatasannya agar fokusmu tetap terjaga."),
        "social_warn_title" to Pair("Restriction Not Active Yet!", "Pembatasan Belum Aktif!")
    )
    
    fun init(context: Context) {
        prefs = context.getSharedPreferences("UNGKER_PREF", Context.MODE_PRIVATE)
        // Sebelum user memilih, ikuti bahasa HP ("in" = kode lama untuk Indonesia)
        currentLang = prefs.getString("app_language", null)
            ?: if (Locale.getDefault().language in setOf("id", "in")) "id" else "en"
    }
    
    fun setLanguage(lang: String) {
        currentLang = lang
        prefs.edit().putString("app_language", lang).apply()
    }
    
    fun getLanguage() = currentLang
    
    // Helper function - efficient usage
    fun L(key: String): String {
        val pair = strings[key]
        return when {
            pair == null -> key
            currentLang == "id" -> pair.second
            else -> pair.first
        }
    }

    /**
     * Formatted localized string
     * Example: LF("mushaf_page_of", 1, 604) -> "Page 1 of 604"
     */
    fun LF(key: String, vararg args: Any): String {
        val template = L(key)
        return try {
            var result = template
            args.forEachIndexed { index, arg ->
                result = result.replace("{$index}", arg.toString())
            }
            result
        } catch (e: Exception) {
            template
        }
    }
    
    /** Nama sholat internal ("Subuh", ...) ke bahasa aktif; kosong berarti "Sholat"/"Prayer". */
    fun prayerLabel(name: String): String =
        L(if (name.isEmpty()) "sholat_label" else "prayer_${name.lowercase(Locale.ROOT)}")
    
    fun getPledgeText(): String = L("sholat_pledge_text")
}
