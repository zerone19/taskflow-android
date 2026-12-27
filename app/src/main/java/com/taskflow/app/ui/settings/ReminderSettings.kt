package com.taskflow.app.ui.settings

import android.app.ActivityManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.core.net.toUri
import com.taskflow.app.ui.planner.Section
import com.taskflow.app.ui.planner.Panel
import com.taskflow.app.worker.*

internal fun Context.openSystemPage(intent: Intent) {
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:$packageName".toUri()))
    }
}

internal fun Context.notificationPage(channel: Boolean = false) {
    val intent = when {
        Build.VERSION.SDK_INT < 26 -> Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:$packageName".toUri())
        channel -> Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            .putExtra(Settings.EXTRA_CHANNEL_ID, ReminderWorker.CHANNEL_ID)
        else -> Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
    }
    openSystemPage(intent)
}

internal val ReminderAccess.label get() = when (this) {
    ReminderAccess.APP_BLOCKED -> "Izin notifikasi belum aktif"
    ReminderAccess.CHANNEL_BLOCKED -> "Kanal pengingat dinonaktifkan"
    ReminderAccess.READY -> "Notifikasi diizinkan"
}

@Composable
internal fun ReminderSettings(
    access: ReminderAccess, refresh: Int, request: () -> Unit,
    sync: ((String) -> Unit) -> Unit, refreshAccess: () -> Unit
) {
    val context = LocalContext.current
    var testResult by remember(access) { mutableStateOf<String?>(null) }
    var syncResult by remember(access) { mutableStateOf<String?>(null) }
    var syncing by remember { mutableStateOf(false) }
    val announcement = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
    val exact = remember(refresh) { ReminderAlarms.available(context) }
    val restricted = remember(refresh) {
        Build.VERSION.SDK_INT >= 28 && context.getSystemService(ActivityManager::class.java).isBackgroundRestricted
    }
    val optimized = remember(refresh) {
        !context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName)
    }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Panel {
            Section(Icons.Default.Notifications, "Notifikasi")
            Text(access.label)
            if (access == ReminderAccess.APP_BLOCKED) {
                Text("Izinkan TaskFlow menampilkan pengingat tugas dan kegiatan. Jadwal tetap tersimpan jika izin ditolak.",
                    style = MaterialTheme.typography.bodyMedium)
                Button(request) { Text("Aktifkan notifikasi") }
                TextButton({ context.notificationPage() }) { Text("Buka pengaturan Android") }
            } else {
                if (access == ReminderAccess.READY) {
                    Button({
                        val sent = ReminderNotifications.test(context)
                        testResult = if (sent) "Notifikasi uji dikirim. Periksa panel notifikasi."
                            else "Notifikasi diblokir. Periksa izin dan kanal pengingat."
                        if (!sent) refreshAccess()
                    }) { Text("Tes notifikasi") }
                    testResult?.let { Text(it, announcement, style = MaterialTheme.typography.bodyMedium) }
                }
                TextButton({ context.notificationPage(channel = true) }) { Text("Atur kanal dan suara") }
            }
        }
        Panel {
            Section(Icons.Default.Alarm, "Alarm presisi")
            Text(if (exact) "Akses tersedia" else "Mode standar")
            Text(if (exact) "TaskFlow dapat memasang alarm sesuai jam pengingat."
                else "Jika notifikasi aktif, Android bisa menunda pengiriman dalam mode standar. Izinkan alarm presisi jika waktu pengingat penting.",
                style = MaterialTheme.typography.bodyMedium)
            if (Build.VERSION.SDK_INT >= 31) {
                TextButton({
                    context.openSystemPage(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                        "package:${context.packageName}".toUri()))
                }) { Text("Atur alarm dan pengingat") }
            }
        }
        Panel {
            Section(Icons.Default.BatteryFull, "Aktivitas latar belakang")
            if (Build.VERSION.SDK_INT >= 28) Text(if (restricted) "Dibatasi Android" else "Tidak dibatasi")
            Text(if (optimized) "Optimasi baterai aktif" else "Dikecualikan dari optimasi baterai",
                style = MaterialTheme.typography.bodyMedium)
            TextButton({ context.openSystemPage(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                "package:${context.packageName}".toUri())) }) { Text("Buka info aplikasi") }
        }
        syncResult?.let { Text(it, announcement, style = MaterialTheme.typography.bodyMedium) }
        OutlinedButton({
            syncing = true
            sync { message ->
                syncing = false
                syncResult = message
            }
        }, Modifier.fillMaxWidth(), enabled = !syncing && access == ReminderAccess.READY) {
            Text(if (syncing) "Menyinkronkan…" else "Sinkronkan pengingat mendatang")
        }
    }
}
