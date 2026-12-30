# Tahap 6: Onboarding

```
+-------------------+  +-------------------+  +-------------------+
| langit sekarang   |  | Tampil di atas    |  | Pilih aplikasi    |
| Bahasa            |  | aplikasi lain     |  | yang dikunci      |
| UNGKER ...        |  | Alasan singkat    |  | Batas harian      |
| [ Mulai ]         |  | [ Buka setelan ]  |  | [ Selesai ]       |
+-------------------+  +-------------------+  +-------------------+
```

- [x] Tema dan bidang langit yang sama seperti aplikasi
- [x] Satu izin per layar: alasan, tombol, status
- [x] Panduan "Izinkan setelan terbatas" bila aksesibilitas diblokir
- [x] Langkah khusus OPPO, Xiaomi, dan Vivo (`CompatibilityUtils.kt`)
- [x] Pengungkapan aksesibilitas tetap terpisah dan butuh persetujuan jelas (kebijakan Play Store)
- [x] Peran, password orang tua, dan nama
- [x] [Tangkapan layar](gambar/6-onboarding.webp)

Semua izin bisa dilewati; yang belum diberikan muncul di kartu kuning Hari ini. Jawaban sementara ada di berkas `ONBOARDING_DRAF`, dihapus saat selesai.

**Berkas:** `OnboardingActivity.kt`, `Berandawidgets.kt`, `MainActivity.kt`, `LocaleManager.kt`.

**Selesai bila:** pemasangan baru berjalan sampai Hari ini, termasuk saat izin ditolak dan saat aplikasi ditutup di tengah jalan.
