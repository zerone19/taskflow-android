# Pemeriksaan tampilan · 27 Desember 2026

Emulator Android API 37 dalam mode read-only. Data contoh dibuat di formulir TaskFlow. Ukuran layar diubah melalui wm size dan wm density. Tablet merupakan simulasi lebar 800 dp pada AVD yang sama.

| Skenario | Bukti |
|---|---|
| Hari Ini sebelum tambah | [Agenda kosong](today.png) |
| Simpan dari formulir dengan keyboard aktif | [Sesi 09.00–10.00](ime.png) |
| Buka ulang setelah force-stop | [Sesi tersimpan](saved.png) |
| Kalender menampilkan sesi yang sama | [Agenda 27 Desember](calendar.png) |
| Tugas pada 720 × 1560, 300 dpi | [Terang](tasks.png) · [Gelap](night.png) |
| Tugas pada 1200 × 1800, 240 dpi | [Terang](tablet-light.png) · [Gelap](tablet.png) |

## Pengingat dan tautan

Intent Android membuka [detail yang tersedia](link1.png) saat aplikasi tertutup dan [pesan untuk ID yang hilang](link2.png) ketika aplikasi sudah terbuka. Dari [formulir edit](edit.png), pengingat 10 menit sebelum sesi pukul 09.00 menghasilkan [pemicu pukul 08.50](denied.png) beserta status belum aktif. Izin ditolak lewat dialog Android. Setelah izin diaktifkan kembali dan aplikasi dibuka ulang, Room memuat satu tugas dan WorkManager mempunyai satu pekerjaan aktif bernama `reminder_1`.

Tes pengiriman terpisah memakai item sementara. Pekerjaan awal diganti dengan pemicu lebih dekat. Tes memeriksa jumlah pekerjaan aktif, judul, waktu publikasi, intent dan flag terkirim. Data uji dibersihkan setelah tes.

 Pengiriman notifikasi di perangkat fisik perlu diuji tersendiri.

## Activity

[Tampilan mingguan](activity.png) diambil dari pengujian Compose pada emulator API 37 dengan data contoh. Tiga jadwal dalam minggu terpilih masing-masing berstatus Coming Up, Completed dan Cancelled. Grafik menampilkan 33% karena satu dari tiga jadwal terlaksana. Satu tugas dari tahun lain hanya dihitung ketika periode Semua dipilih.
