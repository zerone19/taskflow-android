<p align="center">
  <img src="logo.png" width="100" alt="Logo TaskFlow">
</p>

<h1 align="center">TaskFlow</h1>

<p align="center">
  <strong>Atur harimu, dari jadwal kuliah sampai tenggat kerja.</strong><br>
  Agenda, kalender, dan daftar tugas dalam satu aplikasi Android.
</p>

<p align="center">
  <a href="https://github.com/zerone19/taskflow-android/releases/download/v1.0.3/TaskFlow-v1.0.3.apk"><img src="https://img.shields.io/badge/Unduh_APK-v1.0.3-6735E8?style=for-the-badge&logo=android&logoColor=C1FF43" alt="Unduh APK TaskFlow v1.0.3"></a>
  <a href="https://github.com/zerone19/taskflow-android/releases"><img src="https://img.shields.io/badge/Android-7.0%2B-241545?style=for-the-badge" alt="Android 7.0 atau lebih baru"></a>
</p>

<p align="center">
  Tanpa akun &nbsp;·&nbsp; Bisa dipakai offline &nbsp;·&nbsp; Data tersimpan di perangkat
</p>

<p align="center">
  <img src="docs/redesign/today.png" width="30%" alt="Hari Ini dengan ringkasan agenda dan pintasan tanggal">
  &nbsp;
  <img src="docs/redesign/calendar.png" width="30%" alt="Kalender bulanan dan agenda tanggal terpilih">
  &nbsp;
  <img src="docs/redesign/tasks.png" width="30%" alt="Daftar tugas dengan pencarian dan filter tag">
</p>

## Satu tugas, dua waktu

Laporan harus dikumpulkan Jumat pukul 17.00, tapi kamu ingin mengerjakannya Kamis pagi. Di TaskFlow, **waktu pengerjaan dan tenggat bisa diatur terpisah**. Kalau Kamis mendadak ada rapat, pindahkan sesi pengerjaan ke Jumat pagi. Tenggatnya tetap pukul 17.00.

| Buka | Yang bisa kamu lakukan |
| --- | --- |
| **Hari Ini** | Lihat tugas terlambat, agenda sepanjang hari, sesi berjam, dan waktu luang di antara kegiatan. |
| **Kalender** | Pilih tanggal untuk melihat agenda, tambah kegiatan, dan periksa peringatan jika waktunya bentrok. |
| **Tugas** | Pecah tugas menjadi subtugas. Cari berdasarkan judul, catatan, atau tag. Saring menurut status dan prioritas. |
| **Activity** | Tinjau jadwal aktif, selesai, dan dibatalkan per hari, minggu, atau bulan. Ketuk legenda grafik untuk melihat rinciannya. |

## Sesuaikan dengan rutinitasmu

<p align="center">
  <img src="docs/redesign/night.png" width="30%" alt="Agenda TaskFlow dalam tema Dark">
  &nbsp;
  <img src="docs/redesign/activity.png" width="30%" alt="Statistik dan grafik penyelesaian jadwal di Activity">
  &nbsp;
  <img src="docs/redesign/settings.png" width="30%" alt="Pengaturan tema, izin pengingat, dan awal minggu">
</p>

- **20 tag siap pilih.** Gabungkan Mata Kuliah, Kerjaan, Event, atau [tag lainnya](docs/FEATURE_SPECIFICATION.md#tag-kategori). Kamu juga bisa membuat tag sendiri.
- **Pengingat sesuai kebutuhan.** Pilih saat mulai, 10 atau 30 menit sebelumnya, atau waktu khusus. Ketuk notifikasi untuk langsung membuka detail.
- **Enam tema.** Ikuti tampilan sistem atau pilih Light, Dark, Catppuccin, NightTokyo, Dracula, dan Monochrome. Kamu juga bisa memulai minggu pada Senin atau Minggu.
- **Urungkan penghapusan.** Pulihkan tugas beserta subtugasnya dari pesan yang muncul setelah menghapus.

[Lihat galeri tema](docs/themes/README.md) · [Panduan pengingat](docs/pengingat/README.md) · [Catatan rilis](https://github.com/zerone19/taskflow-android/releases)

## Mulai menggunakan TaskFlow

1. [Unduh TaskFlow v1.0.3 untuk Android](https://github.com/zerone19/taskflow-android/releases/download/v1.0.3/TaskFlow-v1.0.3.apk) dan buka berkas APK di perangkat Android 7.0 atau lebih baru.
2. Buka **Hari Ini** dan ketuk **+** untuk membuat tugas atau kegiatan. Untuk mencatat tugas tanpa menentukan tanggal, mulai dari tab **Tugas**.
3. Jika ingin menerima pengingat, buka **Pengaturan → Izin & pengingat**. Aktifkan notifikasi, lalu ketuk **Tes notifikasi**. Alarm presisi bersifat opsional.

TaskFlow menyimpan jadwal di perangkat tanpa sinkronisasi cloud. Jika memperbarui aplikasi, pasang APK di atas versi yang sudah ada. Menghapus aplikasi dapat menghapus data lokal.

## Pengembangan

TaskFlow dibangun dengan Kotlin, Jetpack Compose, Material 3, Room, WorkManager, dan AlarmManager. Siapkan JDK 21 dan Android SDK 36, lalu jalankan perintah berikut dari direktori proyek.

```bash
./gradlew testDebugUnitTest lintDebug assembleDebug
```

APK pengembangan tersedia di `app/build/outputs/apk/debug/app-debug.apk`. Lihat [panduan pengujian](docs/TESTING.md) dan [alur aplikasi](docs/USER_FLOW.md).

[Laporkan masalah atau usulkan fitur di GitHub](https://github.com/zerone19/taskflow-android/issues)
