# Tahap 6: Onboarding

```
+-------------------+  +-------------------+  +-------------------+
| langit sekarang   |  | Tampil di atas    |  | Pilih aplikasi    |
| Bahasa            |  | aplikasi lain     |  | yang dikunci      |
| UNGKER ...        |  | Alasan singkat    |  | Batas harian      |
| [ Mulai ]         |  | [ Buka setelan ]  |  | [ Selesai ]       |
+-------------------+  +-------------------+  +-------------------+
```

- [ ] Tema dan bidang langit yang sama seperti aplikasi
- [ ] Satu izin per layar: alasan, tombol, status
- [ ] Panduan "Izinkan setelan terbatas" bila aksesibilitas diblokir
- [ ] Langkah khusus OPPO, Xiaomi, dan Vivo (`CompatibilityUtils.kt`)
- [ ] Pengungkapan aksesibilitas tetap terpisah dan butuh persetujuan jelas (kebijakan Play Store)
- [ ] Peran, password orang tua, dan nama

**Berkas:** `OnboardingActivity.kt`, `LocaleManager.kt`.

**Selesai bila:** pemasangan baru berjalan sampai Hari ini, termasuk saat izin ditolak dan saat aplikasi ditutup di tengah jalan.
