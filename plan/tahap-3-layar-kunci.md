# Tahap 3: Layar kunci

```
+--------------------------+
|  langit waktu sekarang   |
|  Alasan terkunci         |
+--------------------------+
|  Satu kalimat penjelasan |
|  [ Aksi utama ]          |
|  Jalan keluar (teks)     |
+--------------------------+
```

- [ ] Satu kerangka untuk kunci medsos, kunci sholat, Deep Friction, dan tantangan baca
- [ ] Kunci sholat memenuhi layar dengan warna waktunya
- [ ] Kalimat janji tetap terlihat saat keyboard terbuka (di layar kecil sekarang tergulir hilang)
- [ ] Mode orang tua: input password dan pesan salah jelas terbaca
- [ ] Tidak ada perubahan pada logika kunci, kredit, dan password

**Berkas:** `LockActivity.kt`, `SholatLockActivity.kt`, `SocialMediaLockActivity.kt`, `DeepFrictionActivity.kt`.

**Selesai bila:** tiap jalur buka kunci diuji di HP: kunci sholat, batas harian, suara, mode orang tua, dan Deep Friction. Di build debug, keempat activity bisa dibuka lewat `adb shell am start`.
