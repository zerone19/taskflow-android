# Penyimpanan jadwal · Room 8

Satu baris tasks mewakili satu tugas atau kegiatan. Sesi tugas melekat pada ID yang sama. subtasks.taskId tetap mengacu ke tasks.id dengan ON DELETE CASCADE. Hapus menyimpan snapshot induk dan anak untuk pemulihan transaksi.

## Pemetaan dari versi 6

| Kolom | Arti dan migrasi |
|---|---|
| id, title, description, priority, completed, createdAt, updatedAt, tags | Pertahankan seluruh nilai. Prioritas LOW, MEDIUM, HIGH. Tag dipisahkan koma. |
| isEvent | INTEGER 0 untuk semua tugas lama, 1 untuk kegiatan baru. |
| planDay | TEXT yyyy-MM-dd lokal untuk rencana sepanjang hari. Awalnya null. |
| startAt, endAt | INTEGER milidetik epoch, keduanya null atau akhir sesudah awal. Tidak diisi dari tenggat. |
| dueDate, dueDay | Pertahankan epoch lama. Salin tanggal sesuai tampilan lokal lama ke dueDay. Jika dueDay terisi, tanggal ini menentukan status tanpa jam. Tenggat baru berjam hanya mengisi dueDate. |
| reminderAt, reminderSent | Salin pemicu lama dari dueDate dan pertahankan flag terkirim. Nilai null mematikan pengingat. Perubahan pemicu mereset flag. |
| expiresAt | Pertahankan sebagai penanda untuk pemberitahuan transisi. Tidak dipakai untuk menghapus. |

Tambahkan kolom dalam transaksi migrasi Room, tanpa membangun ulang tabel atau fallback destruktif. Uji jalur 4, kedua varian 5 dan 6 dengan subtugas. Jika gagal, batalkan transaksi dan tawarkan coba lagi. Rentang berjam mengikuti waktu absolut, tanggal sepanjang hari mengikuti kalender lokal. Hitung ulang agenda setelah perubahan zona.

## Migrasi 7 ke 8

Tambah tasks.cancelled INTEGER NOT NULL DEFAULT 0. Semua data lama, termasuk completed, jadwal dan subtugas, dipertahankan. Status Cancelled hanya berasal dari pembatalan eksplisit. Item yang dibatalkan tidak menghalangi waktu lain dan tidak memicu pengingat. Pengaktifan kembali memulihkan jadwal serta pengingat yang masih relevan.
