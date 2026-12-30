## UNGKER (YoUNG KEeper for Recitation)

Ungker adalah sebuah aplikasi Android OPEN SOURCE untuk mengatasi pennggunaan media sosial yang berlebihan pada usia remaja.

Aplikasi mengunci aplikasi media sosial/game dan meminta pengguna menyelesaikan aktivitas Al-Qur'an
(membaca mushaf, tebak ayat) untuk mendapatkan "kredit" waktu, plus kunci saat waktu sholat.

## Kebutuhan

| Komponen        | Versi                                     |
|-----------------|-------------------------------------------|
| Android Studio  | versi terbaru yang mendukung AGP 9.2      |
| Gradle          | 9.4.1 (otomatis lewat wrapper)            |
| JDK             | 21 (Gradle Daemon; diunduh otomatis via foojay bila belum ada) |
| Android SDK     | Platform `android-35`                     |
| minSdk / target | 24 / 35                                   |

## Setup setelah clone

1. Buka Android Studio → **File › Open** → pilih folder root repo ini (bukan folder `app/`).
2. Android Studio akan membuat `local.properties` (berisi `sdk.dir`) dan folder `.idea/` sendiri.
   Kalau build dari terminal, buat manual:
   ```properties
   # local.properties (jangan di-commit)
   sdk.dir=/path/ke/Android/Sdk
   ```
3. Tunggu **Gradle Sync** selesai, lalu jalankan konfigurasi `app`.

## Build dari terminal

```bash
./gradlew assembleDebug        # APK debug
./gradlew installDebug         # pasang ke perangkat
./gradlew copyApkToRoot        # build debug & salin ke ./UNGKER.apk
./gradlew assembleRelease      # release (R8 aktif, belum ditandatangani)
./gradlew test                 # unit test
```

## Struktur singkat

- `app/src/main/java/com/ungker/ungkeh/` — seluruh kode Kotlin (Jetpack Compose + Material 3)
- `app/src/main/assets/quran.sqlite` — database Al-Qur'an (wajib ada), disusun oleh `tools/buat_quran.py`
- `LocaleManager.kt` — semua teks UI (ID/EN); jangan pakai `strings.xml` untuk teks UI
- Panduan arsitektur lebih lengkap ada di `GEMINI.md`

## Catatan

- `.idea/`, `local.properties`, `build/`, dan file APK sengaja **tidak** di-commit (lihat `.gitignore`).
- Simpan selalu pekerjaan dengan `git push` secara rutin agar proyek tidak hilang lagi.

## Signing rilis

Konfigurasi signing dibaca dari `keystore/keystore.properties` (folder `keystore/` tidak di-commit):

```properties
storeFile=keystore/ungker-release.jks
storePassword=...
keyAlias=...
keyPassword=...
```

Jika file ini tidak ada, `assembleRelease` tetap jalan tetapi menghasilkan APK yang belum ditandatangani.
Simpan keystore dan password-nya di tempat cadangan terpisah (cloud/flashdisk) — tanpa keystore, update ke Play Store tidak bisa diunggah.
