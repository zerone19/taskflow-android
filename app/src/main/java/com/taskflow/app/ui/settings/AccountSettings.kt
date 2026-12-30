package com.taskflow.app.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.taskflow.app.data.model.AccountIds
import com.taskflow.app.data.model.LocalAccount
import com.taskflow.app.ui.planner.Panel
import com.taskflow.app.ui.planner.Section
import com.taskflow.app.ui.planner.planColorChoices

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AccountSettingsPanel(
    account: LocalAccount,
    onUpdateProfile: (displayName: String, role: String, avatarColorHex: Long) -> Unit,
    onCopied: (String) -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val avatarColor = Color(account.avatarColorHex)
    var editing by remember { mutableStateOf(false) }

    if (editing) {
        var name by remember(account.displayName) { mutableStateOf(account.displayName) }
        var role by remember(account.role) { mutableStateOf(account.role) }
        var selectedColor by remember(account.avatarColorHex) { mutableLongStateOf(account.avatarColorHex) }

        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text("Ubah profil lokal") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nama tampilan") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = role,
                        onValueChange = { role = it },
                        label = { Text("Peran (opsional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Warna avatar", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        planColorChoices.forEach { (label, hex) ->
                            val active = selectedColor == hex
                            Box(
                                Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .then(
                                        if (active) Modifier.border(3.dp, colors.onSurface, CircleShape)
                                        else Modifier
                                    )
                                    .clickable { selectedColor = hex }
                                    .semantics { contentDescription = "Warna avatar $label" },
                                contentAlignment = Alignment.Center
                            ) {
                                if (active) {
                                    Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                    Text(
                        "ID Akun ${AccountIds.formatSpaced(account.accountId)} bersifat tetap di perangkat ini.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank(),
                    onClick = {
                        onUpdateProfile(name.trim(), role.trim(), selectedColor)
                        editing = false
                    }
                ) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { editing = false }) { Text("Batal") }
            }
        )
    }

    Panel {
        Section(Icons.Default.Person, "Akun lokal")
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                Modifier.size(48.dp).background(avatarColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    account.initials,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(account.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                if (account.role.isNotBlank()) {
                    Text(account.role, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                }
                Text(
                    "ID · ${AccountIds.formatSpaced(account.accountId)}",
                    style = MaterialTheme.typography.labelLarge,
                    fontFamily = FontFamily.Monospace,
                    color = colors.primary
                )
            }
        }
        Text(
            "Bagikan ID 8 digit ini agar kamu dapat diundang ke Collaboration Plan dan Room Plan.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            FilledTonalButton(onClick = {
                val clipboard = context.getSystemService(ClipboardManager::class.java)
                clipboard?.setPrimaryClip(ClipData.newPlainText("ID Akun TaskFlow", account.accountId))
                onCopied("ID akun ${account.accountId} disalin.")
            }) {
                Icon(Icons.Default.ContentCopy, null, Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Salin ID")
            }
            OutlinedButton(onClick = { editing = true }) {
                Icon(Icons.Default.Edit, null, Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Ubah profil")
            }
        }
    }
}
