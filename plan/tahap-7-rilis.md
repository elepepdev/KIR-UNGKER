# Tahap 7: Penyempurnaan dan rilis

- [x] Langit berganti halus saat waktu sholat berganti; mati bila animasi sistem dimatikan
- [x] Ikon aplikasi, splash, dan notifikasi memakai identitas baru
- [x] Huruf 200%, TalkBack, layar kecil, mode gelap, Indonesia dan Inggris, Android 7
- [x] Hapus warna langsung (`Color(0x...)`) di luar `Theme.kt` dan `Langit.kt`, serta teks tak terpakai
- [x] `versionCode` tetap 11: versi ini belum pernah diunggah ke Play Store. Ikon 512 px dan tangkapan layar dua bahasa ada di [`play/`](play/)
- [x] Memutar layar HP tidak lagi mengulang splash dan kembali ke Hari ini
- [x] Atribusi font (OFL) bisa dibuka dari aplikasi

**Penghalang:** rilis menunggu reset upload key di Play Console, karena keystore lama hilang.

Ikon: matahari terbit di atas mushaf terbuka (`ic_launcher_foreground.xml`), dipakai juga untuk ikon monokrom, splash sistem, dan notifikasi (`ic_notif.xml`). Ikon lama memuat watermark "Meta AI".

Grafik pada `play/*-4.png` memakai data contoh.

**Diuji di emulator:** Android 15 dan Android 7, huruf 200% pada lebar 360dp, mode gelap, dua bahasa, putar layar di pembaca mushaf, pergantian Dzuhur ke Ashar dengan animasi menyala dan mati. Label TalkBack diperiksa lewat pohon aksesibilitas, belum didengarkan langsung.

[Tangkapan layar](gambar/7-rilis.webp)
