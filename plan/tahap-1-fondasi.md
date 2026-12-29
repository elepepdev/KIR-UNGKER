# Tahap 1: Fondasi

- [x] Satu tema, `UngkerTheme`, dipakai keenam activity; `ui/theme/` bawaan template dihapus
- [x] Font Gabarito SemiBold dan Amiri Quran dibundel, lisensi di `assets/licenses/`
- [x] Semua karakter di `quran.sqlite` tersedia di Amiri Quran
- [x] `hitungLangit()` dan test pergantian waktu, tengah malam, serta Isya lewat pukul 00.00
- [x] `BidangLangit`: warna solid, matahari/bulan di posisi waktu sebenarnya
- [x] Hijau lama yang ditulis langsung diarahkan ke tema
- [x] [Tangkapan layar](gambar/1-fondasi.webp)

Tombol, sakelar, dialog, dan bilah progres memakai komponen Material yang sudah diwarnai tema, jadi tidak ada komponen buatan sendiri selain bidang langit.

Tata letak layar belum berubah; itu pekerjaan tahap 2 sampai 6.

## Melihat hasil di emulator (build debug)

- Kelima warna langit: `adb shell am start -n com.ungker.ungkeh/androidx.compose.ui.tooling.PreviewActivity --es composable com.ungker.ungkeh.LangitKt.LangitTerang` (atau `LangitGelap`)
- Layar kunci: `adb shell am start -n com.ungker.ungkeh/.LockActivity`. Activity kunci hanya diekspor, dan kunci sholat hanya bisa ditangkap layarnya, di build debug.
