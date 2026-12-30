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

- [x] Satu kerangka untuk kunci medsos, kunci sholat, Deep Friction, dan tantangan baca
- [x] Kunci sholat memenuhi layar dengan warna waktunya
- [x] Kalimat janji tetap terlihat saat keyboard terbuka (di layar kecil sekarang tergulir hilang)
- [x] Mode orang tua: input password dan pesan salah jelas terbaca
- [x] Tidak ada perubahan pada logika kunci, kredit, dan password
- [x] [Tangkapan layar](gambar/3-layar-kunci.webp)

Diuji di emulator: Susun Kata sampai aplikasi terbuka dan kredit bertambah, janji sholat, password salah dan benar, pilihan Ikhlas, kunci harian, Deep Friction, huruf 150%, dan layar mendatar. Belum diuji: membaca dengan suara sampai selesai, karena emulator tidak punya mikrofon.

**Berkas:** `Kerangkakunci.kt`, `LockActivity.kt`, `SholatLockActivity.kt`, `SocialMediaLockActivity.kt`, `DeepFrictionActivity.kt`.

**Selesai bila:** tiap jalur buka kunci diuji di HP: kunci sholat, batas harian, suara, mode orang tua, dan Deep Friction. Di build debug, keempat activity bisa dibuka lewat `adb shell am start`.
