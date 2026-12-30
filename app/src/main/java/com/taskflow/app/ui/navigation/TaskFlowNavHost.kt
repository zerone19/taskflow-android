package com.taskflow.app.ui.navigation

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.taskflow.app.worker.ReminderNotifications
import com.taskflow.app.worker.ReminderAccess
import com.taskflow.app.ui.settings.ReminderSettings
import com.taskflow.app.ui.settings.label
import androidx.core.content.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.*
import com.taskflow.app.BuildConfig
import com.taskflow.app.data.model.AccountIds
import com.taskflow.app.data.model.AppTheme
import com.taskflow.app.data.model.LocalAccount
import com.taskflow.app.data.model.Plan
import com.taskflow.app.data.model.PlanKind
import com.taskflow.app.data.model.PlanSection
import com.taskflow.app.data.model.RoomMessage
import com.taskflow.app.data.model.RoomMessageKind
import com.taskflow.app.data.model.RoomSyncState
import com.taskflow.app.data.model.Task
import com.taskflow.app.data.plan.PlanTransferCodec
import com.taskflow.app.data.repository.EmptyPlanRepository
import com.taskflow.app.data.repository.PlanRepository
import com.taskflow.app.data.repository.SubtaskRepository
import com.taskflow.app.data.repository.TaskRepository
import com.taskflow.app.data.room.LocalRoomSyncTransport
import com.taskflow.app.data.room.RoomSyncTransport
import com.taskflow.app.data.update.UpdateCheckState
import com.taskflow.app.ui.settings.AccountSettingsPanel
import com.taskflow.app.ui.settings.ThemePicker
import com.taskflow.app.ui.settings.UpdateSettingsPanel
import com.taskflow.app.ui.settings.rememberIsOnline
import com.taskflow.app.ui.planner.*
import kotlinx.coroutines.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskFlowNavHost(
    taskRepository: TaskRepository,
    subtaskRepository: SubtaskRepository,
    notificationId: Long? = null,
    consumed: () -> Unit = {},
    requestPermission: () -> Unit = {},
    theme: AppTheme = AppTheme.SYSTEM,
    onThemeChange: (AppTheme) -> Unit = {},
    planRepository: PlanRepository = EmptyPlanRepository,
    checkUpdate: (suspend () -> UpdateCheckState)? = null,
    onlineOverride: Boolean? = null,
    localAccount: LocalAccount = LocalAccount(accountId = "10000001"),
    onUpdateAccount: (String, String, Long) -> Unit = { _, _, _ -> },
    roomSyncTransport: RoomSyncTransport = remember(planRepository) { LocalRoomSyncTransport(planRepository) }
) {
    val model: PlannerViewModel = viewModel()
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val ctx = LocalContext.current
    val focus = LocalFocusManager.current
    val prefs = remember { ctx.getSharedPreferences("planner", Context.MODE_PRIVATE) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var selected by rememberSaveable { mutableStateOf(now.day()) }
    var monday by remember { mutableStateOf(prefs.getBoolean("monday", true)) }
    var offset by remember { mutableIntStateOf(prefs.getInt("offset", -1)) }
    var resume by remember { mutableIntStateOf(0) }
    val day = if (tab == 1) selected else now.day()
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                now = System.currentTimeMillis()
                resume++
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    val online = rememberIsOnline(onlineOverride)
    LaunchedEffect(online, checkUpdate) {
        if (checkUpdate == null) return@LaunchedEffect
        if (!online) model.markOffline()
        else model.checkForUpdates(checkUpdate, force = false)
    }
    LaunchedEffect(taskRepository, planRepository) { model.observe(taskRepository, planRepository) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60000 - System.currentTimeMillis() % 60000)
            now = System.currentTimeMillis()
        }
    }
    val rows = model.items
    val plans = model.plans
    val sections = model.sections
    if (model.failed || rows == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (model.failed) Button({ model.observe(taskRepository, planRepository) }) { Text("Gagal membaca data · Coba lagi") }
            else CircularProgressIndicator()
        }
        return
    }
    val access = remember(resume, entry?.destination?.route) { ReminderNotifications.access(ctx) }
    val enabled = access == ReminderAccess.READY
    var lastResume by remember { mutableIntStateOf(-1) }
    LaunchedEffect(resume, rows, enabled) {
        model.reconcile(ctx, rows, enabled, refresh = lastResume != resume)
        lastResume = resume
    }
    LaunchedEffect(rows, now) {
        model.autoCancelExpired(rows, now) { expired ->
            taskRepository.updateTask(expired.copy(cancelled = true, updatedAt = now))
        }
    }
    LaunchedEffect(rows.any { it.expiresAt != null }) {
        if (rows.any { it.expiresAt != null } && !prefs.getBoolean("notice", false)) {
            snackbar.showSnackbar("Hapus otomatis dihentikan. Tugas lama tetap disimpan.")
            prefs.edit { putBoolean("notice", true) }
        }
    }
    LaunchedEffect(notificationId) {
        notificationId?.let {
            nav.navigate("detail/$it") { launchSingleTop = true }
            consumed()
        }
    }
    LaunchedEffect(model.error) {
        model.error?.let { snackbar.showSnackbar(it); model.error = null }
    }
    LaunchedEffect(model.deleted) {
        val snapshot = model.deleted ?: return@LaunchedEffect
        while (true) {
            if (snackbar.showSnackbar("${snapshot.task.title} dihapus", "Urungkan",
                    duration = SnackbarDuration.Long) != SnackbarResult.ActionPerformed) break
            try {
                snapshot.restore()
                break
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { snackbar.showSnackbar("Gagal memulihkan. Coba lagi.") }
        }
        model.deleted = null
    }
    fun toggle(task: Task) {
        model.enqueue {
            taskRepository.toggleComplete(task.id)
        }
    }
    fun create(task: Task) {
        model.seed = task
        nav.navigate("editor/0")
    }
    fun createPlan(plan: Plan = Plan(name = "")) {
        model.planSeed = plan
        nav.navigate("plan_editor/0")
    }
    val tabs = listOf("Hari Ini", "Kalender", "Plan", "Tugas", "Activity")
    val icons = listOf(
        Icons.Default.Today,
        Icons.Default.CalendarMonth,
        Icons.Default.Flag,
        Icons.Default.Checklist,
        Icons.Default.BarChart
    )
    val route = entry?.destination?.route ?: "list"
    val main = route == "list"
    val editor = route.startsWith("editor") || route.startsWith("plan_editor")
    Scaffold(
        Modifier.imePadding(),
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = {
                    Text(
                        when {
                            main -> tabs[tab]
                            route.startsWith("plan_editor") ->
                                if (entry?.arguments?.getString("id") == "0") "Tambah Plan" else "Edit Plan"
                            route.startsWith("editor") ->
                                if (entry?.arguments?.getString("id") == "0") "Tambah" else "Edit jadwal"
                            route.startsWith("plan/") -> "Detail Plan"
                            route == "settings" -> "Pengaturan"
                            route == "access" -> "Izin & pengingat"
                            else -> "Detail"
                        },
                        style = if (main) MaterialTheme.typography.displayMedium else MaterialTheme.typography.titleLarge,
                        letterSpacing = (-0.8).sp
                    )
                },
                navigationIcon = {
                    if (!main && !editor) IconButton({ nav.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Kembali")
                    }
                },
                actions = {
                    if (main) {
                        val hasUpdate = online && model.updateState is UpdateCheckState.UpdateAvailable
                        FilledTonalIconButton(
                            onClick = { nav.navigate("settings") },
                            modifier = Modifier.padding(end = 8.dp).semantics {
                                if (hasUpdate) stateDescription = "Pembaruan tersedia"
                            }
                        ) {
                            BadgedBox(
                                badge = {
                                    if (hasUpdate) Badge(containerColor = MaterialTheme.colorScheme.error)
                                }
                            ) {
                                Icon(Icons.Default.Settings, "Pengaturan")
                            }
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            if (main) {
                FloatingActionButton(
                    onClick = {
                        if (tab == 2) createPlan()
                        else create(Task(title = "", planDay = day.takeIf { tab != 3 }))
                    },
                    shape = CircleShape,
                    containerColor = MaterialTheme.colorScheme.tertiary,
                    contentColor = MaterialTheme.colorScheme.onTertiary
                ) {
                    Icon(Icons.Default.Add, "Tambah", Modifier.size(28.dp))
                }
            }
        },
        bottomBar = {
            if (main) NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
                tabs.forEachIndexed { i, name ->
                    NavigationBarItem(
                        selected = tab == i,
                        onClick = { tab = i },
                        icon = { Icon(icons[i], null) },
                        label = {
                            Text(
                                name,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                fontSize = 11.sp,
                                fontWeight = if (tab == i) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            NavHost(nav, "list", Modifier.widthIn(max = 720.dp).fillMaxSize().padding(horizontal = 16.dp)) {
                composable("list") {
                    val state = rememberSaveableStateHolder()
                    val open: (Task) -> Unit = { focus.clearFocus(); nav.navigate("detail/${it.id}") }
                    val openPlan: (Long) -> Unit = { focus.clearFocus(); nav.navigate("plan/$it") }
                    val stateKey = when (tab) {
                        2 -> "plans"
                        4 -> "activity"
                        else -> "planner"
                    }
                    state.SaveableStateProvider(stateKey) {
                        when (tab) {
                            2 -> PlanListScreen(
                                plans = plans,
                                tasks = rows,
                                onOpenPlan = openPlan,
                                onImportBundle = { bundle ->
                                    model.write {
                                        val importedId = PlanTransferCodec.importBundle(
                                            bundle = bundle,
                                            planRepository = planRepository,
                                            taskRepository = taskRepository,
                                            subtaskRepository = subtaskRepository
                                        )
                                        scope.launch {
                                            snackbar.showSnackbar("Plan '${bundle.plan.name}' berhasil diimpor.")
                                        }
                                        nav.navigate("plan/$importedId")
                                    }
                                },
                                onMessage = { msg -> scope.launch { snackbar.showSnackbar(msg) } },
                                onJoinRoom = { inviteId, roomName ->
                                    model.write {
                                        val remoteResult = roomSyncTransport.joinRoomByInviteId(inviteId, localAccount, online)
                                        val foundPlan = remoteResult.getOrNull()
                                        val existing = planRepository.getPlanByRoomCode(inviteId)
                                        if (existing != null) {
                                            if (foundPlan != null) {
                                                planRepository.updatePlan(
                                                    existing.copy(
                                                        name = foundPlan.name,
                                                        description = foundPlan.description,
                                                        members = (existing.members + foundPlan.members).distinctBy { it.lowercase() },
                                                        updatedAt = System.currentTimeMillis()
                                                    )
                                                )
                                            }
                                            nav.navigate("plan/${existing.id}")
                                            scope.launch {
                                                snackbar.showSnackbar("Membuka Room Plan '${foundPlan?.name ?: existing.name}'.")
                                            }
                                            return@write
                                        }
                                        val stamp = System.currentTimeMillis()
                                        if (foundPlan != null) {
                                            val newId = planRepository.insertPlan(
                                                foundPlan.copy(
                                                    id = 0,
                                                    members = (foundPlan.members + localAccount.memberLabel).distinctBy { it.lowercase() },
                                                    updatedAt = stamp
                                                )
                                            )
                                            nav.navigate("plan/$newId")
                                            scope.launch {
                                                snackbar.showSnackbar("Berhasil bergabung ke Room '${foundPlan.name}'.")
                                            }
                                            return@write
                                        }
                                        val label = roomName.ifBlank { "Room $inviteId" }
                                        val newPlan = Plan(
                                            name = label,
                                            kind = PlanKind.COLLABORATION,
                                            members = listOf(localAccount.memberLabel),
                                            roomCode = inviteId,
                                            ownerAccountId = localAccount.accountId,
                                            createdAt = stamp,
                                            updatedAt = stamp
                                        )
                                        val newId = planRepository.insertPlan(newPlan)
                                        roomSyncTransport.ensureRoomCreated(newPlan.copy(id = newId), localAccount, online)
                                        val joinMessage = RoomMessage(
                                            planId = newId,
                                            senderAccountId = localAccount.accountId,
                                            senderName = localAccount.displayName,
                                            body = "${localAccount.memberLabel} bergabung ke Room ID $inviteId.",
                                            kind = RoomMessageKind.SYSTEM,
                                            createdAt = stamp
                                        )
                                        val sync = roomSyncTransport.publishMessage(inviteId, joinMessage, localAccount, online)
                                        planRepository.insertRoomMessage(joinMessage.copy(syncState = sync))
                                        nav.navigate("plan/$newId")
                                        scope.launch {
                                            val errHint = remoteResult.exceptionOrNull()?.message?.let { " ($it)" }.orEmpty()
                                            snackbar.showSnackbar("Room '$label' dibuat secara lokal dengan ID $inviteId$errHint.")
                                        }
                                    }
                                }
                            )
                            4 -> ScheduleActivity(rows, now.day(), monday, open, plans, openPlan)
                            else -> PlannerList(
                                tab = if (tab == 3) 2 else tab,
                                data = rows,
                                now = now,
                                day = day,
                                monday = monday,
                                select = { selected = it; tab = 1 },
                                open = open,
                                toggle = ::toggle,
                                plans = plans
                            ) { start, end ->
                                create(Task(title = "", isEvent = true, startAt = start, endAt = end))
                            }
                        }
                    }
                }
                composable("plan/{id}") { page ->
                    val id = page.arguments?.getString("id")?.toLongOrNull()
                    val plan = plans.find { it.id == id }
                    if (plan == null) {
                        Text("Plan tidak tersedia. Kembali untuk melihat daftar Plan.")
                    } else {
                        val planSections = remember(sections, plan.id) { sections.filter { it.planId == plan.id } }
                        val roomMessages by remember(plan.id) {
                            planRepository.observeRoomMessages(plan.id)
                        }.collectAsState(emptyList())
                        var roomSyncing by remember(plan.id) { mutableStateOf(false) }

                        suspend fun syncRoomNow(manual: Boolean = false) {
                            if (roomSyncing) return
                            val currentPlan = planRepository.getPlanById(plan.id) ?: return
                            val code = currentPlan.roomCode?.takeIf(AccountIds::isValid) ?: return
                            if (currentPlan.kind != PlanKind.COLLABORATION || !online || !roomSyncTransport.isCloudConnected) return
                            roomSyncing = true
                            try {
                                roomSyncTransport.ensureRoomCreated(currentPlan, localAccount, online = true)
                                val localSnapshot = planRepository.getRoomMessagesSync(currentPlan.id)
                                for (msg in localSnapshot) {
                                    if (msg.syncState != RoomSyncState.SYNCED) {
                                        val resultState = roomSyncTransport.publishMessage(code, msg, localAccount, online = true)
                                        if (resultState == RoomSyncState.SYNCED) {
                                            planRepository.updateRoomMessageSyncState(msg.id, RoomSyncState.SYNCED)
                                        }
                                    }
                                }
                                val latestLocal = planRepository.getRoomMessagesSync(currentPlan.id)
                                val since = latestLocal.filter { it.syncState == RoomSyncState.SYNCED }
                                    .maxOfOrNull { it.createdAt } ?: 0L
                                val existingKeys = latestLocal.mapTo(mutableSetOf()) {
                                    Triple(it.senderAccountId, it.createdAt, it.body)
                                }
                                roomSyncTransport.fetchNewMessages(code, currentPlan.id, since, localAccount, online = true)
                                    .onSuccess { pulled ->
                                        for (remote in pulled.messages) {
                                            val key = Triple(remote.senderAccountId, remote.createdAt, remote.body)
                                            if (existingKeys.add(key)) {
                                                planRepository.insertRoomMessage(remote)
                                            }
                                        }
                                        if (pulled.members.isNotEmpty()) {
                                            val refreshed = planRepository.getPlanById(currentPlan.id) ?: currentPlan
                                            val merged = (refreshed.members + pulled.members).distinctBy { it.lowercase() }
                                            if (merged.size != refreshed.members.size) {
                                                planRepository.updatePlan(refreshed.copy(members = merged))
                                            }
                                        }
                                    }
                                    .onFailure {
                                        if (manual) {
                                            scope.launch {
                                                snackbar.showSnackbar("Gagal menyinkronkan Room. Coba lagi.")
                                            }
                                        }
                                    }
                            } finally {
                                roomSyncing = false
                            }
                        }

                        LaunchedEffect(plan.id, plan.roomCode, online, roomSyncTransport) {
                            if (plan.kind != PlanKind.COLLABORATION || !online || !roomSyncTransport.isCloudConnected) return@LaunchedEffect
                            while (isActive) {
                                syncRoomNow()
                                delay(5_000)
                            }
                        }

                        PlanDetailScreen(
                            plan = plan,
                            sections = planSections,
                            allTasks = rows,
                            subtaskRepository = subtaskRepository,
                            now = now,
                            onEditPlan = { nav.navigate("plan_editor/${plan.id}") },
                            onStatusChange = { status ->
                                model.enqueue {
                                    planRepository.updatePlan(plan.copy(status = status, updatedAt = System.currentTimeMillis()))
                                }
                            },
                            onSaveNotes = { notes ->
                                model.enqueue {
                                    planRepository.updatePlan(plan.copy(notes = notes, updatedAt = System.currentTimeMillis()))
                                }
                            },
                            onDeletePlan = {
                                model.write {
                                    planRepository.deletePlanDetachingTasks(plan.id)
                                    nav.popBackStack()
                                    scope.launch {
                                        snackbar.showSnackbar("Plan '${plan.name}' dihapus. Tugas di dalamnya tetap disimpan.")
                                    }
                                }
                            },
                            onAddSection = { name ->
                                model.enqueue {
                                    val pos = (planSections.maxOfOrNull { it.position } ?: -1) + 1
                                    planRepository.insertSection(PlanSection(planId = plan.id, name = name, position = pos))
                                }
                            },
                            onRenameSection = { section, newName ->
                                model.enqueue {
                                    planRepository.updateSection(section.copy(name = newName))
                                }
                            },
                            onDeleteSection = { section ->
                                model.enqueue {
                                    planRepository.deleteSectionDetachingTasks(section.id)
                                }
                            },
                            onAddItem = { isEvent, sectionId ->
                                create(
                                    Task(
                                        title = "",
                                        isEvent = isEvent,
                                        planDay = if (isEvent) now.day() else null,
                                        planId = plan.id,
                                        sectionId = sectionId
                                    )
                                )
                            },
                            onOpenTask = { nav.navigate("detail/${it.id}") },
                            onToggleTask = ::toggle,
                            onMessage = { msg -> scope.launch { snackbar.showSnackbar(msg) } },
                            currentAccount = localAccount,
                            online = online,
                            roomMessages = roomMessages,
                            transportStatus = roomSyncTransport.statusLabel,
                            onInviteMember = { inviteId, memberName ->
                                model.enqueue {
                                    val formatted = AccountIds.formatMember(memberName, inviteId)
                                    val updatedMembers = (plan.members + formatted).distinctBy { it.lowercase() }
                                    val code = plan.roomCode?.takeIf(AccountIds::isValid) ?: AccountIds.generate()
                                    val stamp = System.currentTimeMillis()
                                    planRepository.updatePlan(
                                        plan.copy(
                                            members = updatedMembers,
                                            roomCode = code,
                                            ownerAccountId = plan.ownerAccountId ?: localAccount.accountId,
                                            updatedAt = stamp
                                        )
                                    )
                                    roomSyncTransport.ensureRoomCreated(
                                        plan.copy(
                                            members = updatedMembers,
                                            roomCode = code,
                                            ownerAccountId = plan.ownerAccountId ?: localAccount.accountId
                                        ),
                                        localAccount,
                                        online
                                    )
                                    roomSyncTransport.inviteMember(code, inviteId, memberName, localAccount, online)
                                    val sysMessage = RoomMessage(
                                        planId = plan.id,
                                        senderAccountId = localAccount.accountId,
                                        senderName = localAccount.displayName,
                                        body = "$formatted diundang ke Room Plan.",
                                        kind = RoomMessageKind.SYSTEM,
                                        createdAt = stamp
                                    )
                                    val sync = roomSyncTransport.publishMessage(code, sysMessage, localAccount, online)
                                    planRepository.insertRoomMessage(sysMessage.copy(syncState = sync))
                                    scope.launch {
                                        snackbar.showSnackbar("$formatted ditambahkan ke Room Plan.")
                                    }
                                }
                            },
                            onSendRoomMessage = { body ->
                                model.enqueue {
                                    val code = plan.roomCode?.takeIf(AccountIds::isValid) ?: AccountIds.generate()
                                    val activePlan = if (plan.roomCode.isNullOrBlank()) {
                                        plan.copy(
                                            roomCode = code,
                                            ownerAccountId = plan.ownerAccountId ?: localAccount.accountId,
                                            updatedAt = System.currentTimeMillis()
                                        ).also { planRepository.updatePlan(it) }
                                    } else {
                                        plan
                                    }
                                    roomSyncTransport.ensureRoomCreated(activePlan, localAccount, online)
                                    val message = RoomMessage(
                                        planId = plan.id,
                                        senderAccountId = localAccount.accountId,
                                        senderName = localAccount.displayName,
                                        body = body,
                                        kind = RoomMessageKind.CHAT,
                                        createdAt = System.currentTimeMillis()
                                    )
                                    val sync = roomSyncTransport.publishMessage(code, message, localAccount, online)
                                    planRepository.insertRoomMessage(message.copy(syncState = sync))
                                }
                            },
                            roomSyncing = roomSyncing,
                            onSyncRoomNow = { scope.launch { syncRoomNow(manual = true) } }
                        )
                    }
                }
                composable("plan_editor/{id}") { page ->
                    val id = page.arguments?.getString("id")?.toLongOrNull() ?: 0L
                    val seed = if (id == 0L) model.planSeed ?: Plan(name = "") else plans.find { it.id == id }
                    if (seed == null) {
                        TextButton({ nav.popBackStack() }) { Text("Plan hilang · Kembali") }
                    } else {
                        PlanEditorScreen(
                            seed = seed,
                            saving = model.saving,
                            onBack = { nav.popBackStack() },
                            onSave = { updated ->
                                model.write {
                                    val stamp = System.currentTimeMillis()
                                    val normalized = if (updated.kind == PlanKind.COLLABORATION) {
                                        updated.copy(
                                            roomCode = updated.roomCode?.takeIf(AccountIds::isValid) ?: AccountIds.generate(),
                                            ownerAccountId = updated.ownerAccountId ?: localAccount.accountId
                                        )
                                    } else {
                                        updated
                                    }
                                    if (normalized.id == 0L) {
                                        val newId = planRepository.insertPlan(normalized.copy(createdAt = stamp, updatedAt = stamp))
                                        if (normalized.kind == PlanKind.COLLABORATION) {
                                            val savedPlan = normalized.copy(id = newId, createdAt = stamp, updatedAt = stamp)
                                            roomSyncTransport.ensureRoomCreated(savedPlan, localAccount, online)
                                            val initMsg = RoomMessage(
                                                planId = newId,
                                                senderAccountId = localAccount.accountId,
                                                senderName = localAccount.displayName,
                                                body = "Room Plan dibuat oleh ${localAccount.memberLabel}. Invite ID: ${normalized.roomCode}.",
                                                kind = RoomMessageKind.SYSTEM,
                                                createdAt = stamp
                                            )
                                            val sync = roomSyncTransport.publishMessage(
                                                normalized.roomCode.orEmpty(),
                                                initMsg,
                                                localAccount,
                                                online
                                            )
                                            planRepository.insertRoomMessage(initMsg.copy(syncState = sync))
                                        }
                                        nav.popBackStack()
                                        nav.navigate("plan/$newId")
                                    } else {
                                        if (!planRepository.updatePlan(normalized.copy(updatedAt = stamp))) {
                                            model.error = "Plan hilang. Salin isian sebelum kembali."
                                            return@write
                                        }
                                        nav.popBackStack()
                                    }
                                }
                            },
                            currentAccount = localAccount
                        )
                    }
                }
                composable("detail/{id}") { page ->
                    val id = page.arguments?.getString("id")?.toLongOrNull()
                    val task = rows.find { it.id == id }
                    if (task == null) Text("Item tidak tersedia. Kembali untuk melihat agenda.")
                    else {
                        val itemPlan = task.planId?.let { pid -> plans.find { it.id == pid } }
                        val itemSection = task.sectionId?.let { sid -> sections.find { it.id == sid } }
                        Detail(task, subtaskRepository, { nav.navigate("editor/$id") }, { toggle(task) }, {
                            val currentTime = System.currentTimeMillis()
                            if (task.cancelled && task.autoCancelAt()?.let { it < currentTime } == true) {
                                nav.navigate("editor/$id")
                                scope.launch {
                                    snackbar.showSnackbar("Pindahkan jadwal atau tenggat ke waktu mendatang untuk mengaktifkan kembali.")
                                }
                            } else {
                                model.write {
                                    check(taskRepository.updateTask(task.copy(cancelled = !task.cancelled,
                                        updatedAt = currentTime)))
                                }
                            }
                        }, {
                            model.write {
                                val snapshot = checkNotNull(taskRepository.deleteForUndo(task.id))
                                model.deleted = snapshot
                                nav.popBackStack()
                            }
                        }, { block -> model.enqueue(block) }, itemPlan, itemSection, { pid -> nav.navigate("plan/$pid") })
                    }
                }
                composable("editor/{id}") { page ->
                    val id = page.arguments?.getString("id")?.toLongOrNull()
                    val draft: Draft = viewModel()
                    val seed = draft.original ?: if (id == 0L) model.seed else rows.find { it.id == id }
                    if (seed == null) TextButton({ nav.popBackStack() }) { Text("Item hilang · Kembali") }
                    else Column {
                        Editor(seed, rows, offset, model.saving, { nav.popBackStack() }, { task ->
                            model.write {
                                val saveTime = System.currentTimeMillis()
                                val normalized = if (task.cancelled && task.autoCancelAt() != seed.autoCancelAt() &&
                                    (task.autoCancelAt()?.let { it >= saveTime } ?: true)
                                ) {
                                    task.copy(cancelled = false)
                                } else {
                                    task
                                }
                                val savedId = if (normalized.id == 0L) taskRepository.insertTask(normalized) else {
                                    if (!taskRepository.updateTask(normalized.copy(updatedAt = saveTime))) {
                                        model.error = "Item hilang. Salin isian sebelum kembali."
                                        return@write
                                    }
                                    normalized.id
                                }
                                // Persist the trigger before leaving the form, even if Compose stops collecting.
                                if (normalized.reminderAt != null || seed.reminderAt != null) {
                                    model.reconcile(ctx, listOf(normalized.copy(id = savedId)), enabled,
                                        refresh = false, changedId = savedId).join()
                                }
                                nav.popBackStack()
                                val alarm = normalized.reminderAt.takeUnless { normalized.completed || normalized.cancelled }
                                if (alarm != null && !enabled) {
                                    if (android.os.Build.VERSION.SDK_INT >= 33 && access == ReminderAccess.APP_BLOCKED &&
                                        !prefs.getBoolean("notificationAsked", false)) {
                                        requestPermission()
                                    } else scope.launch {
                                        if (snackbar.showSnackbar("Tersimpan. ${access.label}.", "Atur",
                                                duration = SnackbarDuration.Long) == SnackbarResult.ActionPerformed) {
                                            nav.navigate("access")
                                        }
                                    }
                                }
                                val date = normalized.planDay ?: normalized.startAt?.day() ?: normalized.deadlineDay()
                                if ((alarm == null || enabled) && date != null && (date != day || tab == 3)) scope.launch {
                                    if (snackbar.showSnackbar("Tersimpan", "Lihat jadwal",
                                            duration = SnackbarDuration.Short) == SnackbarResult.ActionPerformed) {
                                        selected = date
                                        tab = 1
                                        nav.popBackStack("list", false)
                                    }
                                }
                            }
                        }, draft, plans, sections)
                    }
                }
                composable("access") {
                    ReminderSettings(access, resume, requestPermission,
                        sync = { report -> model.reconcile(ctx, rows, enabled, refresh = true, onSynced = report) },
                        refreshAccess = { resume++ })
                }
                composable("settings") {
                    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        UpdateSettingsPanel(
                            currentVersion = BuildConfig.VERSION_NAME,
                            online = online,
                            state = if (online) model.updateState else UpdateCheckState.Offline,
                            onCheckNow = {
                                if (online && checkUpdate != null) {
                                    model.checkForUpdates(checkUpdate, force = true)
                                }
                            }
                        )
                        AccountSettingsPanel(
                            account = localAccount,
                            onUpdateProfile = { name, role, colorHex ->
                                onUpdateAccount(name, role, colorHex)
                                scope.launch { snackbar.showSnackbar("Profil lokal disimpan.") }
                            },
                            onCopied = { msg -> scope.launch { snackbar.showSnackbar(msg) } }
                        )
                        Surface(onClick = { nav.navigate("access") }, shape = MaterialTheme.shapes.large) {
                            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Section(Icons.Default.Notifications, "Izin & pengingat")
                                    Text(access.label, style = MaterialTheme.typography.bodyMedium,
                                        color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                                }
                                Icon(Icons.Default.ChevronRight, null)
                            }
                        }
                        ThemePicker(theme, onThemeChange)
                        Panel {
                            Section(Icons.Default.CalendarMonth, "Awal minggu")
                            Choices(listOf("Senin", "Minggu"), if (monday) 0 else 1) {
                                monday = it == 0
                                prefs.edit { putBoolean("monday", monday) }
                            }
                        }
                        Panel {
                            Section(Icons.Default.Notifications, "Pengingat awal")
                            val choices = listOf(-1, 0, 10, 30)
                            Choices(listOf("Mati", "Tepat waktu", "−10 mnt", "−30 mnt"), choices.indexOf(offset)) {
                                offset = choices[it]
                                prefs.edit { putInt("offset", offset) }
                            }
                            Text("Berlaku untuk jadwal baru yang memiliki jam mulai atau tenggat berjam.",
                                style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}
