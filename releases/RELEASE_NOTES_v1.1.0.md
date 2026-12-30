## TaskFlow untuk Android

[Unduh TaskFlow-v1.1.0.apk](https://github.com/zerone19/taskflow-android/releases/download/v1.1.0/TaskFlow-v1.1.0.apk) untuk Android 7.0 atau lebih baru. Gunakan berkas APK untuk instalasi langsung.

### Yang baru sejak v1.0.3

- **Plan Personal & Kolaborasi (5 tab + FAB):** kelompokkan tugas dan kegiatan ke dalam Plan beserta bagian (*Section*) yang bisa dilipat, pantau progres otomatis, filter per Plan di Tugas & Activity, serta bagikan/impor salinan Plan melalui berkas `.taskflow`.
- **Akun Lokal (ID 8 digit) & Collaboration Room Plan:** buat atau gabung Room Plan dengan Invite ID 8 digit, undang rekan lewat ID, dan kirim pesan Room dengan dukungan sinkronisasi online otomatis maupun mode lokal offline.
- **Mode Alert pengingat:** pilih **Mode notifikasi biasa** atau **Mode alarm keras** (saluran alarm khusus, getar kuat, bunyi berulang hingga dimatikan, serta tombol aksi **Matikan alarm**) langsung di menu **Tambah** baik untuk **Tugas** maupun **Kegiatan**.
- **`Cancelled` otomatis:** item aktif (belum selesai) yang melewati batas tenggat — atau waktu selesai/akhir hari jika tanpa tenggat — otomatis berstatus **Cancelled**. Pindahkan jadwal/tenggat ke waktu mendatang dari menu edit untuk mengaktifkannya kembali.
- **Notifikasi pembaruan online:** kartu pemeriksaan pembaruan di **Pengaturan** dengan indikator titik pada ikon roda gigi saat versi baru tersedia (tidak mengirim permintaan jaringan saat offline).
- **Pemilih tanggal & jam Material 3 & alarm latar belakang:** dialog kalender bahasa Indonesia dan pemilih jam 24 jam bertema aplikasi, `Coming Up` lintas tanggal, serta alarm latar belakang `setAndAllowWhileIdle`.
- **Stabilitas & keamanan:** migrasi Room non-destruktif v8 → v11, enkripsi token akun lokal AES-256-GCM via Android Keystore, kebijakan jaringan TLS-only tanpa HTTP redirect pada request terautentikasi, pengecualian data sensitif dari backup/transfer, dan pembersihan kode/UI generasi lama.

### Memperbarui aplikasi

Pasang APK di atas `v1.0.3` agar seluruh data lokal tetap tersimpan (basis data dimigrasikan otomatis ke Room v11). TaskFlow tetap dapat digunakan untuk jadwal pribadi dan Plan Personal tanpa koneksi internet.

Versi aplikasi 1.1.0 · Kode versi 4 · Paket `com.taskflow.app`
