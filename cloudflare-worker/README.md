# TaskFlow Room API — Cloudflare Workers + D1

Backend ringan tanpa dependensi npm eksternal untuk menyinkronkan **Collaboration Room Plan**, **Invite ID 8 digit**, dan **pesan Room Plan** TaskFlow menggunakan Cloudflare Workers dan D1 (SQLite Edge).

## Langkah Deploy

1. **Login ke Cloudflare:**
   ```bash
   npx wrangler login
   ```
2. **Buat database D1 baru:**
   ```bash
   npx wrangler d1 create taskflow-rooms
   ```
   Salin konfigurasi ke `wrangler.local.toml` (sudah di-ignore Git), lalu isi `database_id` asli di sana. Jangan commit `database_id` ke `wrangler.toml`.
3. **Jalankan migrasi skema SQL:**
   ```bash
   npx wrangler d1 execute taskflow-rooms --remote --file=./schema.sql -c wrangler.local.toml
   ```
4. **Deploy Worker:**
   ```bash
   npx wrangler deploy -c wrangler.local.toml
   ```
   Salin URL HTTPS Worker yang muncul (contoh: `https://taskflow-room-api.<subdomain>.workers.dev`).

## Menghubungkan ke Aplikasi TaskFlow

URL server **tidak ditampilkan di UI Pengaturan** dan **tidak di-commit ke repositori**.
- **Build lokal:** tambahkan baris di `local.properties` (sudah di-ignore Git):
  ```properties
  cloudflare.room.url=https://taskflow-room-api.<subdomain>.workers.dev
  ```
- **Build rilis CI:** simpan URL di GitHub Actions Secret `CLOUDFLARE_ROOM_API_URL`. Workflow akan menyuntikkannya ke `local.properties` sementara saat build dan menghapusnya setelah selesai.

## Keamanan Ringkas

- Setiap perangkat otomatis membuat **ID akun 8 digit** dan **token rahasia acak** (`X-Account-Token`, 32 byte acak). Server hanya menyimpan hash SHA-256 token tersebut untuk mencegah pemalsuan ID pengirim.
- Hanya anggota yang terdaftar di `room_members` yang dapat membaca pesan, mengirim pesan, atau mengundang anggota lain.
- Semua query D1 memakai parameter `.bind(...)`, batas body 64 KB, dan panjang pesan maksimal 2.000 karakter.
