# Kebutuhan TaskFlow

Pengguna dapat merencanakan hari tanpa akun, jaringan atau izin notifikasi. Gunakan Kotlin, Compose Material 3 dan Room. Pertahankan dukungan API 24, tema terang dan gelap, ponsel serta tablet. Hindari dependensi tambahan tanpa kebutuhan teknis.

## Kriteria penerimaan tahap pertama

1. Saat dibuka, Hari Ini menunjukkan tugas terlambat, agenda lokal dan jeda. Kalender dan Tugas memakai data yang sama. Pergantian hari memperbarui status.
2. Pengguna bisa mencatat tugas hanya dengan judul, kemudian mengatur pengerjaan terpisah dari tenggat. Kegiatan wajib bertanggal. Tugas dan kegiatan dapat ditandai selesai atau dibatalkan dari detail.
3. Jadwal dapat dipindah, diedit dan dihapus dengan konfirmasi. Urungkan memulihkan ID dan subtugas. Perubahan yang gagal tidak boleh menghapus draf.
4. Pengingat opsional tetap bisa diatur setelah izin ditolak. Notifikasi membuka detail terbaru atau menjelaskan bahwa item sudah hilang.
5. Peningkatan dari Room 6 menjaga data dan menghentikan hapus otomatis. Bersihkan kredensial layanan lama pada perangkat saat aplikasi dibuka.
6. Bedakan memuat, kosong, hasil pencarian kosong dan gagal. Sediakan coba lagi tanpa reset. Pastikan tombol simpan dan hasil pencarian terjangkau saat keyboard terbuka.

Uji dengan [skenario penerimaan](USER_FLOW.md#8-skenario-penerimaan-sebelum-mengganti-alur-lama). Pengulangan, minggu dan tunda mengikuti stabilisasi alur satu kali. Sinkronisasi akun dan kolaborasi di luar tahap ini.
