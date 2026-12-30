# Penyimpanan jadwal · Room 11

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

## Migrasi 8 ke 9 · Plan & Section

- Buat tabel `plans` (`id`, `name`, `description`, `kind` [`PERSONAL`/`COLLABORATION`], `icon`, `colorHex`, `startDay`, `targetDay`, `notes`, `status` [`ACTIVE`/`PAUSED`/`COMPLETED`/`ARCHIVED`], `members` dipisahkan baris baru, `createdAt`, `updatedAt`).
- Buat tabel `plan_sections` (`id`, `planId`, `name`, `position`) dengan `FOREIGN KEY(planId) REFERENCES plans(id) ON DELETE CASCADE` dan indeks `index_plan_sections_planId`.
- Tambah kolom nullable pada `tasks`: `planId INTEGER`, `sectionId INTEGER`, `assignee TEXT`, beserta indeks `index_tasks_planId`. Tugas lama tetap valid tanpa Plan.
- Penghapusan Plan dijalankan dalam transaksi `deletePlanDetachingTasks`: lepaskan `planId`, `sectionId`, dan `assignee` pada `tasks` sebelum menghapus baris `plans`, sehingga seluruh tugas/kegiatan tetap tersimpan sebagai item mandiri. Penghapusan bagian (`deleteSectionDetachingTasks`) hanya mengosongkan `sectionId` tanpa menghapus item dari Plan.

## Migrasi 9 ke 10 · Local Account & Room Plan

- Tambah kolom nullable pada `plans`: `roomCode TEXT` (Invite ID 8 digit) dan `ownerAccountId TEXT` (ID akun pembuat Room).
- Buat tabel `room_messages` (`id`, `planId`, `senderAccountId`, `senderName`, `body`, `kind` [`CHAT`/`SYSTEM`], `syncState` [`LOCAL_ONLY`/`PENDING_SYNC`/`SYNCED`], `createdAt`) dengan `FOREIGN KEY(planId) REFERENCES plans(id) ON DELETE CASCADE` dan indeks `index_room_messages_planId`.
- Identitas akun lokal (ID 8 digit acak via `SecureRandom`, nama tampilan, peran, warna avatar) disimpan terpisah di DataStore `local_account_prefs`.
- Komunikasi Room Plan memakai abstraksi `RoomSyncTransport` (`LocalRoomSyncTransport` sebagai implementasi offline-first saat ini) agar backend Supabase/Firebase dapat disambungkan kemudian tanpa mengubah UI.

## Migrasi 10 ke 11 · Jenis Pengingat

- Tambah kolom `tasks.reminderType TEXT NOT NULL DEFAULT 'NOTIFICATION'` dengan nilai `NOTIFICATION` (**Notifikasi biasa**) atau `LOUD_ALARM` (**Alarm keras**).
- Seluruh tugas dan kegiatan lama otomatis memakai `NOTIFICATION` tanpa mengubah waktu pengingat maupun flag `reminderSent`.
- Nilai string tak dikenal saat pemetaan domain jatuh kembali secara aman ke `NOTIFICATION`.
- Berkas `.taskflow` mengekspor `reminderType` secara opsional agar tetap kompatibel dengan berkas versi lama.
