package com.taskflow.app.ui.planner

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.taskflow.app.data.model.AccountIds
import com.taskflow.app.data.model.Plan
import com.taskflow.app.data.model.PlanKind
import com.taskflow.app.data.model.PlanStatus
import com.taskflow.app.data.model.Task
import com.taskflow.app.data.plan.PlanBundle
import kotlinx.coroutines.launch

@Composable
internal fun PlanKindBadge(kind: PlanKind, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val bg = if (kind == PlanKind.COLLABORATION) colors.tertiaryContainer else colors.secondaryContainer
    val ink = if (kind == PlanKind.COLLABORATION) colors.onTertiaryContainer else colors.onSecondaryContainer
    Row(
        modifier
            .clip(MaterialTheme.shapes.small)
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            if (kind == PlanKind.COLLABORATION) Icons.Default.Groups else Icons.Default.Person,
            contentDescription = null,
            modifier = Modifier.size(14.dp),
            tint = ink
        )
        Text(kind.label, style = MaterialTheme.typography.labelSmall, color = ink, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun PlanCard(plan: Plan, progress: PlanProgress, onClick: () -> Unit) {
    val accent = planAccentColor(plan.colorHex)
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    Modifier.size(44.dp).background(accent.copy(alpha = 0.16f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(planIconFor(plan.icon), contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        plan.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        PlanKindBadge(plan.kind)
                        if (plan.status != PlanStatus.ACTIVE) {
                            Text(
                                plan.status.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Icon(Icons.Default.ChevronRight, contentDescription = null)
            }

            if (plan.description.isNotBlank()) {
                Text(
                    plan.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                LinearProgressIndicator(
                    progress = { progress.fraction },
                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
                    color = accent,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    val summary = when {
                        progress.countable == 0 && progress.cancelled == 0 -> "Belum ada item"
                        progress.countable == 0 -> "${progress.cancelled} dibatalkan"
                        progress.cancelled > 0 -> "${progress.completed}/${progress.countable} selesai · ${progress.cancelled} batal"
                        else -> "${progress.completed}/${progress.countable} selesai"
                    }
                    Text(summary, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        progress.percent?.let { "$it%" } ?: "—",
                        style = MaterialTheme.typography.labelLarge,
                        color = accent,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            val meta = buildList {
                plan.targetDay?.let { add("Target · ${it.instant("12:00").format("d MMM yyyy")}") }
                if (plan.kind == PlanKind.COLLABORATION) {
                    plan.roomCode?.let { add("Room ID · ${AccountIds.formatSpaced(it)}") }
                    if (plan.members.isNotEmpty()) add("${plan.members.size} anggota")
                }
            }
            if (meta.isNotEmpty()) {
                Text(
                    meta.joinToString("  ·  "),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PlanListScreen(
    plans: List<Plan>,
    tasks: List<Task>,
    onOpenPlan: (Long) -> Unit,
    onImportBundle: (PlanBundle) -> Unit,
    onMessage: (String) -> Unit,
    onJoinRoom: (inviteId: String, roomName: String) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by rememberSaveable { mutableStateOf("") }
    var kindFilter by rememberSaveable { mutableIntStateOf(0) } // 0=Semua, 1=Personal, 2=Kolaborasi
    var statusFilter by rememberSaveable { mutableIntStateOf(0) } // 0=Aktif, 1=Semua, 2=Dijeda, 3=Selesai, 4=Diarsipkan
    var pendingImport by remember { mutableStateOf<PlanBundle?>(null) }
    var showJoinDialog by remember { mutableStateOf(false) }
    var statusMenuOpen by remember { mutableStateOf(false) }

    if (showJoinDialog) {
        var inviteIdInput by remember { mutableStateOf("") }
        var roomNameInput by remember { mutableStateOf("") }
        var joinError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showJoinDialog = false },
            title = { Text("Gabung Room Plan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Masukkan Invite ID 8 digit Room Plan. Jika belum ada di perangkat ini, Room lokal baru akan dibuat dengan kode tersebut.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = inviteIdInput,
                        onValueChange = {
                            inviteIdInput = AccountIds.normalizeDigits(it)
                            joinError = null
                        },
                        label = { Text("Invite ID Room (8 digit)") },
                        placeholder = { Text("12345678") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = roomNameInput,
                        onValueChange = { roomNameInput = it },
                        label = { Text("Nama Room (jika baru)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    joinError?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val clean = inviteIdInput.trim()
                    if (!AccountIds.isValid(clean)) {
                        joinError = "Invite ID harus terdiri dari tepat 8 digit angka."
                    } else {
                        showJoinDialog = false
                        onJoinRoom(clean, roomNameInput.trim())
                    }
                }) { Text("Gabung") }
            },
            dismissButton = {
                TextButton(onClick = { showJoinDialog = false }) { Text("Batal") }
            }
        )
    }

    val importPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            PlanTransfer.readBundleFromUri(context, uri)
                .onSuccess { pendingImport = it }
                .onFailure { onMessage(it.message ?: "Berkas .taskflow tidak dapat dibaca.") }
        }
    }

    pendingImport?.let { bundle ->
        val details = buildString {
            appendLine("Nama: ${bundle.plan.name}")
            appendLine("Jenis: ${bundle.plan.kind.label}")
            appendLine("Bagian: ${bundle.sections.size}")
            appendLine("Item: ${bundle.items.size}")
            if (bundle.plan.members.isNotEmpty()) {
                appendLine("Anggota: ${bundle.plan.members.joinToString(", ")}")
            }
            append("\nSalinan Plan ini akan ditambahkan secara lokal tanpa menimpa Plan yang sudah ada.")
        }
        Confirm(
            title = "Impor Plan?",
            message = details,
            yes = "Impor sekarang",
            no = "Batal",
            dismiss = { pendingImport = null },
            accept = {
                val chosen = bundle
                pendingImport = null
                onImportBundle(chosen)
            }
        )
    }

    val statusLabels = listOf("Aktif", "Semua status", "Dijeda", "Selesai", "Diarsipkan")
    val filtered = remember(plans, query, kindFilter, statusFilter) {
        val needle = query.trim()
        plans.filter { plan ->
            val kindOk = when (kindFilter) {
                1 -> plan.kind == PlanKind.PERSONAL
                2 -> plan.kind == PlanKind.COLLABORATION
                else -> true
            }
            val statusOk = when (statusFilter) {
                0 -> plan.status == PlanStatus.ACTIVE
                2 -> plan.status == PlanStatus.PAUSED
                3 -> plan.status == PlanStatus.COMPLETED
                4 -> plan.status == PlanStatus.ARCHIVED
                else -> true
            }
            val queryOk = needle.isEmpty() ||
                plan.name.contains(needle, ignoreCase = true) ||
                plan.description.contains(needle, ignoreCase = true) ||
                plan.members.any { it.contains(needle, ignoreCase = true) }
            kindOk && statusOk && queryOk
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(top = 12.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = if (query.isEmpty()) null else {
                    { IconButton({ query = "" }) { Icon(Icons.Default.Close, "Hapus pencarian") } }
                },
                label = { Text("Cari plan atau anggota") }
            )
            Spacer(Modifier.height(6.dp))
            Choices(listOf("Semua", "Personal", "Kolaborasi"), kindFilter) { kindFilter = it }
            Spacer(Modifier.height(4.dp))
            Box {
                TextButton(
                    onClick = { statusMenuOpen = true },
                    modifier = Modifier.height(34.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                ) {
                    Text(statusLabels[statusFilter])
                    Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                }
                DropdownMenu(expanded = statusMenuOpen, onDismissRequest = { statusMenuOpen = false }) {
                    statusLabels.forEachIndexed { idx, label ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            onClick = { statusFilter = idx; statusMenuOpen = false }
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { showJoinDialog = true },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Default.GroupAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Gabung Room (ID)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                FilledTonalButton(
                    onClick = { importPicker.launch(arrayOf("*/*")) },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Default.FileOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Impor .taskflow", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                if (plans.isEmpty()) {
                    EmptyPlanner(
                        Icons.Default.Flag,
                        "Belum ada Plan",
                        "Ketuk + untuk membuat Plan baru."
                    )
                } else {
                    EmptyPlanner(
                        Icons.Default.SearchOff,
                        "Tidak ada Plan yang cocok.",
                        "Coba ubah kata kunci, jenis, atau filter status."
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { plan ->
                val progress = remember(plan.id, tasks) { plan.progressFrom(tasks) }
                PlanCard(plan = plan, progress = progress, onClick = { onOpenPlan(plan.id) })
            }
        }
    }
}
