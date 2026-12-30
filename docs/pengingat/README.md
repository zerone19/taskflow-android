# Pengingat TaskFlow

Buka **Pengaturan → Izin & pengingat**. Tugas tetap dapat disimpan saat notifikasi dimatikan.

1. Ketuk **Aktifkan notifikasi** jika izin belum diberikan. Jika Android tidak menampilkan permintaan, buka pengaturan Android dari layar yang sama.
2. Gunakan **Atur kanal dan suara** jika kanal Pengingat TaskFlow diblokir atau senyap. Ketuk **Tes notifikasi** dan periksa panel notifikasi. Tes tidak mengubah jadwal.
3. Pada Android 12 atau lebih baru, buka **Atur alarm dan pengingat** bila pengiriman pada jam tertentu penting. Akses ini opsional. Mode standar memakai alarm yang boleh berjalan saat perangkat siaga. Android masih dapat mengelompokkan alarm dan menunda pengiriman.
4. Jika pengingat terlambat, tinjau status aktivitas latar belakang dan optimasi baterai melalui **Buka info aplikasi**. TaskFlow tidak meminta pengecualian baterai otomatis.
5. **Sinkronkan pengingat mendatang** menjadwalkan ulang pengingat aktif dengan waktu yang belum lewat. Tombol ini tidak mengirim ulang pengingat lama.

Atur **Pengingat awal** di Pengaturan untuk jadwal baru. Nilai awalnya **Mati**. Pilihan ini terpisah dari izin Android. Untuk kegiatan sepanjang hari tanpa jam, gunakan waktu khusus di formulir.

## Perilaku pengiriman

- Saat menyimpan pengingat aktif dengan izin notifikasi, TaskFlow menunggu penjadwalan sebelum menutup formulir. AlarmManager memakai alarm presisi jika diizinkan dan alarm standar jika tidak. WorkManager menjadi cadangan per ID dengan waktu pemicu yang sama. Kedua jalur memeriksa ulang data di Room sebelum mengirim dan berbagi pengunci dalam proses aplikasi.
- Perubahan waktu, pembatalan, penyelesaian dan penghapusan membuat pemicu lama tidak berlaku. Ketukan notifikasi membuka detail item terkait.
- Android dapat menunda pekerjaan saat perangkat menghemat daya. Mode Jangan Ganggu dan pengaturan suara kanal dapat membisukan notifikasi. Status di aplikasi menyatakan izin yang terdeteksi dan tidak memastikan pengguna melihat atau mendengar notifikasi.
- Setelah perangkat selesai menyala, paket diperbarui atau izin alarm presisi diberikan, penerima sistem meminta pemulihan jadwal mendatang. Setelah pengguna menghentikan paksa aplikasi, buka kembali TaskFlow untuk menyinkronkan pengingat.

Lihat [penjadwalan alarm Android](https://developer.android.com/develop/background-work/services/alarms), [izin notifikasi](https://developer.android.com/develop/ui/compose/notifications/notification-permission) dan [kanal notifikasi](https://developer.android.com/develop/ui/compose/notifications/channels).

## Tampilan pada emulator Android API 37

| Izin mati | Mode standar | Alarm presisi |
|---|---|---|
| ![Izin mati](denied.png) | ![Mode standar](ready.png) | ![Alarm presisi](exact.png) |

## Pengujian

Gunakan emulator sementara dengan data uji. Kelas instrumentasi di paket `com.taskflow.app.worker` menggunakan argumen berikut.

| Kelas | Kondisi | Argumen |
|---|---|---|
| ReminderAccessTest | Izin notifikasi mati | `-e accessState denied` |
| BlockedChannelTest | Izin aktif, kanal belum dibuat. Tes ini membuat kanal yang diblokir. | `-e accessState blocked` |
| ReminderAccessTest | Izin dan kanal aktif, alarm presisi mati atau aktif | `-e accessState ready` atau `-e accessState exact` |
| ReminderDeliveryTest | Mode standar dengan izin aktif | `-e testDelivery true` |
| ReminderDeliveryTest | Mode presisi, izin aktif. Tes menjalankan worker pemulihan, lalu membatalkan cadangan untuk item uji. | `-e accessState exact` |

Gunakan instalasi bersih setelah uji kanal diblokir. Tes pemulihan memanggil worker langsung. Uji reboot dan pembaruan APK bertanda tangan pada perangkat fisik masih diperlukan.

### Memeriksa alarm tanpa proses aplikasi

Gunakan hanya emulator sementara. `BackgroundProbeTest` dengan argumen `-e backgroundProbe true` menyimpan satu tugas uji dengan pengingat 35 detik mendatang dan membatalkan cadangan WorkManager untuk ID tersebut. Tugas sengaja ditinggal agar alarm masih punya data setelah instrumentasi berakhir. Hapus data uji dengan membuang emulator sementara setelah pemeriksaan.

1. Berikan izin notifikasi. Uji terpisah dengan akses alarm presisi mati dan aktif.
2. Jalankan tes, tunggu instrumentasi selesai dan pastikan proses aplikasi tidak ada dengan `adb shell pidof com.taskflow.app`. Jangan gunakan Hentikan paksa.
3. Periksa pemicu ReminderAlarmReceiver di `adb shell dumpsys alarm`. Simulasikan perangkat tanpa pengisi daya dengan `adb shell dumpsys battery unplug`, matikan layar dan jalankan `adb shell dumpsys deviceidle force-idle`.
4. Tunggu sampai melewati waktu target dan rentang pengiriman sistem. Sebelum membuka layar, periksa status IDLE, catatan mulai proses penerima di logcat serta ID notifikasi di `adb shell dumpsys notification`.
5. Pulihkan dengan `adb shell dumpsys deviceidle unforce` dan `adb shell dumpsys battery reset`.
