# Rancangan layar jadwal

Referensi awal berasal dari [tema proyek](../design/taskflow/DESIGN.md), [daftar](../design/home_taskflow_populated/code.html) dan [timeline](../design/jadwal_kalender_taskflow/code.html). Daftar lama mengutamakan pencarian semua tugas. Pindahkan kontrol tersebut ke Tugas agar Hari Ini langsung menampilkan urutan waktu. Pertahankan pemisahan judul, catatan dan subtugas dari [detail](../design/task_detail_taskflow/code.html). Pecah tanggal tunggal pada [formulir](../design/add_task_taskflow/code.html) menjadi rencana dan tenggat.

## Komposisi

| Area | Hari Ini | Kalender | Tugas |
|---|---|---|---|
| Atas | Judul dan roda gigi | Judul dan roda gigi | Judul dan roda gigi |
| Konteks | Ilustrasi lanskap, tanggal, jumlah tugas dan kegiatan, pintasan tujuh hari | Bulan, panah, grid 7 kolom, Hari Ini | Pencarian, filter status, prioritas, urutan |
| Isi | Terlambat, sepanjang hari, jam dan tenggat | Agenda tanggal terpilih | Kartu dengan centang, tag dan tenggat |
| Aksi | Tambah hari ini | Tambah pada pilihan | Tambah tanpa tanggal |

Gunakan bilah navigasi empat tujuan dan tombol tambah berwarna ungu pada tema bawaan di tengah bilah. Dari Activity, tombol ini membuka formulir untuk hari ini. Batasi lebar kolom baca di tablet. Jeda antarblok waktu menjadi tombol. Pada formulir, tampilkan tanggal akhir untuk sesi berjam dan waktu aktual pengingat. Dialog bentrok menjelaskan item dan rentang waktu. Bedakan indikator memuat, ajakan menambah isi dan kegagalan yang dapat dicoba lagi.

## Token dari implementasi tema

Gunakan MaterialTheme untuk semua pasangan latar dan teks. Tema Light memakai ungu #6735E8, latar putih #FFFFFF dan teks #1C152B. Tema Dark memakai ungu muda #C2A7FF, latar hitam #000000 dan permukaan #15131B. Gunakan titleMedium untuk judul item, bodyMedium untuk rincian dan labelLarge untuk bagian. Skala spasi 4, 8, 16, 24 dan 32 dp. Area ketuk minimal 48 dp. Sertakan label untuk ikon dan status, termasuk Terlambat.

## Tanggal dan pencarian

Ketuk tanggal di Hari Ini untuk membuka Kalender pada hari tersebut. Deretan tanggal mengikuti pengaturan awal minggu. Titik pada kedua layar menandakan rencana atau tenggat aktif, termasuk sesi lintas hari. Sesi yang berakhir tepat tengah malam hanya ditandai sampai hari sebelumnya.

Pada layar Tugas, ikon silang menghapus kata kunci tanpa mengubah filter dan urutan. Pilihan aktif menggunakan warna utama tema. Formulir mengelompokkan rencana dan tenggat, lalu pengingat dan prioritas.

## Activity

Grafik donat memuat persentase terlaksana. Legenda menampilkan label dan jumlah masing-masing status, sekaligus menyaring daftar di bawah grafik. Setiap baris menyertakan judul, tanggal dan status tertulis. Tanpa data, tampilkan cincin netral dan tanda pisah.

## Logo TaskFlow

[Master SVG](../logo.svg) dan [PNG 1024 × 1024](../logo.png) memadukan centang putih dan garis sejajar lime #C1FF43 pada latar ungu #6735E8. Warna lime menjadi aksen khusus logo.

Ikon adaptif memisahkan latar dan simbol dengan skala 0,68 di tengah viewport 108. Android 7 memakai PNG persegi membulat dan lingkaran pada lima kepadatan layar. Ikon notifikasi memakai siluet tanpa bidang latar. Warna latar saat aplikasi dibuka mengikuti tema sistem.

## Tema aplikasi

Buka **Pengaturan → Tema aplikasi**. Setiap baris menampilkan contoh warna, nama dan tombol radio. Seluruh baris dapat diketuk. Tema berubah langsung dan disimpan di DataStore tanpa tombol simpan.

| Pilihan | Tampilan |
|---|---|
| Ikuti sistem | Default instalasi baru. Mengikuti mode terang atau gelap Android dan menampilkan mode yang sedang aktif. |
| Light | Latar putih dengan aksen ungu. |
| Dark | Latar hitam dengan aksen ungu. |
| Catppuccin | Palet gelap terinspirasi Mocha, dengan ungu lembut dan persik. |
| NightTokyo | Biru malam dengan aksen biru muda dan sian. |
| Dracula | Latar ungu gelap dengan aksen merah muda dan hijau. |
| Monochrome | Hitam, putih dan abu-abu. |

Pilihan manual tetap berlaku saat mode Android berubah. Nilai lama `dark_mode` dipertahankan sebagai Light atau Dark sampai pengguna memilih tema. Pilih Ikuti sistem untuk kembali ke pengaturan otomatis. Tema berlaku pada layar Compose termasuk ilustrasi dan grafik. Ikon peluncur, layar pembuka Android dan dialog tanggal serta jam bawaan Android menggunakan tema masing-masing.
