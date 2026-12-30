<p align="center">
  <img src="logo.png" width="100" alt="Logo TaskFlow">
</p>

<h1 align="center">TaskFlow</h1>

<p align="center">
  <strong>Atur harimu, dari jadwal kuliah sampai tenggat kerja.</strong><br>
  Agenda, kalender, dan daftar tugas dalam satu aplikasi Android.
</p>

<p align="center">
  <a href="https://github.com/zerone19/taskflow-android/releases/download/v1.1.0/TaskFlow-v1.1.0.apk"><img src="https://img.shields.io/badge/Unduh_APK-v1.1.0-6735E8?style=for-the-badge&logo=android&logoColor=C1FF43" alt="Unduh APK TaskFlow v1.1.0"></a>
  <a href="https://github.com/zerone19/taskflow-android/releases"><img src="https://img.shields.io/badge/Android-7.0%2B-241545?style=for-the-badge" alt="Android 7.0 atau lebih baru"></a>
</p>

<p align="center">
  Offline-first tanpa login wajib &nbsp;·&nbsp; Plan Personal &amp; Kolaborasi &nbsp;·&nbsp; Akun lokal ber-ID 8 digit
</p>

<p align="center">
  <img src="docs/redesign/today.png" width="23%" alt="Hari Ini v1.1.0 dengan 5 tab navigasi, ringkasan agenda, dan pintasan tanggal">
  &nbsp;
  <img src="docs/redesign/calendar.png" width="23%" alt="Kalender bulanan dan agenda tanggal terpilih">
  &nbsp;
  <img src="docs/redesign/plan.png" width="23%" alt="Tab Plan dengan Plan Personal, Room Plan Kolaborasi, gabung via ID, dan impor .taskflow">
  &nbsp;
  <img src="docs/redesign/tasks.png" width="23%" alt="Daftar tugas dengan pencarian serta filter Plan, prioritas, status, dan tag">
</p>

## Satu tugas, dua waktu

Laporan harus dikumpulkan Jumat pukul 17.00, tapi kamu ingin mengerjakannya Kamis pagi. Di TaskFlow, **waktu pengerjaan dan tenggat bisa diatur terpisah**. Kalau Kamis mendadak ada rapat, pindahkan sesi pengerjaan ke Jumat pagi. Tenggatnya tetap pukul 17.00.

| Buka | Yang bisa kamu lakukan |
| --- | --- |
| **Hari Ini** | Lihat tugas terlambat, agenda sepanjang hari, sesi berjam, dan waktu luang di antara kegiatan. |
| **Kalender** | Pilih tanggal dengan kalender Material 3, tambah kegiatan, dan periksa peringatan jika waktunya bentrok. |
| **Plan** | Kelompokkan tugas dan kegiatan ke dalam **Plan Personal** atau **Kolaborasi** beserta bagian (*Section*) yang dapat dilipat, pantau progres otomatis, bagikan/impor `.taskflow`, dan gunakan **Room Plan** via Invite ID 8 digit. |
| **Tugas** | Pecah tugas menjadi subtugas. Cari berdasarkan judul, catatan, atau tag. Saring menurut **Plan**, tag, status, dan prioritas. |
| **Activity** | Tinjau jadwal aktif (`Coming Up` lintas tanggal), selesai, dan dibatalkan (**Cancelled** otomatis saat melewati tenggat atau waktu selesai/akhir hari) per hari, minggu, bulan, serta perkembangan per Plan. |

## Sesuaikan dengan rutinitasmu

<p align="center">
  <img src="docs/redesign/night.png" width="30%" alt="Agenda TaskFlow v1.1.0 dalam tema Dark">
  &nbsp;
  <img src="docs/redesign/activity.png" width="30%" alt="Statistik Coming Up, Completed, Cancelled, dan perkembangan per Plan di Activity">
  &nbsp;
  <img src="docs/redesign/settings.png" width="30%" alt="Pengaturan pembaruan online, akun lokal 8 digit, izin pengingat, dan tema aplikasi">
</p>

- **Mode alert pengingat.** Atur waktu pengingat (saat mulai, −10/−30 menit, atau khusus) lalu pilih **Mode notifikasi biasa** atau **Mode alarm keras** (saluran alarm khusus, getar kuat, berbunyi berulang hingga dimatikan, dan tombol aksi **Matikan alarm**) langsung di menu **Tambah** untuk **Tugas** maupun **Kegiatan**.
- **`Cancelled` otomatis.** Item aktif yang belum selesai akan otomatis berstatus **Cancelled** jika melewati batas tenggat (atau waktu selesai/akhir hari bila tanpa tenggat). Pindahkan jadwal atau tenggat ke waktu mendatang lewat menu edit untuk mengaktifkannya kembali.
- **Pemilih tanggal & jam Material 3.** Kalender bahasa Indonesia dan dialog jam 24 jam yang mengikuti tema aplikasi.
- **20 tag siap pilih.** Gabungkan Mata Kuliah, Kerjaan, Event, atau [tag lainnya](docs/FEATURE_SPECIFICATION.md#tag-kategori). Kamu juga bisa membuat tag sendiri.
- **Enam tema.** Ikuti tampilan sistem atau pilih Light, Dark, Catppuccin, NightTokyo, Dracula, dan Monochrome. Awal minggu dapat diatur Senin atau Minggu.
- **Notifikasi pembaruan online.** Periksa versi terbaru langsung dari **Pengaturan** dengan indikator titik pada ikon roda gigi saat online (tidak mengirim permintaan jaringan saat offline).
- **Urungkan penghapusan.** Pulihkan tugas beserta subtugasnya dari pesan yang muncul setelah menghapus.

[Galeri tangkapan layar v1.1.0](docs/redesign/README.md) · [Lihat galeri tema](docs/themes/README.md) · [Panduan pengingat](docs/pengingat/README.md) · [Catatan rilis v1.1.0](releases/RELEASE_NOTES_v1.1.0.md)

## Mulai menggunakan TaskFlow

1. [Unduh TaskFlow v1.1.0 untuk Android](https://github.com/zerone19/taskflow-android/releases/download/v1.1.0/TaskFlow-v1.1.0.apk) dan buka berkas APK di perangkat Android 7.0 atau lebih baru.
2. Buka **Hari Ini** dan ketuk **+** untuk membuat tugas atau kegiatan. Untuk mengelola tujuan beserta bagiannya, buka tab **Plan**.
3. Jika ingin menerima pengingat, buka **Pengaturan → Izin & pengingat**. Aktifkan notifikasi, lalu ketuk **Tes notifikasi**. Alarm presisi bersifat opsional.
4. Untuk kolaborasi, salin **ID Akun 8 digit** di **Pengaturan → Akun lokal** atau gabung **Room Plan** memakai Invite ID 8 digit di tab **Plan**.

Jadwal pribadi dan **Plan Personal** tersimpan lokal di perangkat tanpa memerlukan koneksi internet. **Collaboration Room Plan** dan pemeriksaan pembaruan menggunakan koneksi HTTPS terenkripsi; token akun perangkat dienkripsi dengan Android Keystore (AES-256-GCM) dan dikecualikan dari backup/transfer otomatis. Jika memperbarui dari versi sebelumnya, pasang APK di atas versi yang sudah ada agar data lokal bermigrasi otomatis ke Room v11.

## Pengembangan

TaskFlow dibangun dengan Kotlin, Jetpack Compose, Material 3, Room (v11), DataStore, WorkManager, dan AlarmManager. Siapkan JDK 21 dan Android SDK 36, lalu jalankan perintah berikut dari direktori proyek.

```bash
./gradlew testDebugUnitTest lintDebug assembleDebug
```

APK pengembangan tersedia di `app/build/outputs/apk/debug/app-debug.apk`. Backend sinkronisasi **Room Plan** opsional (Cloudflare Workers + D1) berada di direktori `cloudflare-worker/`. Lihat [panduan pengujian](docs/TESTING.md), [model data](docs/DATA_MODEL.md), [sistem desain](docs/DESIGN_SYSTEM.md), dan [alur aplikasi](docs/USER_FLOW.md).

[Laporkan masalah atau usulkan fitur di GitHub](https://github.com/zerone19/taskflow-android/issues)
