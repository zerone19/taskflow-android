# TaskFlow 1.0.2 · Kandidat rilis

Kode versi Android 3 (versionCode). Belum dipublikasikan.

## Perubahan untuk pengguna

- Empat tab menyatukan agenda harian, kalender, tugas dan statistik Activity. Tugas dan kegiatan mendukung jadwal satu kali. Tenggat tugas dapat dipisahkan dari sesi pengerjaan.
- Tema mengikuti sistem secara default. Light dan Dark memakai palet ungu. Empat tema tambahan tersedia di Pengaturan.
- Pilih beberapa dari 20 tag kategori atau buat tag sendiri. Pencarian, filter dan urutan tugas bertahan setelah membuka detail.
- [Izin & pengingat](pengingat/README.md) menampilkan izin, kanal, akses alarm presisi dan status baterai. Tes notifikasi dan sinkronisasi manual tersedia. Pengingat memakai WorkManager dan alarm presisi bila diizinkan.
- Room versi 8 mempertahankan data lama dan mendukung pembatalan jadwal. Hapus otomatis dihentikan. Urungkan memulihkan ID dan subtugas.
- TaskFlow tidak menggunakan layanan percakapan eksternal. Saat aplikasi dibuka, kredensial lokal lama dibersihkan tanpa mengubah data tugas atau pengaturan jadwal.
- Pilihan di formulir bisa pindah baris pada layar sempit.

## Build

Gunakan JDK 21 dan Gradle wrapper 8.14.5. Untuk memeriksa build rilis lokal tanpa kredensial, gunakan `./gradlew -PunsignedRelease=true assembleRelease bundleRelease`. APK tanpa tanda tangan tidak dapat dipasang. Rilis ke pengguna memerlukan keystore asli dan verifikasi tanda tangan.
