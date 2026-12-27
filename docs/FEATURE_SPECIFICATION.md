# Perilaku jadwal pribadi

## Aturan item

| Kondisi | Hasil |
|---|---|
| Tugas tanpa rencana dan tenggat | Masuk Belum terjadwal. Catatan, prioritas, tag dan subtugas opsional. |
| Rencana hanya tanggal | Masuk Sepanjang hari. Pindah atau lepas rencana mempertahankan tenggat. |
| Tugas jatuh tempo pada hari sesi | Satu kartu memuat keduanya. Tugas selesai masuk filter Selesai dan dapat dibuka kembali. |
| Kegiatan | Wajib tanggal, sepanjang hari atau rentang jam. Simpan riwayat setelah berakhir. |
| Tenggat tanpa jam | Terlambat sejak awal hari lokal berikutnya. Sesi yang lewat tidak mengubah status. |

## Simpan dan pengingat

Validasi judul setelah trim, tanggal dan akhir sesudah awal termasuk tanggal akhir lintas malam. Dua interval bentrok bila awal masing-masing mendahului akhir lainnya. Abaikan ID sendiri, item selesai dan tanggal tanpa jam. Beri pilihan Ubah waktu atau Tetap simpan jika bentrok atau sesi melewati tenggat.

Simpan lokal satu kali sebelum memperbarui pekerjaan unik per ID. Acuan pengingat adalah awal sesi atau tenggat jika tanpa sesi. Pilihan meliputi saat mulai, 10 atau 30 menit sebelumnya dan waktu khusus. Minta jam untuk tanggal saja. Tampilkan waktu aktual dan status jika izin tidak tersedia. Hapus, selesai dan pindah membatalkan pemicu lama. Buka kembali dan Urungkan hanya mengaktifkan pemicu mendatang.

## Tahap lanjutan

Uji kejadian tunggal dan seluruh rangkaian secara terpisah untuk pengulangan harian, mingguan dan bulanan. Tunda hanya mengubah notifikasi. Lihat [contoh pengujian](RANCANGAN_FITUR_JADWAL.md).

## Activity

Grafik status bersumber dari jadwal lokal dan diperbarui saat data berubah. Pilih hari, minggu, bulan atau semua waktu. Untuk aturan perhitungan, penyaringan dan pembatalan lihat [Activity](USER_FLOW.md#9-activity).

## Tag kategori

Pada formulir tugas atau kegiatan, ketuk **Tag kategori** di bawah judul. Pilih satu atau beberapa tag, atau tulis tag sendiri di kolom **Tag pilihan** dengan pemisah koma. Ketuk tag aktif untuk melepasnya. **Terapkan** memperbarui formulir, **Batal** mempertahankan pilihan sebelumnya. Ketuk **Simpan** untuk menyimpan item.

| Kelompok | Tag bawaan |
|---|---|
| Pendidikan | Mata Kuliah, Tugas Kuliah, Ujian, Praktikum, Belajar |
| Pekerjaan | Kerjaan, Rapat, Proyek, Freelance, Wawancara |
| Agenda & sosial | Event, Organisasi, Keluarga, Komunitas, Perjalanan |
| Keseharian | Kesehatan, Olahraga, Keuangan, Belanja, Hobi |

Tag tidak mengubah jenis item. Event dapat dipakai untuk tugas persiapan acara. Tag yang sama dengan kapitalisasi berbeda dihitung sekali saat diterapkan. Tugas dan kegiatan memakai kolom tag yang sudah ada.

Di tab Tugas, **Semua tag** muncul ketika ada tugas bertag. Pilih satu tag untuk mempersempit hasil pencarian dan filter lainnya. Pencocokan memakai nama tag lengkap tanpa membedakan kapitalisasi. Kembali ke **Semua tag** untuk menghapus filter.
