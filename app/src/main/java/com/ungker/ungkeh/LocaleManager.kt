package com.ungker.ungkeh

import android.content.Context
import android.content.SharedPreferences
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
        "welcome_desc" to Pair("Ungker helps you control screen time and focus on what truly matters.", "Ungker hadir untuk membantumu mengendalikan waktu layar dan fokus pada hal yang benar-benar penting."),
        "lock_app_title" to Pair("Block Distracting Apps", "Kunci Aplikasi Pengganggu"),
        "lock_app_desc" to Pair("Ungker will automatically lock social media & games when you exceed daily time limit.", "Ungker akan mengunci otomatis aplikasi media sosial & game saat kamu sudah melewati batas waktu harian."),
        "read_quran_title" to Pair("Read Quran, Unlock Access", "Baca Qur'an, Buka Kunci"),
        "read_quran_desc" to Pair("How to unlock? Simply read a few verses of the Quran. Productive and blessed.", "Cara membuka kunci? Cukup baca beberapa ayat Al-Qur'an. Produktif dan berkah sekaligus."),
        "prayer_title" to Pair("Prayer Time Reminders", "Pengingat Waktu Sholat"),
        "prayer_desc" to Pair("Screen will automatically lock during prayer times. Don't let gadgets distract you from your obligation.", "Layar akan terkunci otomatis saat waktu sholat tiba. Jangan sampai gadget melalaikanmu dari kewajiban."),
        
        // === ONBOARDING - PERMISSION PAGE ===
        "permission_title" to Pair("Enable Permissions", "Aktifkan Izin"),
        "permission_subtitle" to Pair("All permissions below are REQUIRED for Ungker to work.", "Semua izin berikut WAJIB diaktifkan agar Ungker bisa berjalan."),
        "permission_overlay_title" to Pair("Display Over Apps", "Tampil di Atas Aplikasi"),
        "permission_overlay_desc" to Pair("So lock screen can appear over other apps.", "Agar layar kunci bisa muncul di atas aplikasi lain."),
        "permission_usage_title" to Pair("Usage Access", "Akses Data Penggunaan"),
        "permission_usage_desc" to Pair("To detect which app is currently active.", "Untuk mendeteksi aplikasi mana yang sedang aktif."),
        "permission_battery_title" to Pair("Ignore Battery Optimization", "Matikan Optimasi Baterai"),
        "permission_battery_desc" to Pair("REQUIRED so Ungker stays active in background.", "WAJIB agar Ungker tetap aktif di latar belakang."),
        "permission_next" to Pair("Next →", "Lanjut →"),
        "permission_button_enabled" to Pair("Next →", "Lanjut →"),
        "permission_button_disabled" to Pair("Must Enable All Permissions", "Wajib Mengaktifkan Semua Izin"),
        
        // === ONBOARDING - ACCESSIBILITY ===
        "accessibility_title" to Pair("Enable Accessibility", "Aktifkan Aksesibilitas"),
        "accessibility_subtitle" to Pair("REQUIRED for lock screen to work on all phones", "WAJIB untuk layar kunci bekerja di semua HP"),
        "accessibility_why_title" to Pair("📱 Why is it needed?", "📱 Mengapa perlu?"),
        "accessibility_why_desc" to Pair("Oppo, Xiaomi, Vivo, etc block startActivity from background service. Accessibility is the only way to show auto lock screen.", "HP Oppo, Xiaomi, Vivo, dll memblokir startActivity dari background service. Aksesibilitas adalah satu-satunya cara untuk menampilkan layar kunci otomatis."),
        "accessibility_privacy_title" to Pair("🔒 Privacy", "🔒 Privasi"),
        "accessibility_privacy_desc" to Pair("Ungker does NOT read, collect, or send your screen content anywhere. Only detects app names you open.", "Ungker TIDAK membaca, mengumpulkan, atau mengirim konten layarmu ke mana pun. Hanya mendeteksi nama aplikasi yang dibuka."),
        "accessibility_enabled" to Pair("Accessibility Enabled ✓", "Aksesibilitas Aktif ✓"),
        "accessibility_disabled" to Pair("Open Accessibility Settings →", "Buka Pengaturan Aksesibilitas →"),
        
        // === ONBOARDING - BATTERY ===
        "battery_title" to Pair("Disable Battery Optimization", "Matikan Optimasi Baterai"),
        "battery_subtitle" to Pair("REQUIRED so Ungker stays active in background and isn't killed by the system.", "WAJIB agar Ungker tetap aktif di latar belakang dan tidak dimatikan oleh sistem."),
        "battery_why_title" to Pair("💡 Why is this mandatory?", "💡 Mengapa ini wajib?"),
        "battery_why_desc" to Pair("Android aggressively kills long-running apps to save battery. If not disabled, Ungker may fail to lock apps when you need it.", "Android secara agresif mematikan aplikasi yang berjalan lama untuk hemat baterai. Jika tidak dimatikan, Ungker mungkin gagal mengunci aplikasi saat kamu membutuhkannya."),
        "battery_enabled" to Pair("Allowed ✓", "Sudah Diizinkan ✓"),
        "battery_disabled" to Pair("Disable Battery Optimization →", "Matikan Optimasi Baterai →"),
        
        // === ONBOARDING - GPS ===
        "gps_title" to Pair("Detect Location", "Deteksi Lokasi"),
        "gps_subtitle" to Pair("Prayer times depend on your location for 100% accuracy.", "Waktu salat sangat bergantung pada posisimu saat ini agar akurasinya 100% pas."),
        "gps_loading" to Pair("📡 Searching GPS signal...", "📡 Sedang mencari sinyal GPS..."),
        "gps_loading_desc" to Pair("Make sure you're outdoors", "Pastikan berada di tempat terbuka"),
        "gps_success" to Pair("✅ Location Locked", "Lokasi Berhasil Dikunci"),
        "gps_no_permission" to Pair("📍 Location Permission Not Granted", "📍 Izin Lokasi Belum Ada"),
        "gps_no_signal" to Pair("📍 GPS Not Active", "GPS belum aktif"),
        "gps_button_get" to Pair("Get Location Automatically", "Dapatkan Lokasi Otomatis"),
        "gps_button_get_again" to Pair("Get Location Again", "Dapatkan Ulang"),
        "gps_button_use" to Pair("Use & Next →", "Gunakan & Lanjut →"),
        "gps_button_use_default" to Pair("Use Jakarta Location (Manual) →", "Gunakan Lokasi Jakarta (Manual) →"),
        "gps_coord_format" to Pair("Coordinates: {0}, {1}", "Koordinat: {0}, {1}"),
        "gps_tz_format" to Pair("Timezone: UTC+{0}", "Zona Waktu: UTC+{0}"),
        
        // === ONBOARDING - APP SELECTION ===
        "app_selection_title" to Pair("Select Apps to Block", "Pilih Aplikasi yang Diblokir"),
        "app_selection_desc" to Pair("Which apps do you want to limit?", "Aplikasi mana yang ingin kamu batasi?"),
        "app_selected" to Pair("selected", "terpilih"),
        "app_select_all" to Pair("SELECT ALL", "PILIH SEMUA"),
        "app_deselect_all" to Pair("DESELECT ALL", "HAPUS SEMUA"),
        "app_category_social" to Pair("Social Media", "Sosial Media"),
        "app_category_game" to Pair("Game", "Game"),
        "app_category_entertainment" to Pair("Entertainment", "Hiburan"),
        
        // === ONBOARDING - TIME LIMIT ===
        "time_limit_title" to Pair("Set Daily Limit", "Atur Batas Harian"),
        "time_limit_desc" to Pair("How much social media & gaming time per day is acceptable for you?", "Berapa lama waktu medsos & game per hari yang masih bisa diterima?"),
        "time_limit_minutes" to Pair("minutes", "menit"),
        "time_limit_hours" to Pair("hours", "jam"),
        
        // === ONBOARDING - ROLE ===
        "role_title" to Pair("Choose Your Role", "Pilih Peranmu"),
        "role_personal_title" to Pair("Personal", "Personal"),
        "role_personal_desc" to Pair("I want to control my own screen time", "Saya ingin mengontrol waktu layar saya sendiri"),
        "role_parent_title" to Pair("Parent", "Orang Tua"),
        "role_parent_desc" to Pair("I want to monitor my child's phone usage", "Saya ingin memantau penggunaan HP anak"),
        
        // === ONBOARDING - PASSWORD ===
        "password_title" to Pair("Set Parent Password", "Atur Password Orang Tua"),
        "password_desc" to Pair("This password is used to override settings.", "Password ini digunakan untuk mengubah pengaturan."),
        "password_enter" to Pair("Enter password", "Masukkan password"),
        "password_confirm" to Pair("Confirm password", "Konfirmasi password"),
        "password_mismatch" to Pair("Passwords don't match!", "Password tidak cocok!"),
        
        // === ONBOARDING - NAME ===
        "name_title" to Pair("What's Your Name?", "Siapa Namamu?"),
        "name_placeholder" to Pair("Your name...", "Nama kamu..."),
        "name_default" to Pair("Fulan", "Fulan"),
        
        // === MAIN TABS ===
        "tab_home" to Pair("Home", "Beranda"),
        "tab_apps" to Pair("Apps", "Aplikasi"),
        "tab_quran" to Pair("Quran", "Quran"),
        "tab_stats" to Pair("Stats", "Statistik"),
        "tab_profile" to Pair("Profile", "Profil"),
        
        // === HOME SCREEN ===
        "home_remaining_time" to Pair("Remaining Access Time", "Sisa Waktu Akses"),
        "home_blocked_apps" to Pair("Blocked Apps", "Aplikasi Terblokir"),
        "home_add_time" to Pair("Add", "Tambah"),
        "home_max_reached" to Pair("Time already maximum (1 Hour)!", "Waktu sudah maksimal (1 Jam)!"),
        "home_cooldown" to Pair("Cooldown active! Wait {0}m {1}s more", "Cooldown aktif! Tunggu {0}m {1}d lagi"),
        "home_unprotected_title" to Pair("Apps Not Secured", "Aplikasi Belum Diamankan"),
        "home_unprotected_desc" to Pair("{0} apps can cause doomscrolling", "{0} apps bisa buat doomscroll"),
        "home_others" to Pair("+{0} others", "+{0} lainnya"),
        "home_see_app_list" to Pair("See in App List", "Lihat di Daftar Aplikasi"),
        "home_greeting" to Pair("Assalamu'alaikum,", "Assalamu'alaikum,"),
        "home_motivation_title" to Pair("Today's Motivation", "Motivasi Hari Ini"),
        "home_activity_today" to Pair("Today's Activity", "Aktivitas Hari Ini"),
        "home_stat_access" to Pair("Social Media & Game Access", "Akses Medsos & Game"),
        "home_stat_locked" to Pair("Locked Apps", "Aplikasi Dikunci"),
        "home_read_progress" to Pair("Reading Progress", "Progres Membaca"),
        "home_verses_today" to Pair("{0} Verses Today", "{0} Ayat Hari Ini"),
        "home_total" to Pair("Total", "Total"),
        "home_streak_days" to Pair("Streak {0} days", "Streak {0} hari"),
        "home_compatibility_warning" to Pair("Device Optimization Detected", "Optimasi Perangkat Terdeteksi"),
        "home_compatibility_desc" to Pair("Your phone system limits auto lock screen features. Please enable the following permissions for UNGKER to work 100%:", "Sistem HP Anda membatasi fitur lock screen otomatis. Mohon aktifkan izin berikut agar UNGKER bisa berfungsi 100%:"),
        "home_battery_opt" to Pair("Ignore Battery Optimization", "Abaikan Optimasi Baterai"),
        "home_lock_screen_perm" to Pair("Lock Screen Permission (Android 14)", "Izin Tampil di Layar Kunci (Android 14)"),
        "home_exact_alarm" to Pair("Exact Alarm Permission (Required)", "Izin Penjadwalan Tepat (Wajib)"),
        "home_popup_bg" to Pair("Background Pop-up Display", "Tampil Pop-up Latar Belakang"),
        "home_display_lock" to Pair("Display on Lock Screen", "Tampil di Kunci Layar"),
        "home_autostart" to Pair("Auto-start Permission", "Izin Auto-start"),
        "home_floating_window" to Pair("Floating Window Permission (Oppo/Realme/Vivo)", "Izin Jendela Mengambang (Oppo/Realme/Vivo)"),
        "home_already_enabled" to Pair("I've Enabled It ✅", "Sudah Saya Aktifkan ✅"),
        "home_oem_manual_desc" to Pair("After UNGKER switch in settings is active, click the button above to remove this warning.", "Setelah saklar UNGKER di pengaturan aktif, klik tombol di atas untuk menghilangkan peringatan ini."),
        "home_searching_location" to Pair("Searching location...", "Mencari lokasi..."),
        
        // === PRAYER NAMES ===
        "prayer_subuh" to Pair("Subuh", "Subuh"),
        "prayer_dzuhur" to Pair("Dzuhur", "Dzuhur"),
        "prayer_ashar" to Pair("Ashar", "Ashar"),
        "prayer_maghrib" to Pair("Maghrib", "Maghrib"),
        "prayer_isya" to Pair("Isya", "Isya"),
        
        // === JADWAL SHOLAT ===
        "sholat_card_title" to Pair("Prayer Schedule", "Jadwal Sholat"),
        "sholat_picker_title" to Pair("Select City", "Pilih Kota"),
        "sholat_picker_desc" to Pair("Select the city closest to your location:", "Pilih kota terdekat dengan lokasimu:"),
        "sholat_picker_close" to Pair("Close", "Tutup"),
        
        // === APP LIST ===
        "app_list_main_title" to Pair("FOCUS PROTECTION", "PROTEKSI FOKUS"),
        "app_list_sub_title" to Pair("App List", "Daftar Aplikasi"),
        "app_list_locked_count" to Pair("{0} Locked", "{0} Terkunci"),
        "app_list_installed" to Pair("Installed Apps ({0})", "Aplikasi Terpasang ({0})"),
        "app_list_category_others" to Pair("Others", "Lainnya"),
        "app_list_btn_all" to Pair("ALL", "SEMUA"),
        "app_list_btn_cancel" to Pair("CANCEL", "BATAL"),
        
        // === STATISTIC ===
        "stat_title" to Pair("Statistics", "Statistik"),
        "stat_subtitle" to Pair("Monitor your focus progress", "Pantau perkembangan fokusmu"),
        "stat_daily_limit" to Pair("Daily Limit", "Batasan Harian"),
        "stat_total_social" to Pair("Total Social Media", "Total Sosial Media"),
        "stat_apps_blocked" to Pair("Blocked Apps", "Aplikasi Terblokir"),
        "stat_less_75" to Pair("< 75%", "< 75%"),
        "stat_75_100" to Pair("75-100%", "75-100%"),
        "stat_over_100" to Pair("> 100%", "> 100%"),
        "stat_detox_streak" to Pair("Detox Streak", "Streak Detox Medsos"),
        "stat_detox_desc" to Pair("{0} consecutive days medsos & game < {1}", "{0} hari berturut-turut medsos & game < {1}"),
        "stat_total_verses" to Pair("Total Verses Read", "Total Ayat Dibaca"),
        "stat_focus_time" to Pair("Focus Time", "Waktu Fokus"),
        "stat_entertainment" to Pair("Entertainment & Social", "Hiburan & Sosmed"),
        "stat_duration_7days" to Pair("Duration (hours) last 7 days", "Durasi (jam) 7 hari terakhir"),
        "stat_screen_time_highest" to Pair("Highest Screen Time", "Waktu Layar Tertinggi"),
        "stat_no_data" to Pair("No usage data today.", "Tidak ada data penggunaan hari ini."),
        "stat_reflection_title" to Pair("Time Reflection", "Renangan Waktu"),
        "stat_reflection_quote" to Pair("If my screen time was used for Quran reading", "Seandainya Waktu Layarku Kupakai Untuk Membaca Qur'an"),
        "stat_reflection_would" to Pair("I would get", "Aku bakal dapat"),
        "stat_reflection_juz" to Pair("juz", "juz"),
        "stat_reflection_from" to Pair("of {0} minutes screen time today", "dari {0} menit waktu layarmu hari ini"),
        "stat_reflection_approx" to Pair("(1 juz ≈ 35 min reading)", "(1 juz ≈ 35 menit membaca)"),
        "stat_no_data_reflection" to Pair("No usage data today", "Belum ada data penggunaan hari ini"),
        
        // === MUSHAF ===
        "mushaf_title" to Pair("Al-Quran", "Al-Qur'an"),
        "mushaf_subtitle" to Pair("Select an activity", "Pilih aktivitas yang ingin kamu lakukan"),
        "mushaf_read" to Pair("Mushaf", "Mushaf"),
        "mushaf_read_desc" to Pair("Read Quran per page", "Baca Al-Qur'an per halaman"),
        "mushaf_puzzle" to Pair("Connect Verses", "Susun Ayat"),
        "mushaf_puzzle_desc" to Pair("Arrange selected verse fragments", "Susun potongan ayat pilihanmu"),
        "mushaf_page_title" to Pair("Mushaf", "Mushaf"),
        "mushaf_continue_page" to Pair("🕒 Continue Page {0}", "🕒 Lanjut Hal {0}"),
        "mushaf_bookmark" to Pair("🔖 Bookmark", "🔖 Bookmark"),
        "mushaf_search_placeholder" to Pair("Search page (1-604)", "Cari halaman (1–604)"),
        "mushaf_page_label" to Pair("Page", "Hal"),
        "mushaf_juz_label" to Pair("Juz", "Juz"),
        "mushaf_progress_juz" to Pair("Juz {0} Progress", "Progres Juz {0}"),
        "mushaf_page_of" to Pair("Page {0} of {1}", "Halaman {0} dari {1}"),
        "mushaf_back" to Pair("Back", "Kembali"),
        
        // === QUIZ / SAMBUNG AYAT ===
        "quiz_title" to Pair("Connect Verses", "Sambung Ayat"),
        "quiz_search_placeholder" to Pair("Search Surah or Number...", "Cari Surah atau Nomor..."),
        "quiz_select_surah" to Pair("Choose Your Memorized Surah", "Pilih Surah Hafalanmu"),
        "quiz_not_found" to Pair("Surah not found", "Surah tidak ditemukan"),
        "quiz_config_title" to Pair("Session Configuration", "Konfigurasi Sesi"),
        "quiz_config_tip" to Pair("Select the range of verses you have memorized for more effective practice.", "Pilih rentang ayat yang sudah kamu hafal agar kuis lebih efektif."),
        "quiz_verse_range" to Pair("Verse Range", "Rentang Ayat"),
        "quiz_from_ayah" to Pair("From Ayah", "Dari Ayat"),
        "quiz_to_ayah" to Pair("To", "Sampai"),
        "quiz_question_count" to Pair("Number of Questions", "Jumlah Soal"),
        "quiz_available_verses" to Pair("{0} verses selected", "{0} ayat terpilih"),
        "quiz_start_button" to Pair("START NOW", "MULAI SEKARANG"),
        "quiz_preparing" to Pair("Preparing memorization...", "Menyiapkan hafalan..."),
        "quiz_no_verses" to Pair("No matching verses found.", "Tidak ada ayat yang cocok."),
        "quiz_no_verses_desc" to Pair("Maybe the verse range is too short or word criteria not met.", "Mungkin rentang ayat terlalu pendek atau kriteria kata tidak terpenuhi."),
        "quiz_amazing" to Pair("Amazing!", "Luar Biasa!"),
        "quiz_keep_practicing" to Pair("Keep Practicing!", "Terus Berlatih!"),
        "quiz_result_correct" to Pair("{0} / {1} correct verses", "{0} / {1} ayat benar"),
        "quiz_training_mode" to Pair("Training Mode (No Credit)", "Mode Latihan (Tanpa Kredit)"),
        "quiz_done" to Pair("Done", "Selesai"),
        "quiz_question_num" to Pair("Question {0} of {1}", "Soal {0} dari {1}"),
        "surah_format" to Pair("Surah {0}", "Surah {0}"),
        "quiz_instruction" to Pair("Arrange these verse fragments:", "Susunlah potongan ayat ini:"),
        "quiz_tap_hint" to Pair("Tap words below to arrange the verse", "Ketuk kata di bawah untuk menyusun ayat"),
        "quiz_try_again" to Pair("TRY AGAIN", "COBA LAGI"),
        
        // === PROFILE ===
        "profile_identity_card" to Pair("Identity Card", "Kartu Identitas"),
        "profile_edit_name" to Pair("Edit Name", "Edit Nama"),
        "profile_stat_ayat" to Pair("Ayah", "Ayat"),
        "profile_stat_badge" to Pair("Badge", "Badge"),
        "profile_stat_streak" to Pair("Streak", "Streak"),
        "profile_badge_cabinet" to Pair("Badge Cabinet", "Lemari Badge"),
        "profile_badge_unlocked_count" to Pair("{0}/{1} unlocked", "{0}/{1} terbuka"),
        
        // === SETTINGS ===
        "settings_language_label" to Pair("Language", "Bahasa"),
        "settings_language_desc" to Pair("Change app language", "Ubah bahasa aplikasi"),
        "settings_deep_friction_title" to Pair("Deep Friction 🧠", "Deep Friction 🧠"),
        "settings_deep_friction_desc" to Pair("Ask for reason before opening frequently used apps.", "Menanyakan alasan sebelum membuka aplikasi yang sering digunakan."),
        "settings_sholat_lock_title" to Pair("Sholat Lock 🕌", "Lock Sholat 🕌"),
        "settings_sholat_lock_desc" to Pair("Automatically lock screen during prayer time.", "Mengunci layar otomatis saat waktu sholat tiba."),
        "settings_prayer_notif_title" to Pair("Prayer Reminder 🔔", "Pengingat Sholat 🔔"),
        "settings_prayer_notif_desc" to Pair("Notification before adzan", "Notifikasi sebelum adzan"),
        "settings_notif_before" to Pair("Notification {0} minutes before adzan", "Notifikasi {0} menit sebelum adzan"),
        "settings_notif_example" to Pair("Example: Dzuhur (12:00) -> Notif {0} minutes before", "Contoh: Dzuhur (12:00) -> Notif {0} menit"),
        
        // === DEEP FRICTION ACTIVITY ===
        "df_question" to Pair("Why do you want to open {0} now?", "Kenapa kamu mau buka {0} sekarang?"),
        "df_placeholder" to Pair("Write your reason here (min. 10 characters)...", "Tulis alasanmu di sini (min. 10 karakter)..."),
        "df_submit" to Pair("Send reason", "Kirim alasan"),
        "df_cancel" to Pair("Nevermind, close it", "Gak jadi deh, tutup aja"),
        "df_ai_header" to Pair("💬 Message from someone unknown:", "💬 Pesan dari orang tak dikenal:"),
        "df_countdown" to Pair("Opening {0} in...", "Membuka {0} dalam..."),
        "df_success" to Pair("Enjoy using it!", "Selamat menggunakan!"),
        "df_cancel_button" to Pair("Cancel & Close", "Batalkan & Tutup"),
        
        // === CLAUDE API CLIENT (AI Responses) ===
        "ai_invalid_input" to Pair("Write properly, buddy", "Kalau nulis yang benar kocak"),
        
        "ai_konyol_1" to Pair("Classic reason, haha. But okay, don't forget to pray! 😂", "Alasan klasik nih, haha. Tapi ya udah, jangan lupa sholat ya! 😂"),
        "ai_konyol_2" to Pair("Very random, but okay. Don't forget to read Quran too.", "Random banget, tapi oke lah. Jangan sampai lupa ngaji juga."),
        "ai_konyol_3" to Pair("Make your boredom productive, like listening to murottal for example.", "Gabutnya produktif dikit lah, sambil dengerin murottal gitu misalnya."),
        "ai_konyol_4" to Pair("Wkwk, quite something. But stay serious, don't be late for your connection with the Creator.", "Wkwk ada-ada aja. Tapi tetep, urusan sama Yang Di Atas jangan telat."),
        "ai_konyol_5" to Pair("Funny reason, but don't be so funny that you forget prayer time.", "Lucu juga alasannya, tapi jangan selucu itu sampai lupa waktu sholat."),
        "ai_konyol_6" to Pair("Okay, forgiven because of your honesty. But still, pray on time!", "Oke, dimaafin karena jujur. Tapi tetep harus sholat tepat waktu ya!"),
        "ai_konyol_7" to Pair("Sure, Mr./Ms. Random. Remember to read Quran when you're not bored anymore.", "Iya deh si paling random. Inget ngaji ya kalau udah nggak gabut."),
        "ai_konyol_8" to Pair("Hehe, crazy indeed. But seriously, don't skip your prayers.", "Hehe, gila sih. Tapi serius, sholatnya jangan ditinggalin ya."),
        "ai_konyol_9" to Pair("Hahaha, go ahead. But remember, the hereafter is still number one! ☝️", "Hahaha, ya udah sana. Tapi inget, akhirat tetep nomor satu! ☝️"),
        
        "ai_serius_1" to Pair("Feeling heavy? Hang in there! Don't forget to pour your heart to Allah through prayer.", "Lagi berat ya? Semangat! Jangan lupa curhatnya ke Allah lewat sholat."),
        "ai_serius_2" to Pair("I feel you. Take a deep breath, then try to calm your heart with Quran reading.", "I feel you. Tarik napas dulu, nanti coba tenangin hati pakai ngaji."),
        "ai_serius_3" to Pair("Being tired is natural, but prayer is what brings peace. Stay strong!", "Capek itu wajar, tapi sholat itu yang bikin tenang. Semangat ya!"),
        "ai_serius_4" to Pair("Need a break? Fair. Hope your heart feels cooler after prayer.", "Butuh jeda ya? Fair. Semoga abis sholat hatinya jadi lebih adem."),
        "ai_serius_5" to Pair("Life can be that ironic sometimes. Take a moment to read Quran so you don't lose balance.", "Emang kadang hidup sebercanda itu. Sempetin ngaji biar nggak oleng."),
        "ai_serius_6" to Pair("Dizzy? Try taking wudhu then pray, it will definitely feel different.", "Lagi pusing ya? Coba deh wudhu dulu terus sholat, pasti beda rasanya."),
        "ai_serius_7" to Pair("It's okay to rest. Come back with your best version after reading Quran.", "Gapapa rehat dulu. Nanti balik lagi dengan versi terbaikmu setelah ngaji."),
        "ai_serius_8" to Pair("Stay strong! Don't let worldly problems distance you from prayer.", "Stay strong! Jangan sampe masalah dunia bikin kamu jauh dari sholat."),
        "ai_serius_9" to Pair("Be patient, there's always a way. Come on, calm yourself through tilawah.", "Sabar ya, semua pasti ada jalannya. Yuk, tenangin diri lewat tilawah."),
        
        "ai_umum_1" to Pair("Okay, go ahead if it's important, but don't let prayer pass by. 🙏", "Oke, lanjutin aja kalau penting, tapi sholat jangan sampe kelewat ya. 🙏"),
        "ai_umum_2" to Pair("Ready, as long as you spend a moment reading Quran so your day becomes more blessed.", "Siap, asalkan nanti sempetin ngaji bentar biar makin berkah harinya."),
        "ai_umum_3" to Pair("Sure, but keep track of time, don't forget your worship.", "Boleh kok, tapi tetep inget waktu ya, jangan lupa ibadah juga."),
        "ai_umum_4" to Pair("Go for it, as long as obligations remain the main priority. Spirit!", "Gaskeun, asal kewajiban tetep jadi prioritas utama. Semangat!"),
        "ai_umum_5" to Pair("Focus on finishing your business, then heal through prayer.", "Fokus selesaikan urusannya ya, terus nanti healing-nya lewat sholat."),
        "ai_umum_6" to Pair("Valid reason. When you're free, continue with tilawah.", "Valid sih alasannya. Nanti kalau udah senggang, lanjut tilawah ya."),
        "ai_umum_7" to Pair("Sip, the important thing is to stay productive and not forget prayer time. ✨", "Sip, yang penting tetep produktif dan nggak lupa waktu sholat. ✨"),
        "ai_umum_8" to Pair("Okay, but promise to spend a moment reading Al-Quran after this.", "Oke deh, tapi janji ya habis ini sempetin baca Al-Quran bentar."),
        "ai_umum_9" to Pair("Continue for now, but ensure your heart remains calm with dhikr or prayer.", "Lanjut aja dulu, tapi pastiin hati tetep tenang dengan dzikir atau sholat."),
        
        // === LOCK SERVICES ===
        "service_usage_perm" to Pair("Click to grant Usage Access permission", "Klik untuk memberikan izin Akses Penggunaan"),
        "service_protecting" to Pair("Protecting your focus...", "Melindungi fokusmu..."),
        "service_app_not_enabled" to Pair("This social media app's restriction is not enabled yet.", "Aplikasi media sosial ini belum diaktifkan pembatasannya."),
        
        // === SOCIAL MEDIA LOCK ===
        "soc_lock_enable_now" to Pair("Enable Restriction Now", "Aktifkan Pembatasan Sekarang"),
        "soc_lock_exit" to Pair("Exit & Close App", "Keluar & Tutup Aplikasi"),
        "soc_lock_password_placeholder" to Pair("Enter password", "Masukkan password"),
        
        // === SHOLAT LOCK ===
        "sholat_lock_promise_placeholder" to Pair("Type promise here... (Pay attention to capitalization and punctuation)", "Ketik janji di sini... (Perhatikan huruf besar kecil dan tanda baca)"),
        
        "permission_disclosure_title" to Pair("Accessibility Service", "Layanan Aksesibilitas (Accessibility)"),
        "permission_disclosure_desc" to Pair("Ungker uses Accessibility Service ONLY to detect foreground apps you are opening. This is required to show the Quran lock screen stably on various phone brands (Oppo, Xiaomi, Vivo, etc).\n\nWe GUARANTEE that we do NOT read, collect, or send your screen content anywhere.", "Ungker menggunakan Layanan Aksesibilitas HANYA untuk mendeteksi aplikasi foreground yang sedang Anda buka. Ini diperlukan untuk memunculkan layar kunci Al-Qur'an secara stabil di berbagai merk HP (Oppo, Xiaomi, Vivo, dll).\n\nKami MENJAMIN tidak membaca, mengumpulkan, atau mengirimkan konten layar Anda."),
        "permission_disclosure_agree" to Pair("I UNDERSTAND & AGREE", "SAYA MENGERTI & SETUJU"),
        "permission_disclosure_cancel" to Pair("Cancel", "Batalkan"),
        
        // === APP LIST ===
        "app_list_title" to Pair("App Protection", "Proteksi Fokus"),
        "app_list_subtitle" to Pair("App List", "Daftar Aplikasi"),
        "app_list_blocked" to Pair("Blocked", "Terblokir"),
        "app_list_protection_active" to Pair("Protection Active", "Sistem Proteksi Aktif"),
        "app_list_no_protection" to Pair("No Protection Yet", "Belum Ada Proteksi"),
        "app_list_search" to Pair("Search apps...", "Cari aplikasi..."),
        
        // === PROFILE ===
        "profile_title" to Pair("Profile", "Profil"),
        "profile_settings" to Pair("Settings", "Pengaturan"),
        "profile_settings_desc" to Pair("Manage features settings", "Atur fitur pengaturan"),
        "profile_feature_settings" to Pair("Feature Settings", "Pengaturan Fitur"),
        "profile_badge_title" to Pair("Badge Cabinet", "Lemari Badge"),
        "profile_badge_unlocked" to Pair("unlocked", "terbuka"),
        "profile_ayat" to Pair("Verses", "Ayat"),
        "profile_streak" to Pair("Streak", "Streak"),
        
        // === SETTINGS ===
        "settings_title" to Pair("Settings", "Pengaturan"),
        "settings_active_features" to Pair("Active Features", "Fitur Aktif"),
        "settings_language" to Pair("Language", "Bahasa"),
        
        // === DEEP FRICTION ===
        "deep_friction_title" to Pair("Deep Friction 🧠", "Deep Friction 🧠"),
        "deep_friction_desc" to Pair("Ask for reason before opening frequently used apps.", "Menanyakan alasan sebelum membuka aplikasi yang sering digunakan."),
        
        // === SHOLAT LOCK ===
        "sholat_lock_title" to Pair("Sholat Lock 🕌", "Lock Sholat 🕌"),
        "sholat_lock_desc" to Pair("Automatically lock screen during prayer time.", "Mengunci layar otomatis saat waktu salat tiba."),
        
        // === PRAYER NOTIFICATION ===
        "prayer_notif_title" to Pair("Prayer Reminder 🔔", "Pengingat Sholat 🔔"),
        "prayer_notif_desc" to Pair("Notification before adzan", "Notifikasi sebelum adzan"),
        "prayer_notif_minutes" to Pair("minutes before adzan", "menit sebelum adzan"),
        
        // === QURAN ===
        "quran_title" to Pair("Al-Quran", "Al-Qur'an"),
        "quran_subtitle" to Pair("Choose activity", "Pilih aktivitas yang ingin kamu lakukan"),
        "quran_mushaf" to Pair("Mushaf", "Mushaf"),
        "quran_mushaf_desc" to Pair("Read Al-Quran per page", "Baca Al-Qu'ran per halaman"),
        "quran_connect_verse" to Pair("Connect Verses", "Sambung Ayat"),
        "quran_connect_desc" to Pair("Arrange selected verses", "Susun potongan ayat pilihanmu"),
        "quran_streak" to Pair("Streak", "Streak"),
        "quran_streak_desc" to Pair("days!", "hari!"),
        "quran_streak_start" to Pair("Start your streak", "Mulai Streak-mu"),
        "quran_streak_start_desc" to Pair("Read mushaf today to start", "Baca mushaf hari ini untuk memulai"),
        
        // === MUSHAF ===
        "mushaf_title" to Pair("Mushaf", "Mushaf"),
        "mushaf_page" to Pair("Page", "Halaman"),
        "mushaf_juz" to Pair("Juz", "Juz"),
        "mushaf_last_page" to Pair("Continue Page", "Lanjut Hal"),
        "mushaf_bookmark" to Pair("Bookmark", "Bookmark"),
        "mushaf_search" to Pair("Search page (1-604)", "Cari halaman (1-604)"),
        "mushaf_reading" to Pair("Reading", "Membaca"),
        "mushaf_scroll_down" to Pair("Scroll Down", "Scroll ke Bawah"),
        "mushaf_finish" to Pair("Done", "Selesai"),
        
        // === STATISTICS ===
        "stats_title" to Pair("Statistics", "Statistik"),
        "stats_subtitle" to Pair("Monitor your progress", "Pantau perkembangan fokusmu"),
        "stats_daily_limit" to Pair("Daily Limit", "Batasan Harian"),
        "stats_social_media" to Pair("Total Social Media", "Total Sosial Media"),
        "stats_blocked_apps" to Pair("Blocked Apps", "Aplikasi Terblokir"),
        "stats_detox_streak" to Pair("Detox Streak", "Streak Detox Medsos"),
        "stats_detox_streak_desc" to Pair("days consecutively medsos & game <", "hari berturut-turut medsos & game <"),
        "stats_total_verses" to Pair("Verses Read", "Total Ayat Dibaca"),
        "stats_focus_time" to Pair("Focus Time", "Waktu Fokus"),
        "stats_weekly_chart" to Pair("Entertainment & Social", "Hiburan & Sosmed"),
        "stats_weekly_duration" to Pair("Duration (hours) last 7 days", "Durasi (jam) 7 hari terakhir"),
        "stats_top_usage" to Pair("Highest Screen Time", "Waktu Layar Tertinggi"),
        "stats_renungan" to Pair("Time Reflection", "Renungan Waktu"),
        "stats_if_read_quran" to Pair("If I spent screen time reading Quran", "Seandainya Waktu Layarku Kupakai Untuk Membaca Qur'an"),
        "stats_would_get" to Pair("I would get", "Aku bakal dapat"),
        "stats_juz" to Pair("juz", "juz"),
        "stats_from_minutes" to Pair("of your screen time today", "dari menit waktu layarmu hari ini"),
        "stats_one_juz" to Pair("(1 juz ≈ 35 minutes reading)", "(1 juz ≈ 35 menit membaca)"),
        
        // === LOCK SCREEN ===
        "lock_title" to Pair("Break Time 📵", "Waktu Istirahat 📵"),
        "lock_desc" to Pair("Read Al-Quran first to continue", "Baca Al-Qu'ran dulu untuk melanjutkan"),
        "lock_voice" to Pair("Voice Reading", "Baca Suara"),
        "lock_game" to Pair("Word Game", "Game Kata"),
        
        // === SHOLAT LOCK SCREEN ===
        "sholat_lock_title" to Pair("Prayer Time 🕌", "Waktu Sholat 🕌"),
        "sholat_lock_desc" to Pair("Time to pray", "Saatnya menunaikan salat"),
        "sholat_lock_pledge" to Pair("I promise to go pray after doing something with this app, and indeed Allah is All-Seer", "Saya berjanji akan pergi salat setelah melakukan sesuatu dengan aplikasi ini, dan sesungguhnya Allah maha melihat"),
        "sholat_lock_continue" to Pair("Continue", "Lanjutkan"),
        
        // === SOCIAL MEDIA LOCK ===
        "social_lock_title" to Pair("Daily Limit Reached 📱", "Batas Waktu Medsos 📱"),
        "social_lock_desc" to Pair("Time for rest & read Quran 5 pages", "Waktunya Istirahat & Mengaji 5 Halaman"),
        "social_lock_hard" to Pair("Daily Limit Exceeded 🚫", "Batas Harian Terlampaui 🚫"),
        "social_lock_hard_desc" to Pair("You've exceeded bonus 30 min limit. See you tomorrow!", "Sudah melewati batas bonus 30 menit. Sampai jumpa besok!"),
        "social_lock_unlock" to Pair("Unlock Temporarily", "Buka Sementara"),
        "social_lock_minutes" to Pair("+ 30 minutes", "+ 30 menit"),
        
        // === CONFIGURE ===
        "confirm_title" to Pair("Confirm", "Konfirmasi"),
        "confirm_unblock" to Pair("Are you sure you want to unblock this app?", "Apakah kamu yakin mau menonaktifkan pemblokiran untuk aplikasi ini?"),
        "confirm_warning" to Pair("This is for your own good. 🥺🥀", "Ayolah, ini untuk kebaikanmu sendiri. 🥺🥀"),
        "confirm_yes" to Pair("Yes", "Yakin"),
        "confirm_still" to Pair("Still unblock", "Tetap matikan"),
        "confirm_cancel" to Pair("Cancel", "Batal"),
        
        // === PROMISE DIALOG ===
        "promise_title" to Pair("SPIRITUAL PROMISE", "JANJI SPIRITUAL"),
        "promise_desc" to Pair("Type promise to unblock:", "Ketik janji berikut untuk menonaktifkan:"),
        "promise_text" to Pair("I disable this setting with my own awareness", "Aku menonaktifkan pengaturan ini dengan kesadaranku sendiri"),
        "promise_placeholder" to Pair("Type here...", "Ketik di sini..."),
        "promise_confirm" to Pair("CONFIRM", "KONFIRMASI"),
        
        // === PARENT PASSWORD ===
        "parent_password_title" to Pair("PARENT CONFIRMATION", "KONFIRMASI ORANG TUA"),
        "parent_password_desc" to Pair("Enter parent password to unblock this app.", "Masukkan password orang tua untuk menonaktifkan blokir aplikasi ini."),
        "parent_password_enter" to Pair("Password", "Password"),
        "parent_password_error" to Pair("Wrong password!", "Password salah!"),
        "parent_password_unlock" to Pair("UNBLOCK", "BUKA BLOKIR"),
        
        // === GENERAL ===
        "continue" to Pair("Continue", "Lanjutkan"),
        "next" to Pair("Next", "Next"),
        "back" to Pair("Back", "Kembali"),
        "done" to Pair("Done", "Selesai"),
        "save" to Pair("Save", "Simpan"),
        "cancel" to Pair("Cancel", "Batal"),
        "ok" to Pair("OK", "OK"),
        "loading" to Pair("Loading...", "Memuat..."),
        "error" to Pair("Error", "Kesalahan"),
        "success" to Pair("Success", "Berhasil"),
        
        // === BADGES ===
        "badge_rising_sun" to Pair("Rising Sun 🌅", "Rising Sun 🌅"),
        "badge_rising_sun_desc" to Pair("Read Quran in Ungker mushaf between 04:00-06:59", "Membaca Al-Quran di mushaf UNGKER antara jam 04.00–06.59"),
        "badge_too_late" to Pair("Too Late! Go To Sleep 🌙", "Too Late! Go To Sleep 🌙"),
        "badge_too_late_desc" to Pair("Read Quran in Ungker mushaf after 22:00", "Membaca Al-Quran di mushaf UNGKER setelah jam 22.00"),
        "badge_no_brainwash" to Pair("I'm Not Getting Brainwashed! 🛡️", "I'm Not Getting Brainwashed! 🛡️"),
        "badge_no_brainwash_desc" to Pair("Social media & game usage below limit for 3 consecutive days", "Penggunaan medsos & game di bawah batas yang ditentukan selama 3 hari berturut-turut"),
        
        // === TIME FORMATS ===
        "time_minutes" to Pair("m", "m"),
        "time_hours_minutes" to Pair("h m", "j m"),
        
        // === WIDGETS ===
        "widget_app_name" to Pair("UNGKER", "UNGKER"),
        "widget_no_data" to Pair("No data yet", "Belum ada data"),
        "widget_read_quran" to Pair("Read Quran to add app access time", "Baca Quran untuk menambah waktu akses aplikasi"),
        
        // === PROFILE SPECIFIC ===
        "settings_header" to Pair("Settings", "Pengaturan"),
        "active_features" to Pair("Active Features", "Fitur Aktif"),
        "settings_language" to Pair("Language", "Bahasa"),
        "input_5" to Pair("5", "5"),
        "input_20" to Pair("20", "20"),
        "edit_icon" to Pair("✏️", "✏️"),
        "input_name_placeholder" to Pair("Your name...", "Nama kamu..."),
        "button_cancel" to Pair("Cancel", "Batal"),
        "button_save" to Pair("Save", "Simpan"),
        "feature_settings" to Pair("Feature Settings", "Pengaturan Fitur"),
        "feature_settings_desc" to Pair("Manage Deep Friction & Sholat Lock", "Atur Deep Friction & Lock Sholat"),
        "badge_header" to Pair("🏆", "🏆"),
        
        // === PASSWORD DIALOG ===
        "parent_password_title" to Pair("Parent Password", "Password Orang Tua"),
        "parent_password_desc" to Pair("Enter password to change settings.", "Masukkan password untuk mengubah pengaturan."),
        "password_placeholder" to Pair("Password", "Password"),
        "password_wrong" to Pair("Wrong password!", "Password salah!"),
        "button_confirm" to Pair("Confirm", "Konfirmasi"),
        
        // === PROMISE DIALOG SPECIFIC ===
        "promise_title_confirm" to Pair("CONFIRMATION", "KONFIRMASI"),
        "promise_desc_type" to Pair("Type promise to disable:", "Ketik janji berikut untuk menonaktifkan:"),
        "promise_placeholder" to Pair("Type here...", "Ketik di sini..."),
        "button_batal" to Pair("BATAL", "BATAL"),
        
        // === APP LIST SPECIFIC ===
        "app_shield" to Pair("🛡️", "🛡️"),
        "app_search_placeholder" to Pair("Search apps...", "Cari aplikasi..."),
        
        // === ALERT DIALOGS ===
        "dialog_confirm_title" to Pair("CONFIRM", "KONFIRMASI"),
        "dialog_warning_title" to Pair("WARNING", "PERINGATAN"),
        "dialog_unblock_question" to Pair("Are you sure you want to unblock this app?", "Apakah kamu yakin mau menonaktifkan pemblokiran untuk aplikasi ini?"),
        "dialog_unblock_warning" to Pair("This is for your own good. 🥺🥀", "Ayolah, ini untuk kebaikanmu sendiri. 🥺🥀"),
        "dialog_confirm_yes" to Pair("Yes", "Yakin"),
        "dialog_confirm_still" to Pair("Still unblock", "Tetap matikan"),
        
        // === PARENT PASSWORD DIALOG ===
        "parent_confirm_title" to Pair("PARENT CONFIRMATION", "KONFIRMASI ORANG TUA"),
        "parent_confirm_desc" to Pair("Enter parent password to unblock this app.", "Masukkan password orang tua untuk menonaktifkan blokir aplikasi ini."),
        "parent_password_field" to Pair("Password", "Password"),
        "parent_password_error" to Pair("Wrong password!", "Password salah!"),
        "parent_unlock_button" to Pair("UNBLOCK", "BUKA BLOKIR"),
        
        // === PROMISE DIALOG ===
        "promise_dialog_title" to Pair("SPIRITUAL PROMISE", "JANJI SPIRITUAL"),
        "promise_dialog_desc" to Pair("Type promise to unblock:", "Ketik janji berikut untuk menonaktifkan:"),
        "promise_dialog_placeholder" to Pair("Type here...", "Ketik di sini..."),
        "promise_confirm" to Pair("CONFIRM", "KONFIRMASI"),
        
        // === LOCK ACTIVITY ===
        "lock_game_cooldown_title" to Pair("⏳", "⏳"),
        "lock_game_cooldown_heading" to Pair("Game Feature on Cooldown", "Fitur Game Sedang Cooldown"),
        "lock_game_cooldown_desc" to Pair("Wait {0} more seconds or use 'Read Aloud' feature.", "Tunggu {0} detik lagi atau gunakan fitur 'Baca Suara'."),
        "lock_game_try_again" to Pair("Try Again", "Coba Lagi"),
        "lock_puzzle_progress" to Pair("🧩 {0}/{1}", "🧩 {0}/{1}"),
        "lock_puzzle_instruction" to Pair("Arrange these verse fragments:", "Susunlah potongan ayat ini:"),
        "lock_success_emoji" to Pair("🌟", "🌟"),
        "lock_success_title" to Pair("AMAZING!", "MANTAP!"),
        "lock_success_reward" to Pair("+2 Minutes Time Credit", "+2 Menit Kredit Waktu"),
        "lock_session_title" to Pair("Quran Session", "Sesi Mengaji"),
        
        // === LOCK ACTIVITY ===
        "lock_tutorial_toast" to Pair("Complete the challenge to unlock", "Selesaikan tantangan untuk membuka kunci"),
        "lock_puzzle_error" to Pair("Wrong arrangement, try again!", "Susunan masih salah, coba lagi!"),
        "lock_repeat_verse" to Pair("Repeat this verse until green", "Ulangi ayat ini sampai hijau"),
        "lock_surah_label" to Pair("Surah {0}", "Surah {0}"),
        "lock_cannot_speak" to Pair("Can't speak now?", "Tidak dapat berbicara sekarang?"),
        "lock_stt_unavailable" to Pair("❌ Not Available", "❌ Tidak Tersedia"),
        "lock_finish_check" to Pair("✅ Done & Check", "✅ Selesai & Cek"),
        "lock_start_reading" to Pair("▶️ Start Reading", "▶️ Mulai Ngaji"),
        "lock_continue" to Pair("CONTINUE", "LANJUT"),
        "lock_check" to Pair("CHECK", "PERIKSA"),
        "lock_amazing_arabic" to Pair("✅ أحسنت!", "✅ أحسنت!"),
        "lock_next_verse" to Pair("Next Verse →", "Ayat Berikutnya →"),
        "lock_all_done" to Pair("✅ Alhamdulillah! All verses completed.", "✅ Alhmadullillah! Semua ayat selesai."),
        "lock_not_matched" to Pair("❌ Not quite right ({0}/{1} words). Try again.", "❌ Belum pas ({0}/{1} kata). Coba ulangi."),
        "lock_voice_unsupported" to Pair("Voice input not supported on this device", "Input suara tidak didukung di perangkat ini"),
        "lock_voice_alternative" to Pair("You can still practice by tapping the words below", "Kamu masih bisa berlatih dengan mengetuk kata-kata di bawah"),
        "back" to Pair("Back", "Kembali"),
        "lock_voice_ready" to Pair("Ready to listen...", "Siap mendengarkan..."),
        "lock_voice_unavailable" to Pair("Voice recognition is not available on this device", "Voice recognition tidak tersedia di perangkat ini"),
        "lock_listening_verse" to Pair("Listening to verse {0}...", "Mendengarkan ayat {0}..."),
        "lock_connection_lost" to Pair("Connection lost! Switching to quiz mode...", "Koneksi terputus! Mengalihkan ke mode kuis..."),
        "lock_verse_of" to Pair("Verse {0} of {1}", "Ayat {0} dari {1}"),
        "lock_read_this_verse" to Pair("Read this verse", "Bacalah ayat ini"),
        "lock_voice_unsupported" to Pair("⚠️ Voice recognition not supported", "⚠️ Voice recognition tidak didukung"),
        "lock_voice_alternative" to Pair("Use game options below as alternative", "Gunakan opsi game di bawah sebagai alternatif"),
        
        // === STATISTIC ===
        "stat_title" to Pair("Statistics", "Statistik"),
        "stat_subtitle" to Pair("Monitor your focus progress", "Pantau perkembangan fokusmu"),
        "stat_daily_limit" to Pair("Daily Limit", "Batasan Harian"),
        "stat_total_social" to Pair("Total Social Media", "Total Sosial Media"),
        "stat_apps_blocked" to Pair("Apps Blocked", "Aplikasi Terblokir"),
        "stat_less_75" to Pair("< 75%", "< 75%"),
        "stat_75_100" to Pair("75-100%", "75-100%"),
        "stat_over_100" to Pair("> 100%", "> 100%"),
        "stat_total_verses" to Pair("Total Verses Read", "Total Ayat Dibaca"),
        "stat_focus_time" to Pair("Focus Time", "Waktu Fokus"),
        "stat_entertainment" to Pair("Entertainment & Social", "Hiburan & Sosmed"),
        "stat_duration_7days" to Pair("Duration (hours) last 7 days", "Durasi (jam) 7 hari terakhir"),
        "stat_screen_time_highest" to Pair("Highest Screen Time", "Waktu Layar Tertinggi"),
        "stat_no_data" to Pair("No usage data today.", "Tidak ada data penggunaan hari ini."),
        "stat_reflection_title" to Pair("Time Reflection", "Renangan Waktu"),
        "stat_reflection_quote" to Pair("If my screen time was used for Quran reading", "Seandainya Waktu Layarku Kupakai Untuk Membaca Qur'an"),
        "stat_reflection_would" to Pair("I would get", "Aku bakal dapat"),
        "stat_reflection_juz" to Pair("juz", "juz"),
        "stat_reflection_from" to Pair("of {0} minutes screen time today", "dari {0} menit waktu layarmu hari ini"),
        "stat_reflection_approx" to Pair("(1 juz ≈ 35 min reading)", "(1 juz ≈ 35 menit membaca)"),
        "stat_no_data_reflection" to Pair("No usage data today", "Belum ada data penggunaan hari ini"),
        
        // === MUSHAF ===
        "mushaf_title" to Pair("Al-Quran", "Al-Qur'an"),
        "mushaf_subtitle" to Pair("Select an activity", "Pilih aktivitas yang ingin kamu lakukan"),
        "mushaf_read" to Pair("Mushaf", "Mushaf"),
        "mushaf_read_desc" to Pair("Read Quran per page", "Baca Al-Qur'an per halaman"),
        "mushaf_puzzle" to Pair("Connect Verses", "Susun Ayat"),
        "mushaf_puzzle_desc" to Pair("Arrange selected verse fragments", "Susun potongan ayat pilihanmu"),
        "mushaf_page_title" to Pair("Mushaf", "Mushaf"),
        "mushaf_continue_page" to Pair("🕒 Continue Page {0}", "🕒 Lanjut Hal {0}"),
        "mushaf_bookmark" to Pair("🔖 Bookmark", "🔖 Bookmark"),
        "mushaf_search_placeholder" to Pair("Search page (1-604)", "Cari halaman (1–604)"),
        "mushaf_page_label" to Pair("Page", "Hal"),
        "mushaf_juz_label" to Pair("Juz", "Juz"),
        "mushaf_progress_juz" to Pair("Juz {0} Progress", "Progres Juz {0}"),
        "mushaf_page_of" to Pair("Page {0} of {1}", "Halaman {0} dari {1}"),
        "mushaf_back" to Pair("Back", "Kembali"),
        "mushaf_page_number" to Pair("Page {0}", "Halaman {0}"),
        "mushaf_juz_of" to Pair("Juz {0}", "Juz {0}"),
        "mushaf_finish" to Pair("Done", "Selesai"),
        "mushaf_scroll_down" to Pair("Scroll Down", "Scroll ke Bawah"),
        "mushaf_reading" to Pair("Reading", "Membaca"),
        "mushaf_read" to Pair("Read", "Baca"),
        "mushaf_continue_page_btn" to Pair("🕒 Continue Page {0}", "🕒 Lanjut Hal {0}"),
        
        // === ONBOARDING ===
        "onboarding_role_personal" to Pair("Personal (General)", "Pribadi (Umum)"),
        "onboarding_role_personal_desc" to Pair("Standard use for yourself.", "Penggunaan standar untuk diri sendiri."),
        "onboarding_role_parent" to Pair("Parent", "Orang Tua"),
        "onboarding_role_parent_desc" to Pair("Monitor child's gadget usage.", "Mengawasi penggunaan gadget anak."),
        "onboarding_password_min" to Pair("Min. 4 characters", "Min. 4 karakter"),
        "onboarding_name_example" to Pair("Example: Ahmad", "Contoh: Ahmad"),
        "onboarding_how_to" to Pair("How", "Cara"),
        "onboarding_go_to_settings" to Pair("Go to Settings →", "Buka Pengaturan →"),
        "onboarding_next" to Pair("Next →", "Lanjut →"),
        
        // === MAIN ===
        "home_page_unavailable" to Pair("Page Not Available", "Halaman Belum Tersedia"),
        
        // === BERANDA WIDGETS ===
        "home_compatibility_detected" to Pair("Device Optimization Detected", "Optimasi Perangkat Terdeteksi"),
        "home_already_enabled" to Pair("I've Enabled It ✅", "Sudah Saya Aktifkan ✅"),
        
        // === SHOLAT LOCK ===
        "sholat_lock_pledge_placeholder" to Pair("Type promise here... (Pay attention to capitalization and punctuation)", "Ketik janji di sini... (Perhatikan huruf besar kecil dan tanda baca)"),
        
        // === SOCIAL MEDIA LOCK ===
        "social_lock_enable_now" to Pair("Enable Restriction Now", "Aktifkan Pembatasan Sekarang"),
        // === SERVICE NOTIFICATIONS ===
        "service_usage_perm_click" to Pair("Click to grant Usage Access permission", "Klik untuk memberikan izin Akses Penggunaan"),
        "service_protecting" to Pair("Protecting your focus...", "Melindungi fokusmu..."),
        "service_app_not_enabled" to Pair("This social media app's restriction is not enabled yet.", "Aplikasi media sosial ini belum diaktifkan pembatasannya."),
        
        // === SHOLAT LOCK PLACEHOLDERS ===
        "sholat_parent_password_placeholder" to Pair("Parent Password", "Password Orang Tua"),
        "sholat_pledge_placeholder" to Pair("Type promise here...", "Ketik janji di sini..."),
        
        // === SHOLAT LOCK PLEDGE ===
        "sholat_pledge_text" to Pair("I promise to go pray after using this app, and indeed Allah is All-Seer", "Saya berjanji akan pergi salat setelah melakukan sesuatu dengan aplikasi ini, dan sesungguhnya Allah maha melihat"),
        
        // === SHOLAT LOCK OTHER STRINGS ===
        "sholat_password_title" to Pair("Enter Parent Password", "Masukkan Password Orang Tua"),
        "sholat_password_error" to Pair("Wrong password!", "Password salah!"),
        "sholat_quote" to Pair("\"Indeed, prayer has been decreed upon the believers at specified times.\"", "\"Sesungguhnya salat adalah kewajiban yang ditentukan waktunya atas orang-orang mukmin.\""),
        "sholat_label" to Pair("Prayers", "Sholat"),
        "sholat_unlock_password" to Pair("✅ Correct password! Unlocking...", "✅ Password Benar! Membuka kunci..."),
        "sholat_unlock_pledge" to Pair("✅ Alhmadullillah! Unlocking...", "✅ Alhmadullillah! Membuka kunci..."),
        
        // === SERVICE NOTIFICATIONS ===
        "service_permission_required" to Pair("Permission Required", "Izin Diperlukan"),
        "service_active" to Pair("UNGKER Active", "UNGKER Aktif"),
        "service_not_secured" to Pair("{0} Not Secured Yet!", "{0} Belum Diamankan!"),
        
        // === ONBOARDING ===
        "perm_guide_xiaomi_desc" to Pair("REQUIRED for lock screen to appear automatically on Xiaomi.", "WAJIB agar layar kunci muncul otomatis di Xiaomi."),
        
        // === PROFILE ===
        "profile_promise_confirm" to Pair("I disable this setting with my own awareness", "Aku menonaktifkan pengaturan ini dengan kesadaranku sendiri"),
        "profile_photo" to Pair("Profile Photo", "Foto Profil"),
        
        // === STATISTIC STATUS ===
        "stat_status_normal" to Pair("NORMAL", "WAJAR"),
        "stat_status_warning" to Pair("WARNING", "CUKUP"),
        "stat_status_exceeded" to Pair("EXCEEDED", "KELEWAT BATAS"),
        
        // === DAY NAMES ===
        "stat_day_sun" to Pair("Sun", "Min"),
        "stat_day_mon" to Pair("Mon", "Sen"),
        "stat_day_tue" to Pair("Tue", "Sel"),
        "stat_day_wed" to Pair("Wed", "Rab"),
        "stat_day_thu" to Pair("Thu", "Kam"),
        "stat_day_fri" to Pair("Fri", "Jum"),
        "stat_day_sat" to Pair("Sat", "Sab"),
        
        // === DETOX STREAK ===
        "stat_detox_label" to Pair("Detox Streak", "Streak Detox Medsos"),
        
        // === TIME OPTIONS ===
        "time_90min" to Pair("1 Hour 30 Minutes", "1 Jam 30 Menit"),
        "time_90min_desc" to Pair("Okay", "Ok lah"),
        
        // === BADGE ===
        "badge_cabinet" to Pair("Badge Cabinet", "Lemari Badge"),
        "badge_rising_sun_desc" to Pair("Read Quran in Ungker mushaf between 04:00-06:59", "Membaca Al-Quran di mushaf UNGKER antara jam 04.00–06.59"),
        "badge_too_late_desc" to Pair("Read Quran in Ungker mushaf after 22:00", "Membaca Al-Quran di mushaf UNGKER setelah jam 22.00"),
        "badge_no_brainwash_desc" to Pair("Social media & game usage below limit for 3 consecutive days", "Penggunaan medsos & game di bawah batas selama 3 hari berturut-turut"),
        
        // === BERANDA WIDGETS - COMPATIBILITY ===
        "home_compatibility_desc" to Pair("Your phone system limits auto lock screen features. Please enable the following permissions for UNGKER to work 100%", "Sistem HP Anda membatasi fitur lock screen otomatis. Mohon aktifkan izin berikut agar UNGKER bisa berfungsi 100%"),
        "home_compatibility_oem_desc" to Pair("After UNGKER switch in settings is active, click the button above to remove this warning", "Setelah saklar UNGKER di pengaturan aktif, klik tombol di atas untuk menghilangkan peringatan ini"),
        
        // === BERANDA WIDGETS - PERMISSIONS ===
        "home_perm_battery" to Pair("Ignore Battery Optimization", "Abaikan Optimasi Baterai"),
        "home_perm_overlay" to Pair("Display Over Apps (Android 14)", "Izin Tampil di Layar Kunci (Android 14)"),
        "home_perm_alarm" to Pair("Exact Alarm Permission (Required)", "Izin Penjadwalan Tepat (Wajib)"),
        "home_perm_popup" to Pair("Background Pop-up Display", "Tampil Pop-up Latar Belakang"),
        "home_perm_lock" to Pair("Display on Lock Screen", "Tampil di Kunci Layar"),
        "home_perm_autostart" to Pair("Auto-start Permission", "Izin Auto-start"),
        "home_perm_floating" to Pair("Floating Window Permission (Oppo/Realme/Vivo)", "Izin Jendela Mengambang (Oppo/Realme/Vivo)"),
        "home_icon_location" to Pair("Location", "Lokasi"),
        
        // === QUOTES ===
        "quote_1" to Pair("\"So indeed, with hardship comes ease.\" (QS Al-Insyirah: 5)", "\"Maka sesungguhnya bersama kesulitan ada kemudahan.\" (QS. Al-Insyirah: 5)"),
        "quote_2" to Pair("\"And whoever puts their trust in Allah, He will suffice.\" (QS At-Talaq: 3)", "\"Dan barangsiapa bertawakal kepada Allah, niscaya Allah akan mencukupkan (keperluan)nya.\" (QS. At-Talaq: 3)"),
        "quote_3" to Pair("\"The best of you are those who learn the Quran and teach it.\" (HR. Bukhari)", "\"Sebaik-baik kalian adalah orang yang belajar Al-Quran danmengajarkannya.\" (HR. Bukhari)"),
        "quote_4" to Pair("Peaceful heart comes from routine tilawah", "Hati yang tenang lahir dari tilawah yang rutin"),
        
        // === SOCIAL MEDIA LOCK ===
        "social_lock_enable_now" to Pair("Enable Restriction Now", "Aktifkan Pembatasan Sekarang"),
        "social_lock_exit" to Pair("Exit & Close App", "Keluar & Tutup Aplikasi"),
        "social_lock_exit_short" to Pair("Exit app", "Keluar aplikasi"),
        "social_lock_fallback_app" to Pair("This app", "Aplikasi ini"),
        "btn_start_reading" to Pair("Start Reading", "Mulai Membaca"),
        "btn_exit_later" to Pair("Later, exit app", "Nanti saja, keluar aplikasi"),
        "btn_open_mushaf" to Pair("Open Mushaf", "Buka Mushaf"),
        "social_lock_mushaf_hint" to Pair("Click the button above to open the Mushaf app.\nThe page you read will be automatically detected.", "Klik tombol di atas untuk membuka aplikasi Mushaf.\nHalaman yang dibaca akan otomatis terdeteksi."),
        "btn_unlock" to Pair("Unlock", "Buka Kunci"),
        "btn_close" to Pair("Close", "Tutup"),
        
        // === ONBOARDING ===
        "onboarding_next" to Pair("Next →", "Lanjut →"),
        "onboarding_city_default" to Pair("Jakarta (Default)", "Jakarta (Default)"),
        "onboarding_default_username" to Pair("User#{0}", "Fulan#{0}"),
        "onboarding_lang_title" to Pair("Choose your preferred language", "Pilih bahasa yang Anda inginkan"),
        "onboarding_lang_english" to Pair("English", "English"),
        "onboarding_lang_indonesian" to Pair("Bahasa Indonesia", "Bahasa Indonesia"),
        
        // === PERMISSIONS ===
        "perm_overlay_title" to Pair("Display Over Apps Permission", "Izin Tampil di Atas Aplikasi"),
        "perm_overlay_desc" to Pair("Ungker needs this permission to display the Quran lock screen automatically when you open restricted apps. Without this, blocking won't work.", "Ungker memerlukan izin ini untuk menampilkan layar kunci Al-Qur'an secara otomatis saat Anda membuka aplikasi yang dibatasi. Tanpa izin ini, fitur pemblokiran tidak dapat berfungsi."),
        "perm_usage_title" to Pair("Usage Data Access", "Akses Data Penggunaan"),
        "perm_usage_desc" to Pair("This permission is used ONLY to detect which app you're currently using in the foreground so Ungker knows when to trigger restrictions. We DO NOT collect your app usage data.", "Izin ini digunakan HANYA untuk mendeteksi aplikasi apa yang sedang Anda buka di foreground agar Ungker tahu kapan harus memunculkan pembatasan. Kami TIDAK mengumpulkan data penggunaan aplikasi Anda."),
        "perm_enable_btn" to Pair("Enable Permission", "Aktifkan Izin"),
        "perm_warning" to Pair("All permissions below MUST be enabled for Ungker to work.", "Semua izin berikut WAJIB diaktifkan agar Ungker bisa berjalan."),
        "perm_guide_overlay_title" to Pair("Display Over Apps", "Tampil di Atas Aplikasi"),
        "perm_guide_overlay_desc" to Pair("For lock screen to appear over other apps.", "Agar layar kunci bisa muncul di atas aplikasi lain."),
        "perm_guide_overlay_steps" to Pair("Settings → Apps → Special Access → Display Over Apps → Ungker → Allow", "Pengaturan → Aplikasi Khusus → Tampil di atas aplikasi → Ungker → Izinkan"),
        "perm_guide_usage_title" to Pair("Usage Data Access", "Akses Data Penggunaan"),
        "perm_guide_usage_desc" to Pair("To detect which app is currently active.", "Untuk mendeteksi aplikasi mana yang sedang aktif."),
        "perm_guide_usage_steps" to Pair("Settings → Privacy → Usage Access → Ungker → Enable", "Pengaturan → Privasi → Akses penggunaan → Ungker → Aktifkan"),
        "perm_guide_xiaomi_title" to Pair("Xiaomi: Background Pop-up", "Xiaomi: Pop-up Latar Belakang"),
        "perm_guide_xiaomi_steps" to Pair("Settings → Other Permissions → Display Pop-up While Running In Background → Always Allow", "Pengaturan → Perizinan Lainnya → Tampilkan jendela pop-up saat berjalan di latar belakang → Selalu Izinkan"),
        "perm_guide_notif_title" to Pair("Notification Permission", "Izin Notifikasi"),
        "perm_guide_notif_desc" to Pair("To display Sholat lock screen notifications.", "Untuk menampilkan notifikasi layar kunci sholat."),
        "perm_guide_notif_steps" to Pair("Press the button then select 'Allow' on the dialog.", "Tekan tombol lalu pilih 'Izinkan' pada dialog yang muncul."),
        "perm_guide_accessibility_steps" to Pair("Settings → Accessibility → Installed Services → Ungker → Enable", "Pengaturan → Aksesibilitas → Layanan Terpasang → Ungker → Aktifkan"),
        "perm_guide_battery_steps" to Pair("Settings → Battery → More Settings → Ignore Battery Optimization → Ungker → Allow", "Pengaturan → Baterai → Pengaturan Lainnya → Abaikan Optimasi Baterai → Ungker → Izinkan"),
        "perm_guide_autostart_title" to Pair("Auto-start Permission", "Izin Auto-start"),
        "perm_guide_autostart_desc" to Pair("REQUIRED so Ungker can start automatically after reboot.", "WAJIB agar Ungker bisa menyala otomatis setelah reboot."),
        "perm_guide_autostart_steps" to Pair("Find 'Ungker' in the list and enable the switch.", "Cari 'Ungker' dalam daftar dan aktifkan saklarnya."),
        "perm_guide_location_steps" to Pair("Press the button to grant location permission for prayer times.", "Tekan tombol untuk memberikan izin lokasi agar waktu sholat akurat."),
        "perm_btn_all_ready" to Pair("All Ready", "Semua Siap"),
        "perm_btn_must_enable" to Pair("Must Enable All Permissions", "Wajib Mengaktifkan Semua Izin"),
        
        // === GPS TOAST ===
        "gps_toast_warning" to Pair("Make sure GPS is active & you're outdoors", "Pastikan GPS aktif & kamu di luar ruangan"),
        "gps_error_process" to Pair("Failed to process GPS request", "Gagal memproses permintaan GPS"),
        "gps_error_sensor" to Pair("Failed to access GPS sensor", "Gagal mengakses sensor GPS"),
        "gps_error_permission" to Pair("Sensor permission denied", "Izin sensor ditolak"),
        "gps_error_slow" to Pair("GPS Slow / Weak. Try again or use default location.", "GPS Lambat / Lemah. Coba lagi atau gunakan lokasi default."),
        
        // === APP SELECTION ===
        "app_select_title" to Pair("Select Apps", "Pilih Aplikasi"),
        "app_select_desc" to Pair("Select at least 1 app you want to limit.", "Pilih minimal 1 aplikasi yang ingin kamu batasi."),
        "app_btn_continue_selected" to Pair("Next ({0} Selected) →", "Lanjut ({0} Terpilih) →"),
        "app_btn_must_select" to Pair("Select At Least 1 App", "Pilih Minimal 1 Aplikasi"),
        "app_category_others" to Pair("Others", "Lainnya"),
        
        // === TIME LIMIT ===
        "time_limit_title" to Pair("Daily Time Limit", "Batas Waktu Harian"),
        "time_limit_desc" to Pair("Set how long you can use social media each day.", "Tentukan berapa lama kamu boleh menggunakan media sosial setiap harinya."),
        
        // === USER ROLE ===
        "role_title" to Pair("Who is using this app?", "Siapa pengguna aplikasi ini?"),
        
        // === PARENT PASSWORD ===
        "parent_password_title" to Pair("Parent Password", "Password Orang Tua"),
        "parent_password_desc" to Pair("This password will be used to unlock the app.", "Password ini akan digunakan untuk打开 kunci aplikasi."),
        "parent_password_warning" to Pair("Don't let children see it and don't forget! 🤫", "Jangan sampai dilihat anak-anak dan jangan lupa! 🤫"),
        
        // === NAME ===
        "name_title" to Pair("What is your name?", "Siapa namamu?"),
        "name_desc" to Pair("This will be displayed on your profile.", "Nama ini akan ditampilkan di profilmu."),
        
        // === START ===
        "start_btn" to Pair("Start Journey ✨", "Mulai Perjalanan ✨"),
        
        // === TIME OPTIONS ===
        "time_30min" to Pair("30 Minutes", "30 Menit"),
        "time_30min_desc" to Pair("OTW IQ above 100 boss", "OTW IQ diatas 100 boss"),
        "time_45min" to Pair("45 Minutes", "45 Menit"),
        "time_45min_desc" to Pair("Highly Recommended", "Sangat Direkomendasikan"),
        "time_60min" to Pair("1 Hour", "1 Jam"),
        "time_60min_desc" to Pair("Recommended", "Direkomendasikan"),
        "time_90min" to Pair("1 Hour 30 Minutes", "1 Jam 30 Menit"),
        "time_90min_desc" to Pair("Okay", "Ok lah"),
        "time_120min" to Pair("2 Hours", "2 Jam"),
        "time_120min_desc" to Pair("Moderate", "Lumayan"),
        
        // === APP CATEGORIES ===
        "category_others" to Pair("Others", "Lainnya"),
        "category_social" to Pair("Social Media", "Sosial Media"),
        "category_game" to Pair("Game", "Game"),
        "category_entertainment" to Pair("Entertainment", "Hiburan"),
        "social_lock_time_desc" to Pair("You have spent your daily social media time limit.", "Kamu sudah menghabiskan batas waktu penggunaan media sosial hari ini."),
        
        // === HARD LOCK REASONS ===
        "hard_lock_ikhlas_title" to Pair("Masya Allah! You chose to stop for today. See you tomorrow", "Masya Allah! Kamu memilih untuk berhenti hari ini. Sampai jumpa besok"),
        "hard_lock_ikhlas_message" to Pair("Good rest, see you tomorrow 🌙", "Selamat beristirahat, sampai jumpa besok 🌙"),
        "hard_lock_limit_title" to Pair("You have reached your time limit today.", "Kamu sudah mencapai batas waktu hari ini."),
        "hard_lock_limit_message" to Pair("Next time, be wiser in using social media.", "Lain kali lebih bijak dalam menggunakan media sosial."),
        "hard_lock_default_title" to Pair("Your time is up...", "Waktumu habis..."),
        "hard_lock_default_message" to Pair("Your social media time is completely exhausted for today. Let's continue with positive activities!", "Batas waktu media sosialmu sudah habis sepenuhnya untuk hari ini. Mari lanjutkan kegiatan positif lainnya!")
    )
    
    fun init(context: Context) {
        prefs = context.getSharedPreferences("UNGKER_PREF", Context.MODE_PRIVATE)
        currentLang = prefs.getString("app_language", "en") ?: "en"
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
    
    fun isInitialized(): Boolean = ::prefs.isInitialized
    
    fun safeL(key: String): String {
        return if (isInitialized()) L(key) else key
    }
    
    fun safeLF(key: String, vararg args: Any): String {
        return if (isInitialized()) LF(key, *args) else key
    }
    
    fun getPledgeText(): String = L("sholat_pledge_text")
}