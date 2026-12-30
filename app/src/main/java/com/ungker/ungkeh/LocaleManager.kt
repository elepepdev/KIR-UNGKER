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

        // === ONBOARDING - ACCESSIBILITY ===

        // === ONBOARDING - BATTERY ===

        // === ONBOARDING - GPS ===

        // === ONBOARDING - TIME LIMIT ===

        // === ONBOARDING - ROLE ===
        "role_title" to Pair("Who uses this phone?", "Siapa yang memakai HP ini?"),
        "role_personal_title" to Pair("Me", "Saya sendiri"),
        "role_personal_desc" to Pair("I manage my own screen time.", "Saya mengatur waktu layar saya sendiri."),
        "role_parent_title" to Pair("My child", "Anak saya"),
        "role_parent_desc" to Pair("Unlocking apps needs a parent password.", "Membuka kunci aplikasi memerlukan password orang tua."),

        // === ONBOARDING - PASSWORD ===
        "password_enter" to Pair("Enter password", "Masukkan password"),

        // === ONBOARDING - NAME ===

        // === MAIN TABS ===
        "tab_home" to Pair("Today", "Hari ini"),
        "tab_screen" to Pair("Screen", "Layar"),
        "tab_quran" to Pair("Qur'an", "Al-Qur'an"),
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
        "city_search" to Pair("Search any city in the world", "Cari kota di seluruh dunia"),
        "city_not_found" to Pair("City not found. Cities outside this list need internet.", "Kota tidak ditemukan. Kota di luar daftar ini butuh internet."),
        "location_use_device" to Pair("Use this phone's location", "Pakai lokasi HP"),
        "location_failed" to Pair("Location isn't available. Turn on location or pick a city.", "Lokasi tidak didapat. Nyalakan lokasi atau pilih kota."),
        "location_mine" to Pair("My location", "Lokasi saya"),
        "sholat_picker_close" to Pair("Close", "Tutup"),

        // === APP LIST ===

        // === STATISTIC ===
        "stat_total_verses" to Pair("Verses read", "Ayat dibaca"),
        "stat_focus_time" to Pair("Focus time", "Waktu fokus"),
        "stat_screen_time_highest" to Pair("Most used", "Paling lama dipakai"),
        "stat_no_data" to Pair("No usage data today.", "Tidak ada data penggunaan hari ini."),

        // === MUSHAF ===
        "mushaf_title" to Pair("The Qur'an", "Al-Qur'an"),
        "mushaf_read" to Pair("Mark as read", "Tandai dibaca"),
        "mushaf_puzzle" to Pair("Arrange Verses", "Susun Ayat"),
        "mushaf_puzzle_desc" to Pair("Put the pieces of your chosen verses in order", "Susun potongan ayat pilihanmu"),
        "mushaf_bookmark" to Pair("Bookmark", "Penanda"),
        "mushaf_page_of" to Pair("Page {0} of {1}", "Halaman {0} dari {1}"),
        "mushaf_back" to Pair("Back", "Kembali"),

        // === QUIZ / SAMBUNG AYAT ===
        "quiz_search_placeholder" to Pair("Search surah or number...", "Cari surah atau nomor..."),
        "quiz_select_surah" to Pair("Choose a Surah You've Memorized", "Pilih Surah Hafalanmu"),
        "quiz_not_found" to Pair("Surah not found", "Surah tidak ditemukan"),
        "quiz_config_tip" to Pair("Select the range of verses you have memorized for more effective practice.", "Pilih rentang ayat yang sudah kamu hafal agar kuis lebih efektif."),
        "quiz_verse_range" to Pair("Verse Range", "Rentang Ayat"),
        "quiz_from_ayah" to Pair("From verse", "Dari ayat"),
        "quiz_to_ayah" to Pair("To verse", "Sampai ayat"),
        "quiz_question_count" to Pair("Number of Questions", "Jumlah Soal"),
        "quiz_available_verses" to Pair("{0} verses selected", "{0} ayat terpilih"),
        "quiz_start_button" to Pair("Start", "Mulai"),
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
        "quiz_try_again" to Pair("Try again", "Coba lagi"),

        // === PROFILE ===
        "profile_edit_name" to Pair("Edit name", "Ubah nama"),
        "profile_stat_ayat" to Pair("Verses read", "Ayat dibaca"),
        "profile_stat_badge" to Pair("Badges", "Lencana"),
        "profile_stat_streak" to Pair("Days under limit", "Hari di bawah batas"),

        // === SETTINGS ===
        "settings_deep_friction_title" to Pair("Deep Friction", "Deep Friction"),
        "settings_deep_friction_desc" to Pair("Asks for a reason before opening frequently used apps.", "Menanyakan alasan sebelum membuka aplikasi yang sering digunakan."),
        "settings_sholat_lock_title" to Pair("Prayer Lock", "Kunci Sholat"),
        "settings_sholat_lock_desc" to Pair("Locks the screen automatically at prayer times.", "Mengunci layar otomatis saat waktu sholat tiba."),
        "settings_prayer_notif_title" to Pair("Prayer Reminder", "Pengingat Sholat"),
        "settings_prayer_notif_desc" to Pair("Notification before the adhan", "Notifikasi sebelum adzan"),
        "settings_notif_before" to Pair("Notify {0} minutes before the adhan", "Notifikasi {0} menit sebelum adzan"),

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
        "permission_disclosure_agree" to Pair("I agree", "Saya setuju"),
        "permission_disclosure_cancel" to Pair("Don't agree", "Tidak setuju"),

        // === APP LIST ===

        // === SETTINGS ===
        "settings_language" to Pair("Language", "Bahasa"),

        // === SHOLAT LOCK ===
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
        "mushaf_reading" to Pair("Wait {0} s", "Tunggu {0} detik"),
        "mushaf_scroll_down" to Pair("Read to the end", "Baca sampai akhir"),
        "mushaf_finish" to Pair("Read", "Sudah dibaca"),

        // === LOCK SCREEN ===
        "lock_title" to Pair("Break Time", "Waktu Istirahat"),
        "lock_desc" to Pair("Read the Qur'an first to continue", "Baca Al-Qur'an dulu untuk melanjutkan"),

        // === SOCIAL MEDIA LOCK ===
        "social_lock_title" to Pair("Daily Limit Reached", "Batas Waktu Medsos Tercapai"),
        "social_lock_desc" to Pair("Time to rest and read 5 pages of the Qur'an", "Waktunya istirahat dan mengaji 5 halaman"),
        "social_lock_hard" to Pair("Daily Limit Exceeded", "Batas Harian Terlampaui"),
        "social_lock_hard_desc" to Pair("You've used up the 30-minute bonus. See you tomorrow!", "Bonus 30 menit sudah habis. Sampai jumpa besok!"),

        // === CONFIGURE ===
        "confirm_unblock" to Pair("It will open without a reading challenge.", "Setelah ini bisa dibuka tanpa tantangan membaca."),
        "confirm_warning" to Pair("Come on, this is for your own good.", "Ayolah, ini untuk kebaikanmu sendiri."),
        "confirm_yes" to Pair("Unlock", "Buka kunci"),
        "confirm_still" to Pair("Unlock anyway", "Tetap buka kunci"),

        // === PROMISE DIALOG ===
        "promise_placeholder" to Pair("Type here...", "Ketik di sini..."),

        // === PARENT PASSWORD ===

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
        "time_hours" to Pair("{0}h", "{0}j"),
        "time_hours_minutes" to Pair("{0}h {1}m", "{0}j {1}m"),

        // === WIDGETS ===
        "theme_light" to Pair("Switch to Light Mode", "Ganti ke Mode Terang"),
        "theme_dark" to Pair("Switch to Dark Mode", "Ganti ke Mode Gelap"),

        // === PROFILE SPECIFIC ===
        "input_name_placeholder" to Pair("Your name...", "Nama kamu..."),
        "button_cancel" to Pair("Cancel", "Batal"),
        "button_save" to Pair("Save", "Simpan"),

        // === PASSWORD DIALOG ===
        "password_placeholder" to Pair("Password", "Password"),
        "password_wrong" to Pair("Wrong password!", "Password salah!"),

        // === PROMISE DIALOG SPECIFIC ===
        "promise_desc_type" to Pair("Type this sentence to turn it off:", "Ketik kalimat ini untuk mematikannya:"),

        // === APP LIST SPECIFIC ===
        "app_search_placeholder" to Pair("Search apps...", "Cari aplikasi..."),

        // === ALERT DIALOGS ===

        // === PARENT PASSWORD DIALOG ===
        "parent_confirm_desc" to Pair("Enter the parent password to unlock.", "Masukkan password orang tua untuk membuka kunci."),
        "parent_unlock_button" to Pair("Unlock", "Buka kunci"),

        // === PROMISE DIALOG ===
        "promise_dialog_title" to Pair("Your promise", "Janjimu"),
        "promise_dialog_desc" to Pair("Type this sentence to unlock:", "Ketik kalimat ini untuk membuka kunci:"),

        // === LOCK ACTIVITY ===
        "lock_game_cooldown_heading" to Pair("The Game Is on Cooldown", "Game Sedang Jeda"),
        "lock_game_cooldown_desc" to Pair("The next round opens in {0} seconds.", "Bisa main lagi dalam {0} detik."),
        "lock_puzzle_instruction" to Pair("Arrange these verse fragments:", "Susunlah potongan ayat ini:"),
        "lock_success_reward" to Pair("+{0} minutes of access time", "+{0} menit waktu akses"),

        // === LOCK ACTIVITY ===
        "lock_tutorial_toast" to Pair("Complete the challenge to unlock", "Selesaikan tantangan untuk membuka kunci"),
        "lock_puzzle_error" to Pair("Wrong arrangement, try again!", "Susunan masih salah, coba lagi!"),
        "lock_repeat_verse" to Pair("Repeat this verse until it turns green", "Ulangi ayat ini sampai hijau"),
        "lock_surah_label" to Pair("Surah {0}", "Surah {0}"),
        "lock_cannot_speak" to Pair("Can't speak right now?", "Tidak bisa bersuara sekarang?"),
        "lock_finish_check" to Pair("Done & Check", "Selesai & Cek"),
        "lock_start_reading" to Pair("Start Reading", "Mulai Mengaji"),
        "lock_all_done" to Pair("Alhamdulillah! All verses completed.", "Alhamdulillah! Semua ayat selesai."),
        "lock_not_matched" to Pair("Not quite right ({0}/{1} words). Try again.", "Belum pas ({0}/{1} kata). Coba ulangi."),
        "lock_voice_alternative" to Pair("Play the word game instead", "Mainkan game susun kata saja"),
        "lock_voice_ready" to Pair("Tap the button, then read the verse.", "Ketuk tombol, lalu baca ayatnya."),
        "lock_voice_unavailable" to Pair("Voice recognition is not available on this device", "Pengenalan suara tidak tersedia di perangkat ini"),
        "lock_listening_verse" to Pair("Listening to verse {0}...", "Mendengarkan ayat {0}..."),
        "lock_connection_lost" to Pair("Connection lost! Switching to quiz mode...", "Koneksi terputus! Mengalihkan ke mode kuis..."),

        // === MUSHAF ===
        "mushaf_page_number" to Pair("Page {0}", "Halaman {0}"),
        "mushaf_juz_of" to Pair("Juz {0}", "Juz {0}"),

        // === ONBOARDING ===
        "onboarding_next" to Pair("Next", "Lanjut"),

        // === MAIN ===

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

        // === SHOLAT LOCK OTHER STRINGS ===
        "sholat_pledge_text" to Pair("I promise to go and pray after using this app, and indeed Allah is All-Seeing", "Saya berjanji akan pergi sholat setelah menggunakan aplikasi ini, dan sesungguhnya Allah Maha Melihat"),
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

        // === PROFILE ===
        "profile_promise_confirm" to Pair("I am turning this setting off with full awareness", "Aku menonaktifkan pengaturan ini dengan kesadaranku sendiri"),
        "profile_photo" to Pair("Profile photo", "Foto profil"),

        // === STATISTIC STATUS ===

        // === DAY NAMES ===
        "stat_day_sun" to Pair("Sun", "Min"),
        "stat_day_mon" to Pair("Mon", "Sen"),
        "stat_day_tue" to Pair("Tue", "Sel"),
        "stat_day_wed" to Pair("Wed", "Rab"),
        "stat_day_thu" to Pair("Thu", "Kam"),
        "stat_day_fri" to Pair("Fri", "Jum"),
        "stat_day_sat" to Pair("Sat", "Sab"),

        // === DETOX STREAK ===

        // === TIME OPTIONS ===
        "time_90min_desc" to Pair("Fairly relaxed", "Oke lah"),

        // === BADGE ===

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
        "social_lock_mushaf_hint" to Pair("Tap the button below to open the Mushaf.\nPages you read are detected automatically.", "Ketuk tombol di bawah untuk membuka Mushaf.\nHalaman yang dibaca akan otomatis terdeteksi."),
        "btn_unlock" to Pair("Unlock", "Buka Kunci"),
        "btn_close" to Pair("Close", "Tutup"),

        // === ONBOARDING ===
        "onboarding_default_username" to Pair("User#{0}", "Fulan#{0}"),

        // === PERMISSIONS ===

        // === APP SELECTION ===

        // === TIME OPTIONS ===
        "time_30min_desc" to Pair("On the way to a sharper mind", "OTW IQ di atas 100, bos"),
        "time_45min_desc" to Pair("Highly Recommended", "Sangat Direkomendasikan"),
        "time_60min_desc" to Pair("Recommended", "Direkomendasikan"),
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
        "lock_mercy" to Pair("Good effort! Keep practising.", "Semangat! Terus berlatih ya."),
        "mushaf_error_empty" to Pair("Page not found or the database is empty.", "Halaman tidak ditemukan atau database kosong."),
        "mushaf_error_load" to Pair("Failed to load the Qur'an: {0}", "Gagal memuat Al-Qur'an: {0}"),
        "mushaf_next_page" to Pair("Next page", "Halaman berikutnya"),
        "mushaf_prev_page" to Pair("Previous page", "Halaman sebelumnya"),
        "notif_friction_text" to Pair("Give a reason before opening {0}", "Tulis alasan sebelum membuka {0}"),
        "password_dialog_desc" to Pair("Enter the parent password to turn it off.", "Masukkan password orang tua untuk mematikannya."),
        "password_dialog_title" to Pair("Parent Password", "Password Orang Tua"),
        "perm_granted" to Pair("Already allowed", "Sudah diizinkan"),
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
        "social_choice_ikhlas" to Pair("Stop for the sake of Allah (Recommended)", "Ikhlas karena Allah (Disarankan)"),
        "social_choice_ikhlas_desc" to Pair("Use social media again tomorrow.", "Gunakan media sosial lagi besok."),
        "social_choice_question" to Pair("Now, what is your intention?", "Sekarang, bagaimana niatmu?"),
        "social_choice_title" to Pair("Alhamdulillah!", "Alhamdulillah!"),
        "social_password_desc" to Pair("Enter the password to unlock the app.", "Masukkan password untuk membuka kunci aplikasi."),
        "social_read_count" to Pair("{0} / 5 pages", "{0} / 5 halaman"),
        "social_read_title" to Pair("Read 5 Pages of the Mushaf", "Baca 5 Halaman Mushaf"),
        "social_warn_desc" to Pair("{0} is not on Ungker's block list yet. Enable the restriction to keep your focus protected.", "{0} belum masuk daftar blokir Ungker. Aktifkan pembatasannya agar fokusmu tetap terjaga."),
        "social_offer" to Pair("Read 5 pages of the mushaf to get 30 more minutes.", "Baca 5 halaman mushaf untuk mendapat 30 menit lagi."),
        "lock_app_locked" to Pair("{0} is locked", "{0} terkunci"),
        "lock_add_time" to Pair("Add access time", "Tambah waktu akses"),
        "lock_task" to Pair("Read {0} verses to get {1} minutes.", "Baca {0} ayat untuk mendapat {1} menit."),
        "lock_task_game" to Pair("Put {0} verses in order to get {1} minutes.", "Susun {0} ayat untuk mendapat {1} menit."),
        "lock_use_voice" to Pair("Read aloud", "Baca dengan suara"),
        "lock_word_right" to Pair("right", "benar"),
        "lock_word_wrong" to Pair("wrong place", "salah tempat"),
        "sholat_pledge_mismatch" to Pair("Some letters don't match yet.", "Ada huruf yang belum sama."),
        "mushaf_continue" to Pair("Continue reading", "Lanjutkan membaca"),
        "mushaf_start" to Pair("Start reading", "Mulai membaca"),
        "mushaf_go_to_page" to Pair("Go to page (1–604)", "Ke halaman (1–604)"),
        "mushaf_last_read" to Pair("Last read", "Terakhir dibaca"),
        "mushaf_open" to Pair("Open page", "Buka halaman"),
        "mushaf_page_range" to Pair("Pages {0}–{1}", "Halaman {0}–{1}"),
        "mushaf_by_surah" to Pair("Surah", "Surat"),
        "mushaf_by_juz" to Pair("Juz", "Juz"),
        "mushaf_surah_info" to Pair("{0} verses, page {1}", "{0} ayat, halaman {1}"),
        "tajwid_title" to Pair("Tajweed colours", "Warna tajwid"),
        "tajwid_show" to Pair("Colour the text", "Warnai bacaan"),
        "tajwid_silent" to Pair("Not pronounced", "Tidak dibaca"),
        "tajwid_mad_2" to Pair("Madd, 2 counts", "Mad 2 harakat"),
        "tajwid_mad_246" to Pair("Madd, 2, 4 or 6 counts when stopping here", "Mad 2, 4, atau 6 harakat bila berhenti di sini"),
        "tajwid_mad_45" to Pair("Madd wajib and jaiz, 4–5 counts", "Mad wajib dan jaiz, 4–5 harakat"),
        "tajwid_mad_6" to Pair("Madd lazim, 6 counts", "Mad lazim, 6 harakat"),
        "tajwid_ghunnah" to Pair("Ghunnah: nasal sound for 2 counts", "Gunnah: dengung 2 harakat"),
        "tajwid_idgham_ghunnah" to Pair("Idgham: merged with a nasal sound", "Idgam: melebur dengan dengung"),
        "tajwid_idgham" to Pair("Idgham: merged without a nasal sound", "Idgam: melebur tanpa dengung"),
        "tajwid_ikhfa" to Pair("Ikhfa: softened nasal sound", "Ikhfa: samar dengan dengung"),
        "tajwid_iqlab" to Pair("Iqlab: nun becomes mim", "Iqlab: nun berubah menjadi mim"),
        "tajwid_qalqalah" to Pair("Qalqalah: echoing sound", "Qalqalah: memantul"),
        "mushaf_smaller" to Pair("Smaller text", "Perkecil huruf"),
        "mushaf_larger" to Pair("Larger text", "Perbesar huruf"),
        "mushaf_toggle_bars" to Pair("Show or hide the menu", "Tampilkan atau sembunyikan menu"),
        "quiz_correct" to Pair("Correct!", "Benar!"),
        "screen_title" to Pair("Screen time", "Waktu layar"),
        "screen_of_limit" to Pair("today, {1} left of your {0} limit", "hari ini, sisa {1} dari batas {0}"),
        "screen_over_limit" to Pair("today, {0} over your {1} limit", "hari ini, lewat {0} dari batas {1}"),
        "screen_chart_desc" to Pair("Social media, games and video over the last 7 days. The dashed line is your {0} limit.", "Medsos, game, dan video 7 hari terakhir. Garis putus-putus adalah batas {0}."),
        "screen_locked" to Pair("Locked ({0})", "Terkunci ({0})"),
        "screen_locked_used" to Pair("{0} used today", "Dipakai {0} hari ini"),
        "screen_none_locked" to Pair("Turn on a switch below to lock an app.", "Nyalakan sakelar di bawah untuk mengunci aplikasi."),
        "screen_unlocked" to Pair("Not locked ({0})", "Tidak terkunci ({0})"),
        "screen_lock_all" to Pair("Lock all", "Kunci semua"),
        "screen_unlock_all" to Pair("Unlock all", "Buka semua"),
        "screen_used_today" to Pair("{0}, {1} today", "{0}, {1} hari ini"),
        "screen_no_match" to Pair("No app matches \"{0}\".", "Tidak ada aplikasi bernama \"{0}\"."),
        "screen_unlock_one" to Pair("Unlock {0}?", "Buka kunci {0}?"),
        "screen_unlock_many" to Pair("Unlock {0} apps?", "Buka kunci {0} aplikasi?"),
        "screen_keep_locked" to Pair("Keep locked", "Tetap kunci"),
        "screen_details" to Pair("Today's details", "Rincian hari ini"),
        "screen_days_under" to Pair("Days in a row under {0}", "Hari berturut-turut di bawah {0}"),
        "screen_juz" to Pair("{0} is enough time to read {1} juz (1 juz takes about 35 minutes).", "{0} cukup untuk membaca {1} juz (1 juz sekitar 35 menit)."),
        "settings_turn_off" to Pair("Turn off", "Matikan"),
        "profile_change_photo" to Pair("Change photo", "Ganti foto"),
        "profile_badge_earned" to Pair("Earned", "Sudah didapat"),
        "settings_group_lock" to Pair("Lock", "Kunci"),
        "settings_group_prayer" to Pair("Prayer", "Sholat"),
        "settings_group_display" to Pair("Display", "Tampilan"),
        "settings_group_parent" to Pair("Parent", "Orang tua"),
        "settings_dark_mode" to Pair("Dark mode", "Mode gelap"),
        "settings_parent_on" to Pair("Parent mode is on. Unlocking an app or turning off a setting needs the parent password.", "Mode orang tua aktif. Membuka kunci aplikasi atau mematikan setelan memerlukan password orang tua."),
        "settings_parent_off" to Pair("Parent mode is off. It is chosen during the first setup.", "Mode orang tua tidak aktif. Mode ini dipilih saat pengaturan awal."),
        "ob_start_title" to Pair("Qur'an first, then your feed", "Al-Qur'an dulu, baru medsos"),
        "ob_start_desc" to Pair("UNGKER locks distracting apps and opens them after you read.", "UNGKER mengunci aplikasi pengganggu dan membukanya setelah kamu membaca."),
        "ob_start_button" to Pair("Start", "Mulai"),
        "ob_point_lock" to Pair("Choose the apps to lock and a daily limit.", "Pilih aplikasi yang dikunci dan batas hariannya."),
        "ob_point_read" to Pair("Read a few verses to get access time.", "Baca beberapa ayat untuk mendapat waktu akses."),
        "ob_point_prayer" to Pair("The screen locks when prayer time comes.", "Layar terkunci saat waktu sholat tiba."),
        "ob_overlay_title" to Pair("Display over other apps", "Tampil di atas aplikasi lain"),
        "ob_overlay_desc" to Pair("So the lock screen can cover a locked app. Without this, nothing gets locked.", "Agar layar kunci bisa menutupi aplikasi yang dikunci. Tanpa izin ini, tidak ada yang terkunci."),
        "ob_usage_title" to Pair("Usage access", "Akses data penggunaan"),
        "ob_usage_desc" to Pair("So UNGKER knows which app is open and for how long. The data stays on this phone.", "Agar UNGKER tahu aplikasi apa yang dibuka dan berapa lama. Datanya tetap di HP ini."),
        "ob_accessibility_title" to Pair("Accessibility service", "Layanan aksesibilitas"),
        "ob_accessibility_desc" to Pair("So the lock screen appears the moment a locked app opens.", "Agar layar kunci langsung muncul begitu aplikasi yang dikunci dibuka."),
        "ob_accessibility_how" to Pair("Choose UNGKER, usually under Installed or Downloaded apps, then turn on the switch.", "Pilih UNGKER, biasanya di Aplikasi terinstal atau Aplikasi yang didownload, lalu nyalakan sakelarnya."),
        "ob_find_switch" to Pair("Find UNGKER in the list, then turn on the switch.", "Cari UNGKER di daftar, lalu nyalakan sakelarnya."),
        "ob_battery_title" to Pair("Keep running in the background", "Tetap berjalan di latar belakang"),
        "ob_battery_desc" to Pair("So the system doesn't stop UNGKER to save battery.", "Agar sistem tidak mematikan UNGKER untuk menghemat baterai."),
        "ob_notif_title" to Pair("Notifications", "Notifikasi"),
        "ob_notif_desc" to Pair("For prayer reminders and the lock screen.", "Untuk pengingat sholat dan layar kunci."),
        "ob_location_title" to Pair("Location for prayer times", "Lokasi untuk waktu sholat"),
        "ob_location_desc" to Pair("Optional. Your approximate location is sent to AlAdhan to get accurate prayer times. Without it a city in your time zone is used, and you can pick another later.", "Opsional. Perkiraan lokasimu dikirim ke AlAdhan untuk mengambil jadwal sholat yang akurat. Tanpa izin ini dipakai kota di zona waktumu, dan kota lain bisa dipilih nanti."),
        "ob_allow_popup" to Pair("Choose Allow in the window that appears.", "Pilih Izinkan di jendela yang muncul."),
        "ob_allow" to Pair("Allow", "Izinkan"),
        "ob_open_settings" to Pair("Open settings", "Buka setelan"),
        "ob_skip" to Pair("Skip for now", "Lewati dulu"),
        "ob_restricted_title" to Pair("Is the switch greyed out?", "Sakelarnya tidak bisa ditekan?"),
        "ob_restricted_desc" to Pair("Open App info, tap the three dots at the top right, choose Allow restricted settings, then try again.", "Buka Info aplikasi, ketuk titik tiga di kanan atas, pilih Izinkan setelan terbatas, lalu coba lagi."),
        "ob_open_app_info" to Pair("Open App info", "Buka Info aplikasi"),
        "ob_brand_title" to Pair("Extra setup for {0}", "Setelan tambahan {0}"),
        "ob_brand_desc" to Pair("{0} phones hold back apps in the background. UNGKER cannot check these two settings itself.", "HP {0} menahan aplikasi di latar belakang. Dua setelan ini tidak bisa diperiksa sendiri oleh UNGKER."),
        "ob_brand_popup" to Pair("Pop-ups and lock screen", "Pop-up dan layar kunci"),
        "ob_brand_popup_desc" to Pair("Allow UNGKER to show windows in the background and on the lock screen.", "Izinkan UNGKER menampilkan jendela dari latar belakang dan di layar kunci."),
        "ob_brand_autostart" to Pair("Auto-start", "Mulai otomatis"),
        "ob_brand_autostart_desc" to Pair("Let UNGKER start by itself after the phone restarts.", "Izinkan UNGKER menyala sendiri setelah HP dihidupkan ulang."),
        "ob_brand_done" to Pair("I've turned them on", "Sudah saya nyalakan"),
        "ob_apps_title" to Pair("Which apps distract you?", "Aplikasi apa yang mengganggumu?"),
        "ob_apps_desc" to Pair("Choose at least one to lock. You can change this later.", "Pilih minimal satu untuk dikunci. Bisa diubah nanti."),
        "ob_apps_next" to Pair("Lock {0} and continue", "Kunci {0} dan lanjut"),
        "ob_apps_empty" to Pair("No social media or games found on this phone.", "Tidak ada medsos atau game di HP ini."),
        "ob_limit_title" to Pair("Daily limit", "Batas harian"),
        "ob_limit_desc" to Pair("How long social media and games may be used each day.", "Berapa lama medsos dan game boleh dipakai setiap hari."),
        "ob_password_hint" to Pair("At least 4 characters. It cannot be recovered if forgotten.", "Minimal 4 karakter. Tidak bisa dipulihkan bila lupa."),
        "ob_password_show" to Pair("Show password", "Tampilkan password"),
        "ob_password_hide" to Pair("Hide password", "Sembunyikan password"),
        "ob_name_label" to Pair("Name (optional)", "Nama (opsional)"),
        "ob_finish" to Pair("Finish", "Selesai"),
        "settings_group_about" to Pair("About", "Tentang"),
        "about_fonts" to Pair("Qur'an text and font licenses", "Sumber teks Al-Qur'an dan huruf"),
        "about_fonts_desc" to Pair("Tanzil.net, quran-tajweed, Scheherazade New, Gabarito", "Tanzil.net, quran-tajweed, Scheherazade New, Gabarito"),
        "about_prayer" to Pair("Prayer times", "Jadwal sholat"),
        "about_prayer_online" to Pair("From the internet (AlAdhan), saved until %s. Your approximate location is sent to get them.", "Dari internet (AlAdhan), tersimpan sampai %s. Perkiraan lokasimu dikirim untuk mengambilnya."),
        "about_prayer_offline" to Pair("Calculated on this phone until the internet is available.", "Dihitung di HP ini sampai ada internet."),
        "about_close" to Pair("Close", "Tutup"),
        "widget_countdown" to Pair("in %s", "%s lagi"),
        "widget_streak_one" to Pair("1 day", "1 hari"),
        "widget_streak_days" to Pair("{0} days", "{0} hari"),
        "widget_streak_done" to Pair("Read today", "Sudah baca"),
        "widget_streak_pending" to Pair("Not read yet", "Belum baca"),
        "widget_streak_urgent" to Pair("Read tonight", "Baca malam ini"),
        "widget_streak_start" to Pair("Start today", "Mulai hari ini"),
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
