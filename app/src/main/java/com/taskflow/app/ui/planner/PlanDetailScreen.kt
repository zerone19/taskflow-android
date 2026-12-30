package com.taskflow.app.ui.planner

import android.content.ClipData
import android.content.ClipboardManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.taskflow.app.data.model.AccountIds
import com.taskflow.app.data.model.LocalAccount
import com.taskflow.app.data.model.Plan
import com.taskflow.app.data.model.PlanKind
import com.taskflow.app.data.model.PlanSection
import com.taskflow.app.data.model.PlanStatus
import com.taskflow.app.data.model.RoomMessage
import com.taskflow.app.data.model.Task
import com.taskflow.app.data.repository.SubtaskRepository
import kotlinx.coroutines.launch

@Composable
private fun PlanTaskRow(task: Task, now: Long, open: (Task) -> Unit, toggle: (Task) -> Unit) {
    Surface(
        onClick = { open(task) },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 8.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (task.cancelled) {
                Icon(Icons.Default.Cancel, "Cancelled", Modifier.padding(12.dp), tint = MaterialTheme.colorScheme.error)
            } else if (task.isEvent) {
                Icon(Icons.Default.Event, "Kegiatan", Modifier.padding(12.dp), tint = MaterialTheme.colorScheme.primary)
            } else {
                Checkbox(
                    checked = task.completed,
                    onCheckedChange = { toggle(task) },
                    modifier = Modifier.semantics {
                        contentDescription = if (task.completed) "Buka kembali" else "Tandai selesai"
                    }
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    task.title,
                    style = MaterialTheme.typography.titleSmall,
                    textDecoration = if (task.completed) TextDecoration.LineThrough else null
                )
                task.range()?.let {
                    Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
                task.dueLabel()?.let {
                    val late = task.late(now)
                    Text(
                        (if (late) "Terlambat · " else "Tenggat · ") + it,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (late) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                val meta = buildList {
                    task.assignee?.let { add("@$it") }
                    if (!task.isEvent) add(priorities[task.priority.ordinal])
                    task.tags.forEach { add("#$it") }
                }
                if (meta.isNotEmpty()) {
                    Text(
                        meta.joinToString("  "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, modifier = Modifier.padding(6.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PlanDetailScreen(
    plan: Plan,
    sections: List<PlanSection>,
    allTasks: List<Task>,
    subtaskRepository: SubtaskRepository,
    now: Long,
    onEditPlan: () -> Unit,
    onStatusChange: (PlanStatus) -> Unit,
    onSaveNotes: (String) -> Unit,
    onDeletePlan: () -> Unit,
    onAddSection: (String) -> Unit,
    onRenameSection: (PlanSection, String) -> Unit,
    onDeleteSection: (PlanSection) -> Unit,
    onAddItem: (isEvent: Boolean, sectionId: Long?) -> Unit,
    onOpenTask: (Task) -> Unit,
    onToggleTask: (Task) -> Unit,
    onMessage: (String) -> Unit,
    currentAccount: LocalAccount = LocalAccount(accountId = "10000001"),
    online: Boolean = false,
    roomMessages: List<RoomMessage> = emptyList(),
    transportStatus: String = "Mode lokal",
    onInviteMember: (accountId: String, name: String) -> Unit = { _, _ -> },
    onSendRoomMessage: (String) -> Unit = {},
    roomSyncing: Boolean = false,
    onSyncRoomNow: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val accent = planAccentColor(plan.colorHex)
    val isCollab = plan.kind == PlanKind.COLLABORATION
    val roomCode = plan.roomCode ?: ""
    val planTasks = remember(plan.id, allTasks) { allTasks.filter { it.planId == plan.id } }
    val progress = remember(planTasks) { planTasks.planProgress() }
    val memberWorkload = remember(plan, allTasks) { plan.memberCounts(allTasks) }

    val tabLabels = remember(isCollab) {
        if (isCollab) listOf("Ringkasan", "Jadwal", "Room", "Catatan")
        else listOf("Ringkasan", "Jadwal", "Catatan")
    }
    var pageTab by rememberSaveable { mutableIntStateOf(0) }
    val safeTab = pageTab.coerceIn(0, tabLabels.lastIndex)
    val activeTabName = tabLabels[safeTab]
    var assigneeFilter by rememberSaveable { mutableStateOf<String?>(null) } // null=semua, ""=tanpa assignee
    var confirmDeletePlan by remember { mutableStateOf(false) }
    var showAddSection by remember { mutableStateOf(false) }
    var newSectionName by remember { mutableStateOf("") }
    var renamingSection by remember { mutableStateOf<PlanSection?>(null) }
    var renameText by remember { mutableStateOf("") }
    var deletingSection by remember { mutableStateOf<PlanSection?>(null) }
    var statusMenuOpen by remember { mutableStateOf(false) }
    var editingNotes by remember(plan.id) { mutableStateOf(false) }
    var notesDraft by remember(plan.id, plan.notes) { mutableStateOf(plan.notes) }
    val collapsed = remember(plan.id) { mutableStateMapOf<Long, Boolean>() }

    val saveDocumentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val json = PlanTransfer.exportToJson(plan, sections, allTasks, subtaskRepository, roomMessages)
                PlanTransfer.writeToUri(context, uri, json).getOrThrow()
            }.onSuccess {
                onMessage("Berkas ${PlanTransfer.fileName(plan.name)} tersimpan.")
            }.onFailure {
                onMessage(it.message ?: "Gagal menyimpan berkas Plan.")
            }
        }
    }

    if (confirmDeletePlan) {
        Confirm(
            title = "Hapus Plan ${plan.name}?",
            message = "Bagian di dalam Plan akan dihapus, tetapi seluruh tugas dan kegiatan di dalamnya tetap disimpan sebagai item mandiri.",
            yes = "Ya, hapus Plan",
            no = "Batal",
            dismiss = { confirmDeletePlan = false },
            accept = {
                confirmDeletePlan = false
                onDeletePlan()
            }
        )
    }

    if (showAddSection) {
        AlertDialog(
            onDismissRequest = { showAddSection = false },
            title = { Text("Bagian baru") },
            text = {
                OutlinedTextField(
                    value = newSectionName,
                    onValueChange = { newSectionName = it },
                    label = { Text("Nama bagian (mis. Persiapan)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = newSectionName.isNotBlank(),
                    onClick = {
                        onAddSection(newSectionName.trim())
                        newSectionName = ""
                        showAddSection = false
                    }
                ) { Text("Tambah") }
            },
            dismissButton = { TextButton({ showAddSection = false }) { Text("Batal") } }
        )
    }

    renamingSection?.let { target ->
        AlertDialog(
            onDismissRequest = { renamingSection = null },
            title = { Text("Ubah nama bagian") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text("Nama bagian") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = renameText.isNotBlank(),
                    onClick = {
                        onRenameSection(target, renameText.trim())
                        renamingSection = null
                    }
                ) { Text("Simpan") }
            },
            dismissButton = { TextButton({ renamingSection = null }) { Text("Batal") } }
        )
    }

    deletingSection?.let { target ->
        Confirm(
            title = "Hapus bagian ${target.name}?",
            message = "Tugas dan kegiatan di bagian ini tidak dihapus dan akan dipindahkan ke Tanpa bagian dalam Plan ini.",
            yes = "Hapus bagian",
            no = "Batal",
            dismiss = { deletingSection = null },
            accept = {
                deletingSection = null
                onDeleteSection(target)
            }
        )
    }

    val filteredTasks = remember(planTasks, assigneeFilter) {
        when (assigneeFilter) {
            null -> planTasks
            "" -> planTasks.filter { it.assignee.isNullOrBlank() }
            else -> planTasks.filter { it.assignee.equals(assigneeFilter, ignoreCase = true) }
        }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(activeTabName, roomMessages.size) {
        if (activeTabName == "Room" && roomMessages.isNotEmpty() && listState.layoutInfo.totalItemsCount > 0) {
            listState.animateScrollToItem(listState.layoutInfo.totalItemsCount - 1)
        }
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(top = 12.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Panel {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        Modifier.size(48.dp).background(accent.copy(alpha = 0.16f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(planIconFor(plan.icon), contentDescription = null, tint = accent, modifier = Modifier.size(26.dp))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(plan.name, style = MaterialTheme.typography.headlineSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            PlanKindBadge(plan.kind)
                            Box {
                                OutlinedButton(
                                    onClick = { statusMenuOpen = true },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                    modifier = Modifier.height(30.dp)
                                ) {
                                    Text(plan.status.label, style = MaterialTheme.typography.labelMedium)
                                    Icon(Icons.Default.ArrowDropDown, null, Modifier.size(16.dp))
                                }
                                DropdownMenu(expanded = statusMenuOpen, onDismissRequest = { statusMenuOpen = false }) {
                                    PlanStatus.entries.forEach { st ->
                                        DropdownMenuItem(
                                            text = { Text(st.label) },
                                            onClick = {
                                                statusMenuOpen = false
                                                if (st != plan.status) onStatusChange(st)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (isCollab && roomCode.isNotEmpty()) {
                    Text(
                        "Room ID · ${AccountIds.formatSpaced(roomCode)}",
                        style = MaterialTheme.typography.labelLarge,
                        fontFamily = FontFamily.Monospace,
                        color = accent,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                val periodLabel = listOfNotNull(
                    plan.startDay?.let { "Mulai ${it.instant("12:00").format("d MMM yyyy")}" },
                    plan.targetDay?.let { "Target ${it.instant("12:00").format("d MMM yyyy")}" }
                ).joinToString("  ·  ")
                if (periodLabel.isNotEmpty()) {
                    Text(periodLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                LinearProgressIndicator(
                    progress = { progress.fraction },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                    color = accent,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        "${progress.completed} dari ${progress.countable} terlaksana",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        progress.percent?.let { "$it%" } ?: "—",
                        style = MaterialTheme.typography.titleMedium,
                        color = accent,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    "${progress.active} aktif · ${progress.completed} selesai · ${progress.cancelled} dibatalkan",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilledTonalButton(onClick = onEditPlan) {
                        Icon(Icons.Default.Edit, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Edit")
                    }
                    OutlinedButton(onClick = {
                        scope.launch {
                            runCatching {
                                val chooser = PlanTransfer.sharePlanFile(
                                    context,
                                    plan,
                                    sections,
                                    allTasks,
                                    subtaskRepository,
                                    roomMessages
                                )
                                context.startActivity(chooser)
                            }.onFailure {
                                onMessage(it.message ?: "Gagal membagikan berkas Plan.")
                            }
                        }
                    }) {
                        Icon(Icons.Default.Share, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Bagikan .taskflow")
                    }
                    TextButton(onClick = { saveDocumentLauncher.launch(PlanTransfer.fileName(plan.name)) }) {
                        Icon(Icons.Default.Download, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Simpan berkas")
                    }
                }
            }
        }

        item {
            Choices(tabLabels, safeTab) { pageTab = it }
        }

        when (activeTabName) {
            "Ringkasan" -> {
                if (plan.description.isNotBlank()) {
                    item {
                        Panel {
                            Section(Icons.Default.Info, "Tujuan")
                            Text(plan.description, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                if (plan.kind == PlanKind.COLLABORATION) {
                    item {
                        Panel {
                            Section(Icons.Default.Groups, "Anggota kolaborasi")
                            if (plan.members.isEmpty()) {
                                Text(
                                    "Belum ada anggota dicatat. Tambah anggota melalui tombol Edit.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    plan.members.forEach { member ->
                                        val count = memberWorkload[member] ?: 0
                                        AssistChip(
                                            onClick = {
                                                assigneeFilter = member
                                                pageTab = 1
                                            },
                                            label = { Text("$member · $count aktif") },
                                            leadingIcon = { Icon(Icons.Default.Person, null, Modifier.size(16.dp)) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                item {
                    Panel {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Section(Icons.Default.ViewAgenda, "Progres per bagian", Modifier.weight(1f))
                            TextButton({ pageTab = 1 }) { Text("Kelola") }
                        }
                        if (sections.isEmpty()) {
                            Text(
                                "Belum ada bagian. Buka tab Jadwal untuk memecah Plan ke beberapa bagian.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            sections.forEach { section ->
                                val secProgress = planTasks.filter { it.sectionId == section.id }.planProgress()
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(section.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                        Text(
                                            "${secProgress.completed}/${secProgress.countable}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { secProgress.fraction },
                                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                                        color = accent,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button({ onAddItem(false, null) }, Modifier.weight(1f)) { Text("+ Tugas") }
                        FilledTonalButton({ onAddItem(true, null) }, Modifier.weight(1f)) { Text("+ Kegiatan") }
                    }
                }
                item {
                    TextButton({ confirmDeletePlan = true }) {
                        Text("Hapus Plan", color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            "Jadwal" -> {
                item {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button({ onAddItem(false, null) }) { Text("+ Tugas") }
                        FilledTonalButton({ onAddItem(true, null) }) { Text("+ Kegiatan") }
                        OutlinedButton({ showAddSection = true }) { Text("+ Bagian") }
                    }
                }

                if (plan.kind == PlanKind.COLLABORATION && plan.members.isNotEmpty()) {
                    item {
                        val labels = listOf("Semua", "Tanpa PJ") + plan.members
                        val selectedIdx = when (assigneeFilter) {
                            null -> 0
                            "" -> 1
                            else -> (plan.members.indexOfFirst { it.equals(assigneeFilter, ignoreCase = true) } + 2).coerceAtLeast(0)
                        }
                        Choices(labels, selectedIdx) { idx ->
                            assigneeFilter = when (idx) {
                                0 -> null
                                1 -> ""
                                else -> plan.members.getOrNull(idx - 2)
                            }
                        }
                    }
                }

                sections.forEach { section ->
                    val secItems = filteredTasks.filter { it.sectionId == section.id }
                    val secProgress = secItems.planProgress()
                    val isCollapsed = collapsed[section.id] == true
                    item(key = "section_${section.id}") {
                        Panel {
                            Row(
                                Modifier.fillMaxWidth().clickable { collapsed[section.id] = !isCollapsed },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    if (isCollapsed) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                                    contentDescription = if (isCollapsed) "Buka bagian" else "Tutup bagian"
                                )
                                Spacer(Modifier.width(6.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(section.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${secProgress.completed}/${secProgress.countable} selesai",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton({ onAddItem(false, section.id) }) {
                                    Icon(Icons.Default.Add, "Tambah tugas ke ${section.name}")
                                }
                                IconButton({
                                    renamingSection = section
                                    renameText = section.name
                                }) {
                                    Icon(Icons.Default.Edit, "Ubah nama ${section.name}")
                                }
                                IconButton({ deletingSection = section }) {
                                    Icon(Icons.Default.DeleteOutline, "Hapus ${section.name}")
                                }
                            }
                            if (!isCollapsed) {
                                if (secItems.isEmpty()) {
                                    Text(
                                        "Belum ada item di bagian ini.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    secItems.forEach { item ->
                                        PlanTaskRow(item, now, onOpenTask, onToggleTask)
                                    }
                                }
                            }
                        }
                    }
                }

                val sectionIds = sections.map { it.id }.toSet()
                val unsectioned = filteredTasks.filter { it.sectionId == null || it.sectionId !in sectionIds }
                if (unsectioned.isNotEmpty()) {
                    item(key = "unsectioned_header") {
                        Section(Icons.Default.Checklist, if (sections.isEmpty()) "Item dalam Plan" else "Tanpa bagian")
                    }
                    items(unsectioned, key = { "task_${it.id}" }) { item ->
                        PlanTaskRow(item, now, onOpenTask, onToggleTask)
                    }
                } else if (sections.isEmpty()) {
                    item {
                        EmptyPlanner(
                            Icons.Default.Checklist,
                            "Plan masih kosong",
                            "Tambahkan tugas, kegiatan, atau buat bagian baru untuk menyusun rencana."
                        )
                    }
                }
            }

            "Room" -> {
                item(key = "room_panel") {
                    RoomPlanPanel(
                        plan = plan,
                        roomCode = roomCode,
                        account = currentAccount,
                        online = online,
                        transportStatus = transportStatus,
                        messages = roomMessages,
                        onCopyInviteId = { code ->
                            val clipboard = context.getSystemService(ClipboardManager::class.java)
                            clipboard?.setPrimaryClip(ClipData.newPlainText("Invite ID Room TaskFlow", code))
                            onMessage("Invite ID $code disalin.")
                        },
                        onInviteById = onInviteMember,
                        onSendMessage = onSendRoomMessage,
                        syncing = roomSyncing,
                        onSyncNow = onSyncRoomNow
                    )
                }
            }

            else -> {
                item {
                    Panel {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Section(Icons.AutoMirrored.Filled.Notes, "Catatan Plan", Modifier.weight(1f))
                            if (!editingNotes) {
                                TextButton({
                                    notesDraft = plan.notes
                                    editingNotes = true
                                }) { Text("Ubah") }
                            }
                        }
                        if (editingNotes) {
                            OutlinedTextField(
                                value = notesDraft,
                                onValueChange = { notesDraft = it },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 5,
                                label = { Text("Catatan") }
                            )
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton({
                                    notesDraft = plan.notes
                                    editingNotes = false
                                }) { Text("Batal") }
                                Button({
                                    onSaveNotes(notesDraft)
                                    editingNotes = false
                                }) { Text("Simpan catatan") }
                            }
                        } else if (plan.notes.isBlank()) {
                            Text(
                                "Belum ada catatan. Ketuk Ubah untuk menambahkan ringkasan, daftar persiapan, atau tautan penting.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Text(plan.notes, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}
