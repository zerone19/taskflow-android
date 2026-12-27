package com.taskflow.app.ui.settings

import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.rememberCoroutineScope
import com.taskflow.app.data.model.AppTheme
import kotlinx.coroutines.launch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.taskflow.app.BuildConfig
import com.taskflow.app.R
import com.taskflow.app.data.local.ThemePreferences
import com.taskflow.app.ui.theme.MarginMobile
import com.taskflow.app.ui.theme.SpaceLG
import com.taskflow.app.ui.theme.SpaceMD
import com.taskflow.app.ui.theme.SpaceSM
import com.taskflow.app.ui.theme.SpaceXS

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width

/**
 * SettingScreen — tab SETTING untuk aplikasi TaskFlow.
 *
 * Komponen:
 * - Tema aplikasi (DataStore)
 * - About Me: nama app, version, deskripsi
 * - Contact Developer: email / GitHub / Telegram
 */
@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun SettingScreen(
    themePreferences: ThemePreferences,
    modifier: Modifier = Modifier
) {
    val theme by themePreferences.theme.collectAsState(initial = AppTheme.SYSTEM)
    val scope = rememberCoroutineScope()
    // Data About Me — konten statis (bisa diubah Master)
    val aboutMe = stringResource(R.string.about_me)
    val appVersion = BuildConfig.VERSION_NAME
    val appVersionCode = BuildConfig.VERSION_CODE
    val supportEmail = stringResource(R.string.support_email)
    val githubUrl = stringResource(R.string.github_url)
    val telegramUrl = stringResource(R.string.telegram_url)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            SettingTopAppBar(
                title = stringResource(R.string.setting)
            ) {
                // Go back
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(MarginMobile)
                .verticalScroll(rememberScrollState())
        ) {
            // --- About Me ---
            SettingSection(
                title = stringResource(R.string.about_me_title),
                icon = Icons.Filled.SystemUpdate
            ) {
                SettingInfoRow(
                    label = stringResource(R.string.app_name),
                    value = stringResource(R.string.app_name)
                )
                SettingInfoRow(
                    label = stringResource(R.string.version),
                    value = "$appVersion ($appVersionCode)"
                )
                SettingInfoRow(
                    label = stringResource(R.string.description),
                    value = aboutMe
                )
            }

            Spacer(modifier = Modifier.height(SpaceLG))

            // --- Notification Custom (proyeksi dari TASK Timer) ---
            SettingSection(
                title = stringResource(R.string.notification_custom),
                icon = Icons.Filled.Star
            ) {
                SettingInfoRow(
                    label = stringResource(R.string.notification_preference),
                    value = stringResource(R.string.notification_hint)
                )
                SettingInfoRow(
                    label = stringResource(R.string.permissions),
                    value = stringResource(R.string.post_notifications)
                )
            }

            Spacer(modifier = Modifier.height(SpaceLG))

            ThemePicker(theme) { choice ->
                scope.launch { themePreferences.setTheme(choice) }
            }

            Spacer(modifier = Modifier.height(SpaceLG))

            // --- Contact Developer ---
            SettingSection(
                title = stringResource(R.string.contact_developer),
                icon = Icons.Filled.Email
            ) {
                ContactRow(
                    icon = Icons.Filled.Email,
                    iconName = stringResource(R.string.email),
                    label = stringResource(R.string.email),
                    url = supportEmail
                )
                ContactRow(
                    icon = Icons.Filled.Email,
                    label = stringResource(R.string.github),
                    url = githubUrl,
                    iconName = stringResource(R.string.github)
                )
                ContactRow(
                    icon = Icons.Filled.Email,
                    iconName = stringResource(R.string.telegram),
                    label = stringResource(R.string.telegram),
                    url = telegramUrl
                )
            }

            Spacer(modifier = Modifier.height(SpaceLG))

            // --- Footer ---
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(SpaceMD)
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(SpaceSM))
                    Text(
                        text = stringResource(R.string.version) + ": " + appVersion,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(R.string.copyright),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/**
 * TopAppBar custom untuk SettingScreen.
 */
@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun SettingTopAppBar(
    title: String,
    onBack: () -> Unit
) {
    androidx.compose.material3.TopAppBar(
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = androidx.compose.material.icons.Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back)
                )
            }
        },
        colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    )
}

/**
 * CardSection — card kumpulan item setting.
 */
@Composable
private fun SettingSection(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(SpaceMD),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(SpaceSM)
                )
                Spacer(modifier = Modifier.width(SpaceSM))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(SpaceMD))
            content()
        }
    }
}

/**
 * Row informasi (label + value).
 */
@Composable
private fun SettingInfoRow(
    label: String,
    value: String
) {
    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(SpaceXS))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/**
 * Row kontak (icon + teks + aksi).
 */
@Composable
private fun ContactRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconName: String,
    label: String,
    url: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(SpaceSM))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.weight(1f))
        // Placeholder: tidak ada URL eksplisit — hanya contoh label
        Text(
            text = stringResource(R.string.contact_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        IconButton(
            onClick = {
                // Placeholder: kontak belum diimplementasikan
            }
        ) {
            Icon(
                imageVector = Icons.Filled.Clear,
                contentDescription = stringResource(R.string.contact_clear),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
