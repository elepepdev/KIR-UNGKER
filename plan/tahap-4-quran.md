# Tahap 4: Al-Qur'an dan kuis

```
Tab                         Pembaca
+-------------------+       +-------------------+
| Lanjutkan         |       | <  Hal 12  Juz 1  |  hilang saat
| Halaman 12, Juz 1 |       |                   |  menggulir
+-------------------+       |    ayat ۝١ ayat   |
| Juz 1 .. Juz 30   |       |    ۝٢ ayat        |
| Ke halaman ...    |       |                   |
| Susun Ayat        |       | [ Tandai dibaca ] |
+-------------------+       +-------------------+
```

- [ ] Tab dibuka dengan "Lanjutkan halaman terakhir" (`mushaf_last_page`)
- [ ] Pilih juz atau ketik nomor halaman; kisi 604 kotak dihapus
- [ ] Penanda halaman tetap bisa dibuka
- [ ] Nomor ayat di dalam teks, ukuran huruf bisa diatur
- [ ] Status bar dan navigation bar ikut tersembunyi saat menggulir, muncul lagi saat layar diketuk
- [ ] Kepingan kata sebagai ubin; benar/salah lewat warna, ikon, dan getar

**Berkas:** `Mushaf.kt`, `Quizzes.kt`, `LockActivity.kt` (kepingan kata).

**Selesai bila:** halaman pendek dan panjang terbaca tanpa harakat terpotong di ukuran huruf terkecil dan terbesar, dan hitungan ayat/kredit sama seperti sebelumnya.
