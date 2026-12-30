# Alur baru TaskFlow — pengatur jadwal pribadi

**Status · Rancangan 26 Desember 2026.** Dokumen ini menggantikan alur lama yang selalu kembali ke Home. Versi sebelum migrasi memakai lima tab. Implementasi lokal memakai empat tab termasuk Activity pada 27 Desember 2026. Gunakan alur ini bersama [rancangan fitur jadwal](RANCANGAN_FITUR_JADWAL.md) untuk pengembangan berikutnya.

## 1. Masuk dan berpindah halaman

```mermaid
flowchart TD
    A[Buka aplikasi] --> B[Buka data lokal dan periksa versi]
    B -->|Gagal| C[Tampilkan masalah dan Coba lagi]
    C --> B
    B -->|Siap| D{Sumber masuk}
    D -->|Ikon aplikasi| H[Hari Ini]
    D -->|Notifikasi| N{Item masih tersedia?}
    N -->|Ya| I[Detail terbaru]
    N -->|Tidak| X[Beri tahu pengguna] --> H
    H <--> K[Kalender]
    K <--> T[Tugas]
    T <--> S[Activity]
    S <--> H
    S --> I
    H --> P[Tambah atau buka item]
    K --> P
    T --> P
    P -->|Tambah| F[Formulir]
    P -->|Buka| I
    I -->|Edit atau pindah jadwal| F
    F -->|Simpan berhasil atau batal| R[Kembali ke layar asal]
    I -->|Kembali atau hapus berhasil| R
```

Aplikasi bisa dibuka tanpa akun dan koneksi internet. Pada penggunaan pertama, **Hari Ini** menampilkan agenda kosong dengan tindakan **Tambah tugas** dan **Tambah kegiatan**. Tidak ada formulir wajib sebelum pengguna bisa mulai.

| Halaman | Yang ditampilkan | Aksi utama |
|---|---|---|
| Hari Ini | Tugas terlambat, item sepanjang hari, urutan jam, jeda dan tenggat hari ini | Buka detail, tandai tugas selesai, pindah jadwal, atau ketuk jeda untuk mengisi waktu |
| Kalender | Kalender bulan dan agenda untuk tanggal terpilih | Pilih tanggal, tambah pada tanggal itu, atau tekan Hari Ini untuk kembali ke tanggal sekarang tanpa keluar dari Kalender |
| Tugas | Semua tugas dengan pencarian, tag, prioritas dan filter Belum terjadwal, Terlambat, Selesai | Catat tugas tanpa tanggal, beri jadwal, atau buka kembali tugas selesai |
| Activity | Jumlah dan proporsi tiga status pada periode terpilih | Saring berdasarkan status dan buka detail |

**Pengaturan** dibuka dari ikon roda gigi pada keempat halaman. Perubahan tema, awal minggu dan preferensi pengingat disimpan lokal. Tombol kembali memulihkan halaman sebelumnya.

### Aturan navigasi

- Setiap tab mengingat tanggal, pencarian, filter, urutan dan posisi gulirnya. Berpindah tab tidak menumpuk salinan halaman yang sama.
- Dari daftar, buka detail lalu edit. Simpan mengembalikan pengguna ke detail yang sudah diperbarui. Kembali dari detail membuka daftar asal. Hapus dari detail langsung kembali ke daftar asal.
- Saat aplikasi dibuka lewat notifikasi, cari item berdasarkan ID. Jika aplikasi sebelumnya tertutup, kembali dari detail menuju Hari Ini. Jika aplikasi sudah terbuka, kembali ke layar sebelumnya. Pertahankan draf yang sedang diisi.
- Jika hasil perubahan berada di tanggal lain atau keluar dari filter aktif, pertahankan konteks asal dan tawarkan **Lihat jadwal** atau **Lihat tugas**. Jangan mengosongkan pencarian secara otomatis.

## 2. Tambah tugas atau kegiatan

| Titik masuk | Nilai awal |
|---|---|
| Tombol tambah di Hari Ini | Tanggal hari ini, bisa dikosongkan untuk tugas |
| Tombol tambah di Kalender | Tanggal yang sedang dipilih |
| Ketuk jeda agenda | Waktu awal dan akhir jeda sebagai usulan yang bisa disunting |
| Tombol tambah di Tugas | Jenis Tugas, tanpa tanggal. Jika diubah menjadi Kegiatan, pengguna perlu memilih tanggal. |

1. Pilih **Tugas** untuk sesuatu yang perlu diselesaikan atau **Kegiatan** untuk waktu yang sudah dialokasikan.
2. Masukkan judul. Untuk tugas, pengguna boleh langsung menyimpan. Catatan, prioritas, tag, subtugas, tenggat dan waktu pengerjaan bersifat opsional. Untuk kegiatan, pilih tanggal dan tentukan sepanjang hari atau rentang jam.
3. Tanggal tugas dari Hari Ini atau Kalender mengisi **rencana pengerjaan**, tanpa menetapkan tenggat. Rencana tanpa jam tampil di bagian sepanjang hari. Tugas tanpa rencana maupun tenggat hanya muncul di Tugas sampai diberi tanggal.
4. Bila pengingat diaktifkan, tampilkan tanggal dan jam notifikasi sebelum menyimpan. Jika belum ada acuan waktu, minta pengguna memilihnya atau mematikan pengingat.
5. Jalankan pemeriksaan dan penyimpanan pada bagian berikut. Batal tanpa perubahan langsung kembali. Jika ada perubahan yang belum tersimpan, tawarkan **Lanjut mengedit** atau **Buang perubahan**.

## 3. Validasi dan penyimpanan

```mermaid
flowchart TD
    A[Tekan Simpan] --> B{Input valid?}
    B -->|Tidak| C[Tandai kolom dan pertahankan isian]
    C --> A
    B -->|Ya| D{Bentrok atau lewat tenggat?}
    D -->|Ya| E{Keputusan pengguna}
    E -->|Ubah waktu| C
    E -->|Tetap simpan| F[Simpan transaksi lokal]
    D -->|Tidak| F
    F -->|Gagal| G[Pertahankan draf dan tawarkan coba lagi]
    G --> A
    F -->|Berhasil| H[Perbarui semua tampilan dari data lokal]
    H --> I[Sesuaikan pengingat dan tampilkan status]
    I --> J[Kembali ke asal atau detail]
```

- **Blokir simpan** jika judul kosong, tanggal kegiatan belum dipilih, atau waktu akhir tidak lebih besar dari waktu mulai. Untuk lintas tengah malam, pengguna menentukan tanggal akhir. Cegah simpan ganda selama transaksi berlangsung.
- **Beri peringatan** jika dua rentang jam bertumpang tindih atau pengerjaan berakhir sesudah tenggat. Tampilkan nama dan waktu yang bentrok. Abaikan item yang sedang diedit, tenggat tanpa durasi dan batas yang tepat berdampingan.
- **Jika item sudah hilang**, hentikan edit, pertahankan isian untuk disalin dan tawarkan kembali ke daftar. Jangan melaporkan sukses atau membuat duplikat.
- **Jika pengingat gagal** setelah data tersimpan, tampilkan “Jadwal tersimpan, pengingat belum aktif”. Tawarkan pengaturan izin atau coba lagi khusus pengingat.

## 4. Menjalankan dan mengubah jadwal

| Tindakan | Dampak pada sistem |
|---|---|
| Jadwalkan tugas | Tambahkan waktu pengerjaan ke tugas yang sama. Jangan membuat kegiatan kedua untuk tugas tersebut. |
| Pindah jadwal | Ubah waktu pengerjaan atau rentang kegiatan, periksa bentrok, lalu perbarui pengingat terkait. Tenggat hanya berubah jika disunting tersendiri. |
| Lepas jadwal tugas | Hapus rencana pengerjaan saja. Jika ada tenggat, tetap tampilkan pada tanggal tenggat. Jika keduanya kosong, masukkan ke Belum terjadwal. |
| Tandai selesai | Keluarkan tugas dari agenda aktif dan daftar terlambat. Batalkan pengingat, pertahankan riwayat di Tugas → Selesai. |
| Buka kembali | Hitung ulang status dari waktu saat ini. Aktifkan kembali hanya pengingat yang masih relevan dan belum lewat. |
| Kegiatan berakhir | Tetap aktif sampai pengguna menandai selesai atau membatalkan. Kegiatan selesai dan batal dapat dibuka lagi dari Activity. |
| Hapus | Tampilkan nama item dan dampaknya pada subtugas. Batal mempertahankan data. Konfirmasi menghapus item beserta relasinya dan membatalkan pengingat. |
| Urungkan | Selama opsi tersedia, pulihkan ID, subtugas, jadwal dan tenggat dalam satu transaksi, lalu jadwalkan ulang pengingat yang masih berlaku. Jika gagal, tampilkan kesalahan dan pertahankan opsi coba lagi. |

**Pergantian hari.** Hitung ulang Hari Ini ketika tanggal lokal berganti dan saat aplikasi aktif kembali. Tugas tanpa jam tenggat baru terlambat setelah tanggal tenggat berakhir. Sesi yang terlewat tidak otomatis membuat tugas terlambat, selesai atau terhapus. Bila sesi dan tenggat jatuh di hari yang sama, tampilkan tenggat pada kartu sesi dan hitung tugas satu kali.

## 5. Alur data dan pengingat

Mengikuti [arsitektur proyek](ARCHITECTURE.md), layar mengirim aksi ke ViewModel. Repository mengoordinasikan Room dan penjadwalan pengingat. Semua tab membaca perubahan dari data lokal yang sama melalui Flow.

1. Simpan item, relasi dan waktu pengingat yang diinginkan dalam transaksi Room. Jika transaksi gagal, jadwal pengingat lama tetap berlaku.
2. Setelah transaksi berhasil, batalkan pekerjaan usang dan buat atau ganti pekerjaan berdasarkan ID item dan waktu pemicu. Jika izin ditolak, tandai pengingat tidak aktif. Periksa kembali saat izin berubah atau aplikasi dibuka ulang.
3. Saat pekerjaan berjalan, baca kembali data. Abaikan pemicu lama, item hilang, tugas selesai dan pengingat yang sudah dikirim. Jika masih berlaku, tampilkan notifikasi yang membuka detail terbaru.
4. Saat zona waktu berubah, pertahankan tanggal lokal untuk item sepanjang hari dan tinjau ulang waktu notifikasi. Jangan membuat notifikasi kedua untuk kejadian yang sama.

## 6. Transisi dari versi 1.0.2

- Sebelum memproses agenda, hentikan pekerjaan hapus otomatis dan pastikan worker lama tidak bisa menghapus tugas. Beri tahu pengguna bahwa tugas dengan jadwal hapus lama tetap disimpan.
- Migrasikan Room versi 6 tanpa menghapus data. Pertahankan ID, isi, status selesai, relasi subtugas, tag dan tenggat. Jangan mengarang jam atau durasi dari tanggal lama. Jika migrasi gagal, tampilkan opsi coba lagi tanpa mereset database.
- Arahkan fungsi daftar TASK ke Tugas dan DATE ke Kalender. Filter Selesai tetap tersedia di Tugas. Activity memuat statistik jadwal. Pengaturan berpindah ke ikon roda gigi. Hapus otomatis kredensial layanan yang dihentikan tanpa mengubah preferensi jadwal.
- Pulihkan pengingat yang masih berlaku setelah migrasi. Uji pembukaan notifikasi lama, termasuk ketika tugas sudah tidak tersedia.

## 7. Tahap lanjutan

Setelah jadwal satu kali stabil, tambahkan tampilan minggu dengan tanggal terpilih yang sama, pengulangan harian/mingguan/bulanan, dan tunda pengingat. Saat mengedit atau menghapus jadwal berulang, pilih **Kejadian ini** atau **Seluruh rangkaian**. Menyelesaikan satu kejadian tidak mengubah kejadian berikutnya. Tunda hanya menggeser notifikasi.

## 8. Skenario penerimaan sebelum mengganti alur lama

- [ ] Instalasi baru tanpa internet dapat membuat tugas tanpa tanggal dan menjadwalkannya dari Tugas.
- [ ] Dari Kalender, tambah kegiatan pada hari esok. Simpan dan kembali ke tanggal yang sama. Buka ulang aplikasi dan pastikan tanggal tetap benar.
- [x] Buat rapat 09.00–10.00. Rentang mulai 09.30 memicu peringatan, sedangkan mulai 10.00 tidak.
- [ ] Pindahkan sesi tugas dari Kamis ke Jumat pagi. Tenggat Jumat pukul 17.00 tetap sama. Pengingat Kamis tidak berbunyi.
- [ ] Buka hasil pencarian dengan keyboard aktif, edit, kembali, hapus dan urungkan. Periksa pencarian, ID, subtugas dan pengingat.
- [x] Tolak izin notifikasi dan simpan. Aktifkan kembali izin tanpa menggandakan tugas atau pengingat.
- [x] Simulasikan kegagalan simpan dan migrasi. Pastikan data lama utuh serta tidak ada pemberitahuan sukses palsu.
- [x] Buka notifikasi untuk tugas yang telah dihapus. Aplikasi memberi penjelasan dan menyediakan jalur kembali yang valid.


### Cakupan verifikasi 27 Desember

Lihat [bukti emulator](bukti-jadwal/README.md). Kasus bentrok diperiksa melalui tes interval serta dialog Compose. Uji tautan menggunakan intent Android. Kotak yang masih kosong memerlukan pengujian menyeluruh dalam satu alur, termasuk instalasi baru, pembukaan ulang kegiatan esok, pemindahan sesi lintas hari serta kombinasi edit, Urungkan dan pengingat.

## 9. Activity

Buka tab Activity, lalu pilih Hari, Minggu, Bulan atau Semua. Panah menggeser periode dan tanggal di tengah membuka pemilih tanggal. Awal minggu mengikuti Pengaturan. Ketuk status untuk menyaring daftar dan ketuk jadwal untuk melihat detail.

- Ketuk Coming Up untuk melihat jadwal aktif dari semua tanggal, meski jumlahnya nol pada periode terpilih. Grafik dan periode sementara beralih ke Semua. Daftar dimulai dari hari ini dan tanggal terdekat berikutnya, lalu jadwal yang lewat tanpa keputusan. Ketuk Coming Up lagi atau Tampilkan semua untuk kembali ke periode sebelumnya.
- Completed berarti pengguna menandai tugas atau kegiatan selesai. Buka kembali untuk mengaktifkannya lagi.
- Cancelled berarti pengguna mengonfirmasi Batalkan jadwal. Aktifkan kembali untuk mengembalikannya.

Setiap item dihitung sekali berdasarkan tanggal mulai lokal atau rencana sepanjang hari. Gunakan tanggal tenggat bila tugas tidak memiliki rencana. Tugas tanpa tanggal dan item yang dihapus tidak dihitung. Grafik menggambarkan status sekarang dalam periode jadwal terpilih. Persentase terlaksana adalah Completed dibagi semua jadwal termasuk Cancelled. Urungkan penghapusan mengembalikan item ke statistik.
