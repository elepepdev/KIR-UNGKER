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

- [x] Tab dibuka dengan "Lanjutkan halaman terakhir" (`mushaf_last_page`)
- [x] Pilih juz atau ketik nomor halaman; kisi 604 kotak dihapus
- [x] Penanda halaman tetap bisa dibuka
- [x] Nomor ayat di dalam teks, ukuran huruf bisa diatur
- [x] Status bar dan navigation bar ikut tersembunyi saat menggulir, muncul lagi saat layar diketuk
- [x] Kepingan kata sebagai ubin; benar/salah lewat warna, ikon, dan getar
- [x] [Tangkapan layar](gambar/4-quran.webp)

Tanda waqaf di database dipisah spasi; saat ditampilkan spasinya dibuang agar tanda menempel di katanya. Halaman berikutnya ada di kiri, seperti mushaf cetak.

**Berkas:** `Mushaf.kt`, `Quizzes.kt`, `LockActivity.kt` (kepingan kata).

**Selesai bila:** halaman pendek dan panjang terbaca tanpa harakat terpotong di ukuran huruf terkecil dan terbesar, dan hitungan ayat/kredit sama seperti sebelumnya.
