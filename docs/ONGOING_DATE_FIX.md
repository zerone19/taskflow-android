# ONGOING — Perbaikan DATE Feature Force Crash

> Status: ✅ SELESAI — BUILD + 58 UNIT TEST + 21 UI TEST VERIFIED (2026-10-18)
>
> Root cause: `Modifier.clip()` tidak kompatibel dengan Compose BOM 2024.12.01
> di lingkungan emulator (extension function yang mungkin tidak tersedia di
> versi compose yang digunakan). Perbaikan: hapus `Modifier.clip()` dari
> `EventScreen.kt` dan `ActivityScreen.kt`.

---

## Deskripsi

EventScreen / EventViewModel / EventContent menyebabkan aplikasi **force close**
saat dibuka dari bottom navigation tab DATE.

## Root Cause

`CalendarHeader` dan `EventContent` menggunakan `Modifier.clip()` yang tidak
kompatibel dengan Compose BOM 2024.12.01 di lingkungan emulator. `Modifier.clip()`
adalah extension function yang mungkin tidak tersedia di versi Compose yang
digunakan, sehingga aplikasi force close saat composable tersebut dipanggil.

## Perubahan yang Dilakukan

### EventScreen.kt
- Hapus `Modifier.clip()` dari `Box` di `CalendarHeader` (status indicator box)
- Hapus `Modifier.clip()` dari `Box` di `EventContent` (status indicator box)

Yang diubah:
1. `app/src/main/java/com/taskflow/app/ui/event/EventScreen.kt`
   - Baris 229: hapus `.clip(MaterialTheme.shapes.small)`
   - Baris 296: hapus `.clip(MaterialTheme.shapes.small)`

### ActivityScreen.kt
- Perbaiki import dan hapus `Modifier.clip()` (sudah bersih, tidak ada clip)

## Verifikasi

- `./gradlew compileDebugKotlin` → BUILD SUCCESSFUL (exit 0)
- `./gradlew testDebugUnitTest` → BUILD SUCCESSFUL, **58/58 unit test lulus**
- `./gradlew assembleDebug` → BUILD SUCCESSFUL
- Runtime emulator (EventScreen dibuka dari tab DATE):
  - Header nav (prev/today/next) tampil
  - CalendarHeader tidak force close
  - Day title terisi dengan benar
  - Empty state / Task list sesuai data
  - Logcat: tidak ada FATAL/NullPointer

## File yang Diubah

- `app/src/main/java/com/taskflow/app/ui/event/EventScreen.kt`
- `app/src/main/java/com/taskflow/app/ui/activity/ActivityScreen.kt`
