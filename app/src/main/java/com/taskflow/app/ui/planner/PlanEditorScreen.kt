package com.taskflow.app.ui.planner

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.taskflow.app.data.model.AccountIds
import com.taskflow.app.data.model.LocalAccount
import com.taskflow.app.data.model.Plan
import com.taskflow.app.data.model.PlanKind
import com.taskflow.app.data.model.PlanStatus

private enum class PlanDateTarget(val label: String) {
    START("Tanggal mulai Plan"),
    TARGET("Target selesai Plan")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PlanEditorScreen(
    seed: Plan,
    saving: Boolean,
    onBack: () -> Unit,
    onSave: (Plan) -> Unit,
    currentAccount: LocalAccount? = null
) {
    var name by rememberSaveable(seed.id) { mutableStateOf(seed.name) }
    var description by rememberSaveable(seed.id) { mutableStateOf(seed.description) }
    var kind by rememberSaveable(seed.id) { mutableStateOf(seed.kind) }
    var icon by rememberSaveable(seed.id) { mutableStateOf(seed.icon) }
    var colorHex by rememberSaveable(seed.id) { mutableLongStateOf(seed.colorHex) }
    var startDay by rememberSaveable(seed.id) { mutableStateOf(seed.startDay) }
    var targetDay by rememberSaveable(seed.id) { mutableStateOf(seed.targetDay) }
    var status by rememberSaveable(seed.id) { mutableStateOf(seed.status) }
    var notes by rememberSaveable(seed.id) { mutableStateOf(seed.notes) }
    var roomCode by rememberSaveable(seed.id) { mutableStateOf(seed.roomCode) }
    var membersRaw by rememberSaveable(seed.id) { mutableStateOf(seed.members.joinToString("\n")) }
    var memberInput by rememberSaveable { mutableStateOf("") }
    var memberIdInput by rememberSaveable { mutableStateOf("") }
    var memberError by remember { mutableStateOf<String?>(null) }
    var dateTarget by rememberSaveable { mutableStateOf<PlanDateTarget?>(null) }
    var discard by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val members = remember(membersRaw) {
        membersRaw.split("\n").map { it.trim() }.filter { it.isNotEmpty() }.distinctBy { it.lowercase() }
    }
    val candidate = seed.copy(
        name = name.trim(),
        description = description.trim(),
        kind = kind,
        icon = icon,
        colorHex = colorHex,
        startDay = startDay,
        targetDay = targetDay,
        status = status,
        notes = notes,
        roomCode = if (kind == PlanKind.COLLABORATION) roomCode else seed.roomCode,
        ownerAccountId = if (kind == PlanKind.COLLABORATION) {
            seed.ownerAccountId ?: currentAccount?.accountId
        } else {
            seed.ownerAccountId
        },
        members = if (kind == PlanKind.COLLABORATION) members else emptyList()
    )
    val dirty = candidate != seed.copy(
        name = seed.name.trim(),
        description = seed.description.trim(),
        members = if (seed.kind == PlanKind.COLLABORATION) seed.members else emptyList()
    )

    fun leave() {
        if (!saving) {
            if (dirty) discard = true else onBack()
        }
    }

    BackHandler { leave() }

    if (discard) {
        Confirm(
            title = "Buang perubahan?",
            message = "Isian Plan belum disimpan.",
            yes = "Buang perubahan",
            no = "Lanjut mengedit",
            dismiss = { discard = false },
            accept = onBack
        )
    }

    dateTarget?.let { target ->
        val initial = if (target == PlanDateTarget.START) startDay else targetDay
        PlannerDateDialog(target.label, initial, { dateTarget = null }) { picked ->
            dateTarget = null
            error = null
            if (target == PlanDateTarget.START) startDay = picked else targetDay = picked
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton({ leave() }) { Text("Batal") }
            Button(
                enabled = !saving,
                onClick = {
                    error = when {
                        candidate.name.isBlank() -> "Masukkan nama Plan."
                        candidate.startDay != null && candidate.targetDay != null &&
                            candidate.targetDay < candidate.startDay -> "Target selesai harus sesudah tanggal mulai."
                        else -> null
                    }
                    if (error == null) onSave(candidate)
                }
            ) { Text(if (saving) "Menyimpan…" else "Simpan") }
        }
        error?.let {
            Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(bottom = 8.dp))
        }

        Column(
            Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Panel {
                Section(Icons.Default.Groups, "Jenis Plan")
                Choices(PlanKind.entries.map { it.label }, kind.ordinal) {
                    val chosen = PlanKind.entries[it]
                    kind = chosen
                    if (chosen == PlanKind.COLLABORATION) {
                        if (roomCode.isNullOrBlank()) {
                            roomCode = AccountIds.generate()
                        }
                        if (seed.id == 0L && membersRaw.isBlank() && currentAccount != null) {
                            membersRaw = currentAccount.memberLabel
                        }
                    }
                    error = null
                }
                Text(
                    if (kind == PlanKind.PERSONAL)
                        "Plan pribadi tersimpan lokal di perangkat tanpa akun atau internet."
                    else
                        "Plan kolaborasi mendukung daftar anggota, penanggung jawab per item, dan berbagi salinan berkas .taskflow.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it; error = null },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Nama Plan") },
                singleLine = true
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Deskripsi tujuan") },
                minLines = 2
            )

            if (kind == PlanKind.COLLABORATION) {
                Panel {
                    Section(Icons.Default.PersonAdd, "Room Plan & anggota")
                    roomCode?.let { code ->
                        Text(
                            "Invite ID Room · ${AccountIds.formatSpaced(code)}",
                            style = MaterialTheme.typography.labelLarge,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = memberInput,
                            onValueChange = { memberInput = it; memberError = null },
                            modifier = Modifier.weight(1f),
                            label = { Text("Nama atau peran") },
                            singleLine = true
                        )
                        Button(
                            enabled = memberInput.isNotBlank() || memberIdInput.isNotBlank(),
                            onClick = {
                                val cleanId = memberIdInput.trim()
                                if (cleanId.isNotEmpty() && !AccountIds.isValid(cleanId)) {
                                    memberError = "ID akun opsional harus 8 digit angka."
                                    return@Button
                                }
                                val entry = AccountIds.formatMember(memberInput, cleanId.takeIf { it.isNotEmpty() })
                                if (entry.isNotEmpty()) {
                                    val next = (members + entry).distinctBy { it.lowercase() }
                                    membersRaw = next.joinToString("\n")
                                    memberInput = ""
                                    memberIdInput = ""
                                    memberError = null
                                }
                            }
                        ) { Text("Tambah") }
                    }
                    OutlinedTextField(
                        value = memberIdInput,
                        onValueChange = {
                            memberIdInput = AccountIds.normalizeDigits(it)
                            memberError = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("ID Akun 8 digit (opsional)") },
                        placeholder = { Text("12345678") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    memberError?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                    if (members.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            members.forEach { member ->
                                InputChip(
                                    selected = true,
                                    onClick = {
                                        membersRaw = members.filterNot { it.equals(member, ignoreCase = true) }
                                            .joinToString("\n")
                                    },
                                    label = { Text(member) },
                                    trailingIcon = { Icon(Icons.Default.Close, "Hapus $member", Modifier.size(16.dp)) }
                                )
                            }
                        }
                    }
                }
            }

            Panel {
                Section(Icons.Default.Palette, "Ikon & warna")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    planIconChoices.forEach { choice ->
                        val active = icon == choice.key
                        FilterChip(
                            selected = active,
                            onClick = { icon = choice.key },
                            label = { Text(choice.label) },
                            leadingIcon = { Icon(choice.icon, null, Modifier.size(18.dp)) }
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    planColorChoices.forEach { (label, hex) ->
                        val active = colorHex == hex
                        val swatch = Color(hex)
                        Box(
                            Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(swatch)
                                .then(
                                    if (active) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                    else Modifier
                                )
                                .clickable { colorHex = hex }
                                .semantics { contentDescription = "Warna $label" },
                            contentAlignment = Alignment.Center
                        ) {
                            if (active) Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            Panel {
                Section(Icons.Default.CalendarMonth, "Linimasa & status")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    OutlinedButton({ dateTarget = PlanDateTarget.START }) {
                        Text(startDay?.let { "Mulai · ${it.instant("12:00").format("d MMM yyyy")}" } ?: "Tanggal mulai")
                    }
                    if (startDay != null) {
                        TextButton({ startDay = null }) { Text("Hapus mulai") }
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    OutlinedButton({ dateTarget = PlanDateTarget.TARGET }) {
                        Text(targetDay?.let { "Target · ${it.instant("12:00").format("d MMM yyyy")}" } ?: "Target selesai")
                    }
                    if (targetDay != null) {
                        TextButton({ targetDay = null }) { Text("Hapus target") }
                    }
                }
                HorizontalDivider()
                Choices(PlanStatus.entries.map { it.label }, status.ordinal) {
                    status = PlanStatus.entries[it]
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Catatan") },
                minLines = 3
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}
