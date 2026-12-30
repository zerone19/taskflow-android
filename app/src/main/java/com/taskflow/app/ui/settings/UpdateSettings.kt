package com.taskflow.app.ui.settings

import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.taskflow.app.data.update.AppUpdateChecker
import com.taskflow.app.data.update.UpdateCheckState
import com.taskflow.app.ui.planner.Panel
import com.taskflow.app.ui.planner.Section

@Composable
internal fun rememberIsOnline(override: Boolean? = null): Boolean {
    if (override != null) return override
    val context = LocalContext.current
    var online by remember { mutableStateOf(AppUpdateChecker.isOnline(context)) }
    DisposableEffect(context) {
        val manager = context.getSystemService(ConnectivityManager::class.java)
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                online = AppUpdateChecker.isOnline(context)
            }

            override fun onLost(network: Network) {
                online = AppUpdateChecker.isOnline(context)
            }

            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                online = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                    networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            }
        }
        runCatching { manager?.registerDefaultNetworkCallback(callback) }
        onDispose {
            runCatching { manager?.unregisterNetworkCallback(callback) }
        }
    }
    return online
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun UpdateSettingsPanel(
    currentVersion: String,
    online: Boolean,
    state: UpdateCheckState,
    onCheckNow: () -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    fun openUrl(url: String) {
        if (!AppUpdateChecker.isTrustedReleaseUrl(url)) return
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri())) }
    }

    Panel {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Section(Icons.Default.SystemUpdate, "Pembaruan aplikasi", Modifier.weight(1f))
            Row(
                Modifier
                    .clip(CircleShape)
                    .background(if (online) colors.primaryContainer else colors.surfaceVariant)
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    Modifier
                        .size(7.dp)
                        .background(if (online) colors.primary else colors.onSurfaceVariant, CircleShape)
                )
                Text(
                    if (online) "Online" else "Offline",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (online) colors.onPrimaryContainer else colors.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Text(
            "Versi terpasang · v${AppUpdateChecker.normalizeVersion(currentVersion)}",
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant
        )

        if (!online) {
            Text(
                "Perangkat sedang offline. Notifikasi pembaruan akan aktif otomatis saat terhubung ke internet.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
            OutlinedButton(
                onClick = onCheckNow,
                enabled = false,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Periksa pembaruan (butuh koneksi)")
            }
        } else {
            when (state) {
                is UpdateCheckState.UpdateAvailable -> {
                    val release = state.release
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = colors.primaryContainer
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Default.NewReleases,
                                    contentDescription = null,
                                    tint = colors.onPrimaryContainer
                                )
                                Text(
                                    "Pembaruan tersedia · v${release.versionName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.onPrimaryContainer,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (release.notes.isNotBlank()) {
                                Text(
                                    release.notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onPrimaryContainer,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Button(onClick = { openUrl(release.apkUrl ?: release.releaseUrl) }) {
                                    Icon(Icons.Default.Download, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (release.apkUrl != null) "Unduh APK" else "Buka rilis")
                                }
                                TextButton(onClick = { openUrl(release.releaseUrl) }) {
                                    Text("Catatan rilis", color = colors.onPrimaryContainer)
                                }
                            }
                        }
                    }
                    TextButton(onClick = onCheckNow) {
                        Text("Periksa lagi")
                    }
                }

                UpdateCheckState.Checking -> {
                    LinearProgressIndicator(Modifier.fillMaxWidth().clip(CircleShape))
                    Text(
                        "Memeriksa pembaruan terbaru…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                }

                is UpdateCheckState.UpToDate -> {
                    Text(
                        "TaskFlow sudah menggunakan versi terbaru.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.primary
                    )
                    OutlinedButton(onClick = onCheckNow, modifier = Modifier.fillMaxWidth()) {
                        Text("Periksa pembaruan")
                    }
                }

                is UpdateCheckState.Error -> {
                    Text(
                        state.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.error
                    )
                    OutlinedButton(onClick = onCheckNow, modifier = Modifier.fillMaxWidth()) {
                        Text("Coba lagi")
                    }
                }

                UpdateCheckState.Idle, UpdateCheckState.Offline -> {
                    OutlinedButton(onClick = onCheckNow, modifier = Modifier.fillMaxWidth()) {
                        Text("Periksa pembaruan")
                    }
                }
            }
        }
    }
}
