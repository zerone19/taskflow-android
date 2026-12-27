# TaskFlow sebagai pengatur jadwal pribadi

**Rancangan 26 Desember 2026 · Implementasi jadwal satu kali dimulai 27 Desember.** Lihat [progres](../progress.md) untuk hasil pengujian.

Saat membuka TaskFlow, pengguna perlu tahu apa yang harus dilakukan sekarang, kapan waktu berikutnya tersedia, dan apa yang perlu dijadwalkan ulang. Pencatatan, kalender, dan pengingat tetap berfungsi tanpa akun atau internet.

## Keputusan fitur

Sebelum perubahan, form 1.0.2 hanya menyediakan pemilih tanggal. Pengingat mengikuti nilai `dueDate`. Prioritas pertama adalah membedakan tanggal, jam kegiatan, dan batas penyelesaian tugas.

| Keputusan | Fitur | Alasan |
|---|---|---|
| Tambah dahulu | Agenda hari ini, jam mulai dan selesai, kegiatan sepanjang hari, tenggat, pindah jadwal, peringatan bentrok, pengingat sebelum mulai | Pengguna bisa menyusun dan menyesuaikan satu hari penuh. |
| Tambah berikutnya | Jadwal berulang, tampilan minggu, tunda pengingat | Mengurangi input berulang setelah penjadwalan satu kali stabil. |
| Pertahankan | Kalender bulan, tugas tanpa jadwal, subtugas, pencarian, prioritas, tag, konfirmasi hapus, Undo, tema, penyimpanan lokal | Mendukung perencanaan dan menjaga data lama. |
| Statistik | Activity merangkum tiga status jadwal per periode. Filter Selesai tetap tersedia di Tugas. | Memantau pelaksanaan jadwal. |
| Hapus dari rancangan | Hapus otomatis permanen, status Working dan Cancelled yang disimpulkan tanpa aksi pengguna | Tugas yang terlambat tetap bisa dijadwalkan ulang. Status harus mencerminkan tindakan pengguna. |
| Tunda | Sinkronisasi akun, kalender eksternal, kolaborasi dan analitik lanjutan | Belum diperlukan untuk alur lokal. |

## Navigasi yang diusulkan

| Tujuan | Isi dan tindakan utama |
|---|---|
| **Hari Ini** · halaman awal | Tugas terlambat, kegiatan sepanjang hari, agenda berurutan menurut jam dan tugas yang jatuh tempo hari ini. Tampilkan jeda di antara kegiatan. Ketuk jeda untuk menambah kegiatan. |
| **Kalender** | Pilih tanggal pada bulan untuk melihat agenda tanggal itu. Tombol Hari Ini kembali ke tanggal sekarang. Tombol tambah memakai tanggal terpilih. |
| **Tugas** | Semua tugas, termasuk yang belum dijadwalkan. Sediakan filter Belum terjadwal, Terlambat dan Selesai, pencarian, prioritas serta tag. |
| **Activity** | Grafik dan jumlah Coming Up, Completed dan Cancelled. Pilih periode atau status untuk meninjau daftar. |

Pengaturan diakses melalui ikon roda gigi. Isinya mencakup tema, preferensi pengingat dan awal minggu. Tombol tambah tersedia di tiga halaman perencanaan. Setelah menyimpan atau membatalkan, kembalikan pengguna ke halaman asal beserta tanggal, pencarian dan filter sebelumnya. Jika item tersimpan di hari lain, tawarkan **Lihat jadwal**.

## Aturan penjadwalan

- **Tugas** membutuhkan judul. Tenggat, waktu pengerjaan, prioritas, catatan, tag dan subtugas bersifat opsional. Tugas tanpa jam pengerjaan tetap bisa memiliki tenggat. Tugas tanpa tanggal masuk ke Belum terjadwal.
- **Kegiatan** membutuhkan judul dan tanggal. Pilih sepanjang hari atau tentukan waktu mulai dan selesai. Akhir harus setelah awal. Untuk kegiatan lintas tengah malam, tampilkan tanggal akhir secara eksplisit. Tandai kegiatan selesai atau batalkan melalui detail agar status tercatat di Activity.
- **Waktu dan tenggat** disimpan terpisah. Memindahkan waktu pengerjaan tidak menggeser tenggat. Jika sesi melewati tenggat, beri peringatan. Tenggat tanpa jam baru terlambat setelah hari lokal berganti. Jangan mengubah tanggal sepanjang hari menjadi jam tengah malam UTC.
- **Bentrok** terjadi jika dua rentang waktu saling tumpang tindih. Jadwal 09.00–10.00 dan 10.00–11.00 boleh berdampingan. Tawarkan Ubah waktu atau Tetap simpan. Abaikan tenggat tanpa durasi dan item yang sedang diedit sendiri.
- **Pengingat** bersifat opsional. Pilih saat mulai, 10 menit sebelumnya, 30 menit sebelumnya, atau waktu khusus. Untuk tugas tanpa sesi, gunakan tenggat. Jika hanya ada tanggal, minta jam lokal. Tampilkan waktu pengingat sebenarnya. Jika izin ditolak, simpan jadwal dan tampilkan status pengingat nonaktif.
- **Perubahan** harus membatalkan pengingat lama saat jadwal dipindah, dihapus atau tugas selesai. Undo memulihkan data beserta pengingat yang masih relevan. Tunda pengingat hanya mengubah notifikasi berikutnya.
- **Pengulangan tahap kedua** mendukung harian, mingguan pada hari terpilih dan bulanan, dengan tanggal akhir opsional. Bedakan perubahan satu kejadian dan seluruh rangkaian. Menyelesaikan satu tugas berulang tidak menyelesaikan kejadian berikutnya.

## Contoh alur yang harus lulus

1. Buat tugas “Kirim laporan” dengan tenggat Jumat pukul 17.00. Jadwalkan pengerjaan Kamis pukul 14.00–15.00. Pindahkan sesi ke Jumat pagi. Tenggat tetap Jumat pukul 17.00 dan sesi Kamis hilang.
2. Tambahkan rapat pukul 09.00–10.00 dengan pengingat 10 menit sebelumnya. Jadwalkan kegiatan kedua pukul 09.30. Peringatan bentrok muncul, lalu hilang jika waktu dipindah ke 10.00.
3. Pilih hari esok di Kalender dan buat kegiatan sepanjang hari. Setelah aplikasi ditutup dan dibuka, tanggalnya tetap sama. Hari Ini tidak menampilkannya sebelum hari berganti.
4. Buka tugas terlambat dari Hari Ini, jadwalkan ulang, lalu tandai selesai. Tugas berpindah ke filter Selesai dan tidak lagi memicu pengingat.
5. Buka tugas dari pencarian, hapus dengan konfirmasi, lalu pilih Undo. Judul, ID, subtugas, tenggat dan konteks pencarian kembali.

## Urutan implementasi dan perlindungan data

1. Sesuaikan [kebutuhan](REQUIREMENTS.md), [fitur](FEATURE_SPECIFICATION.md), [alur](USER_FLOW.md), [layar](SCREEN_SPECIFICATION.md) dan [model data](DATA_MODEL.md) sebelum membuat desain terperinci. Bedakan data tugas dari rentang kegiatan agar satu tugas tidak terduplikasi.
2. Rancang migrasi Room dari versi 6. Pertahankan ID, relasi subtugas, status, tag dan nilai tenggat lama. Cocokkan tanggal lama dengan yang ditampilkan versi sebelumnya. Jangan menebak durasi atau jam dari data yang hanya berisi tanggal.
3. Saat menghentikan hapus otomatis, batalkan pekerjaan terjadwal lama dan pastikan worker lama tidak dapat menghapus data. Pertahankan tugas terdampak dan beri tahu pengguna. Bersihkan kredensial lama saat pembaruan.
4. Bangun alur satu kali, uji migrasi dan pengingat di perangkat, lalu lanjut ke pengulangan dan tampilan minggu. Periksa mode offline, pergantian hari, perubahan zona waktu, izin ditolak dan pemulihan setelah aplikasi dibuka ulang sesuai [strategi pengujian](TESTING.md).
