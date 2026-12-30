# Tahap 2: Hari ini dan navigasi

```
+--------------------------+
| Kota             [mode]  |   bidang langit, 1/3 layar,
|            ( matahari )  |   menembus status bar
| Ashar                    |
| 01.24 lagi               |
| Sbh  Dzh  Ash  Mgr  Isy  |
+--------------------------+
| Akses terkunci           |   atau sisa waktu
| [Baca untuk tambah waktu]|
|                          |
| Bacaan hari ini   12 ayat|   baris, bukan kartu
| Pemakaian         45 m   |
| Satu kalimat motivasi    |
+--------------------------+
| Hari ini Quran Layar Prof|
+--------------------------+
```

- [x] Bidang langit berisi sholat berikutnya, hitung mundur, dan lima waktu
- [x] Teks tidak tertimpa matahari/bulan di posisi mana pun
- [x] Sisa waktu akses dan satu tombol; saat nol tertulis "Akses terkunci"
- [x] Bacaan dan pemakaian sebagai baris; motivasi satu kalimat
- [x] Peringatan izin hanya muncul bila ada masalah
- [x] Pemilih kota dan GPS tetap berfungsi
- [x] Navigasi 4 tab: Hari ini, Al-Qur'an, Layar, Profil. "Layar" sementara menampung Aplikasi dan Statistik apa adanya
- [x] `initial_tab` dan `highlight_package` disesuaikan di semua pengirim intent

**Berkas:** `MainActivity.kt`, `Berandawidgets.kt`, `Langit.kt`, `LocaleManager.kt`, `UngkerService.kt` dan pengirim `initial_tab` lain.

**Selesai bila:** keempat tab, notifikasi, dan tombol Kembali bekerja di mode terang dan gelap, dalam kedua bahasa.

[Tangkapan layar](gambar/2-hari-ini.webp)

## Catatan

- Di bawah horizon warnanya 15% lebih gelap, sehingga teks tidak pernah tertimpa matahari/bulan dan kontrasnya naik.
- Hitung mundur dibulatkan ke menit yang tertulis di jadwal (`jadwalPada`, ada test-nya).
- Sapaan dan nama dihapus dari layar ini; nama tetap ada di Profil.
- Belum terlihat di emulator: baris "Aplikasi belum dikunci" (butuh aplikasi medsos terpasang) dan pencarian GPS.
