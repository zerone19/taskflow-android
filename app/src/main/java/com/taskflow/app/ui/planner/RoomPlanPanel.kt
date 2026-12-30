package com.taskflow.app.ui.planner

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.taskflow.app.data.model.AccountIds
import com.taskflow.app.data.model.LocalAccount
import com.taskflow.app.data.model.Plan
import com.taskflow.app.data.model.RoomMessage
import com.taskflow.app.data.model.RoomMessageKind

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RoomPlanPanel(
    plan: Plan,
    roomCode: String,
    account: LocalAccount,
    online: Boolean,
    transportStatus: String,
    messages: List<RoomMessage>,
    onCopyInviteId: (String) -> Unit,
    onInviteById: (accountId: String, name: String) -> Unit,
    onSendMessage: (String) -> Unit,
    syncing: Boolean = false,
    onSyncNow: () -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    var showInviteDialog by remember { mutableStateOf(false) }
    var draftMessage by remember(plan.id) { mutableStateOf("") }

    if (showInviteDialog) {
        var inviteIdInput by remember { mutableStateOf("") }
        var memberName by remember { mutableStateOf("") }
        var inviteError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showInviteDialog = false },
            title = { Text("Undang anggota via ID") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Masukkan ID akun lokal 8 digit milik rekan yang ingin ditambahkan ke ${plan.name}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = inviteIdInput,
                        onValueChange = {
                            inviteIdInput = AccountIds.normalizeDigits(it)
                            inviteError = null
                        },
                        label = { Text("ID Akun (8 digit)") },
                        placeholder = { Text("12345678") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = memberName,
                        onValueChange = { memberName = it },
                        label = { Text("Nama anggota (opsional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    inviteError?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = colors.error)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val cleanId = inviteIdInput.trim()
                    if (!AccountIds.isValid(cleanId)) {
                        inviteError = "ID akun harus terdiri dari tepat 8 digit angka."
                    } else {
                        onInviteById(cleanId, memberName.trim())
                        showInviteDialog = false
                    }
                }) { Text("Undang") }
            },
            dismissButton = {
                TextButton(onClick = { showInviteDialog = false }) { Text("Batal") }
            }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Panel {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Section(Icons.Default.Forum, "Room Plan", Modifier.weight(1f))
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

            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Invite ID Room", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    Text(
                        AccountIds.formatSpaced(roomCode),
                        style = MaterialTheme.typography.titleLarge,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = colors.primary
                    )
                }
                FilledTonalButton(onClick = { onCopyInviteId(roomCode) }) {
                    Icon(Icons.Default.ContentCopy, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Salin Invite ID")
                }
            }

            Text(
                transportStatus,
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Button(onClick = { showInviteDialog = true }) {
                    Icon(Icons.Default.PersonAdd, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("+ Undang via ID")
                }
                if (online) {
                    OutlinedButton(enabled = !syncing, onClick = onSyncNow) {
                        Icon(Icons.Default.Sync, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (syncing) "Menyinkronkan…" else "Sinkronkan")
                    }
                }
            }
        }

        Panel {
            if (messages.isEmpty()) {
                EmptyPlanner(
                    Icons.Default.Forum,
                    "Room Plan belum ada pesan",
                    "Mulai diskusi tim atau undang rekan dengan ID akun 8 digit."
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    messages.forEach { message ->
                        if (message.kind == RoomMessageKind.SYSTEM) {
                            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                Text(
                                    message.body,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(colors.surfaceContainerHigh)
                                        .padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        } else {
                            val isOwn = message.senderAccountId == account.accountId
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = if (isOwn) Arrangement.End else Arrangement.Start
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(
                                        topStart = 14.dp,
                                        topEnd = 14.dp,
                                        bottomStart = if (isOwn) 14.dp else 4.dp,
                                        bottomEnd = if (isOwn) 4.dp else 14.dp
                                    ),
                                    color = if (isOwn) colors.primaryContainer else colors.surfaceContainerHigh,
                                    modifier = Modifier.widthIn(max = 280.dp)
                                ) {
                                    Column(
                                        Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        val ink = if (isOwn) colors.onPrimaryContainer else colors.onSurface
                                        Text(
                                            "${message.senderName} · #${message.senderAccountId}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ink.copy(alpha = 0.8f),
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(message.body, style = MaterialTheme.typography.bodyMedium, color = ink)
                                        Text(
                                            "${message.createdAt.clock()} · ${message.syncState.label}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ink.copy(alpha = 0.7f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider()
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val sendDraft = {
                    val text = draftMessage.trim()
                    if (text.isNotEmpty()) {
                        onSendMessage(text)
                        draftMessage = ""
                    }
                }
                OutlinedTextField(
                    value = draftMessage,
                    onValueChange = { draftMessage = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Tulis pesan ke Room Plan…") },
                    singleLine = false,
                    maxLines = 3,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { sendDraft() })
                )
                FilledIconButton(
                    enabled = draftMessage.isNotBlank(),
                    onClick = sendDraft
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, "Kirim pesan")
                }
            }
        }
    }
}
