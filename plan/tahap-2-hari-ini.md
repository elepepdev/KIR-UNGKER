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

- [ ] Bidang langit berisi sholat berikutnya, hitung mundur, dan lima waktu
- [ ] Teks tidak tertimpa matahari/bulan di posisi mana pun
- [ ] Sisa waktu akses dan satu tombol; saat nol tertulis "Akses terkunci"
- [ ] Bacaan dan pemakaian sebagai baris; motivasi satu kalimat
- [ ] Peringatan izin hanya muncul bila ada masalah
- [ ] Pemilih kota dan GPS tetap berfungsi
- [ ] Navigasi 4 tab: Hari ini, Al-Qur'an, Layar, Profil. "Layar" sementara menampung Aplikasi dan Statistik apa adanya
- [ ] `initial_tab` dan `highlight_package` disesuaikan di semua pengirim intent

**Berkas:** `MainActivity.kt`, `Berandawidgets.kt`, `Langit.kt`, `LocaleManager.kt`, `UngkerService.kt` dan pengirim `initial_tab` lain.

**Selesai bila:** keempat tab, notifikasi, dan tombol Kembali bekerja di mode terang dan gelap, dalam kedua bahasa.
