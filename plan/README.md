# Perombakan UI/UX: Langit Lima Waktu

Warna UNGKER mengikuti waktu sholat yang sedang berjalan. Membuka aplikasi saat Ashar terasa berbeda dari saat Isya, sehingga warnanya punya arti.

## Status

| Tahap | Isi | Status |
| --- | --- | --- |
| [0](tahap-0-persiapan.md) | Persiapan | Selesai |
| [1](tahap-1-fondasi.md) | Fondasi | Selesai |
| [2](tahap-2-hari-ini.md) | Hari ini dan navigasi | Selesai |
| [3](tahap-3-layar-kunci.md) | Layar kunci | Selesai |
| [4](tahap-4-quran.md) | Al-Qur'an dan kuis | Selesai |
| [5](tahap-5-layar-profil.md) | Layar dan Profil | Selesai |
| [6](tahap-6-onboarding.md) | Onboarding | Selesai |
| [7](tahap-7-rilis.md) | Penyempurnaan dan rilis | Selesai |

## Warna

| Nama | Dasar | Aksen mode gelap | Teks di atasnya |
| --- | --- | --- | --- |
| Subuh | `#3F51B5` | `#93A1F5` | putih |
| Dzuhur | `#0A6FB8` | `#5FB3F0` | putih |
| Ashar | `#F4B223` | `#F4B223` | tinta `#17213A` |
| Maghrib | `#CF3A5B` | `#F2798F` | putih |
| Isya | `#4B2A7D` | `#B79BF0` | putih |
| Hijau daun (aksi utama) | `#0C7A57` | `#4CC79A` | putih / `#06281C` |

- Dasar terang `#F5F8FC`, dasar gelap `#101830`. Sumber kebenaran: `Theme.kt` dan `Langit.kt`.
- Setelah matahari terbit langit memakai biru Dzuhur, karena waktu Subuh sudah habis.
- Kontras teks minimal 4,5:1. Di atas hijau pakai `colorScheme.onPrimary`, bukan `Color.White`: hijau mode gelap terlalu terang untuk teks putih.

## Huruf

- Judul dan angka: Gabarito SemiBold (`display*`, `headline*`, `titleLarge`, `titleMedium`).
- Isi: huruf sistem. Ayat: `AyatStyle` (Scheherazade New), tidak pernah ditebalkan.

## Bar sistem

- Semua layar immersive lewat `UngkerTheme`; usapan dari tepi memunculkan bar sebentar. Setiap dialog memanggil `LayarPenuh()`.
- Isi menghindari lubang kamera dengan `hindariAtas()`/`tepiLayar`, bukan `statusBarsPadding()`.
- Pembaca mushaf: bar aplikasinya hilang saat menggulir, muncul lagi saat diketuk.

## Aturan

- Yang berani hanya bidang langit; sisanya tenang.
- Daftar memakai baris dan jarak. Kartu hanya untuk benda yang bisa ditekan atau berdiri sendiri.
- Pertemuan dua bidang warna selebar layar selalu melebur lewat `Modifier.luntur()`, tidak pernah berupa garis. Tombol, kartu, dan ubin tetap bertepi tegas.
- Dilarang: emoji, gradasi hiasan di luar pertemuan itu, label HURUF BESAR berjarak, ikon dalam kotak pastel, animasi muncul di setiap blok.
- Setiap perubahan keadaan bertransisi (ganti layar, data dimuat, angka, warna, baris muncul/hilang) lewat `Transisi.kt`; yang tidak berubah tidak bergerak.
- Pakai komponen Material dari tema (tombol, sakelar, dialog); jangan membuat versi sendiri.
- Kunci `UNGKER_PREF` tidak diubah, dan tidak ada pustaka baru.
- Tahap ditutup dengan build rilis, test, lint, dan tangkapan layar terang/gelap untuk disetujui.
