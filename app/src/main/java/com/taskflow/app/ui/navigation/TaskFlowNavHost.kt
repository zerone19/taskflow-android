package com.taskflow.app.ui.navigation

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.font.FontWeight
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
import com.taskflow.app.data.model.Task
import com.taskflow.app.data.model.AppTheme
import com.taskflow.app.ui.settings.ThemePicker
import com.taskflow.app.data.repository.SubtaskRepository
import com.taskflow.app.data.repository.TaskRepository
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
    onThemeChange: (AppTheme) -> Unit = {}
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
    LaunchedEffect(taskRepository) { model.observe(taskRepository) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60000 - System.currentTimeMillis() % 60000)
            now = System.currentTimeMillis()
        }
    }
    val rows = model.items
    if (model.failed || rows == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (model.failed) Button({ model.observe(taskRepository) }) { Text("Gagal membaca data · Coba lagi") }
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
    LaunchedEffect(rows.any { it.expiresAt != null }) {
        if (rows.any { it.expiresAt != null } && !prefs.getBoolean("notice", false)) {
            snackbar.showSnackbar("Hapus otomatis dihentikan. Tugas lama tetap disimpan.")
            prefs.edit { putBoolean("notice", true) }
        }
    }
    LaunchedEffect(notificationId) {
        notificationId?.let { nav.navigate("detail/$it"); consumed() }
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
    fun toggle(task: Task) = model.write {
        taskRepository.toggleComplete(task.id)
    }
    fun create(task: Task) {
        model.seed = task
        nav.navigate("editor/0")
    }
    val tabs = listOf("Hari Ini", "Kalender", "Tugas", "Activity")
    val icons = listOf(Icons.Default.Today, Icons.Default.CalendarMonth, Icons.Default.Checklist, Icons.Default.BarChart)
    val route = entry?.destination?.route ?: "list"
    val main = route == "list"
    val editor = route.startsWith("editor")
    Scaffold(Modifier.imePadding(), snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = {
                Text(when {
                    main -> tabs[tab]
                    editor -> if (entry?.arguments?.getString("id") == "0") "Tambah" else "Edit jadwal"
                    route == "settings" -> "Pengaturan"
                    route == "access" -> "Izin & pengingat"
                    else -> "Detail"
                }, style = if (main) MaterialTheme.typography.displayMedium else MaterialTheme.typography.titleLarge,
                    letterSpacing = (-0.8).sp)
            }, navigationIcon = {
                if (!main && !editor) IconButton({ nav.popBackStack() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Kembali")
                }
            }, actions = {
                if (main) FilledTonalIconButton({ nav.navigate("settings") }, Modifier.padding(end = 8.dp)) {
                    Icon(Icons.Default.Settings, "Pengaturan")
                }
            })
        }, bottomBar = {
            if (main) NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
                tabs.forEachIndexed { i, name ->
                    if (i == 2) FilledIconButton(
                        onClick = { create(Task(title = "", planDay = day.takeIf { tab != 2 })) },
                        modifier = Modifier.size(54.dp),
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.tertiary,
                            contentColor = MaterialTheme.colorScheme.onTertiary)
                    ) { Icon(Icons.Default.Add, "Tambah", Modifier.size(30.dp)) }
                    NavigationBarItem(tab == i, { tab = i }, { Icon(icons[i], null) },
                        label = { Text(name, fontWeight = if (tab == i) FontWeight.Bold else FontWeight.Medium) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary))
                }
            }
        }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            NavHost(nav, "list", Modifier.widthIn(max = 720.dp).fillMaxSize().padding(horizontal = 16.dp)) {
                composable("list") {
                    val state = rememberSaveableStateHolder()
                    val open: (Task) -> Unit = { focus.clearFocus(); nav.navigate("detail/${it.id}") }
                    state.SaveableStateProvider(if (tab == 3) "activity" else "planner") {
                        if (tab == 3) ScheduleActivity(rows, now.day(), monday, open)
                        else PlannerList(tab, rows, now, day, monday, { selected = it; tab = 1 }, open, ::toggle) { start, end ->
                            create(Task(title = "", isEvent = true, startAt = start, endAt = end))
                        }
                    }
                }
                composable("detail/{id}") { page ->
                    val id = page.arguments?.getString("id")?.toLongOrNull()
                    val task = rows.find { it.id == id }
                    if (task == null) Text("Item tidak tersedia. Kembali untuk melihat agenda.")
                    else Detail(task, subtaskRepository, { nav.navigate("editor/$id") }, { toggle(task) }, {
                        model.write {
                            check(taskRepository.updateTask(task.copy(cancelled = !task.cancelled,
                                updatedAt = System.currentTimeMillis())))
                        }
                    }, {
                        model.write {
                            val snapshot = checkNotNull(taskRepository.deleteForUndo(task.id))
                            model.deleted = snapshot
                            nav.popBackStack()
                        }
                    }, model::write)
                }
                composable("editor/{id}") { page ->
                    val id = page.arguments?.getString("id")?.toLongOrNull()
                    val draft: Draft = viewModel()
                    val seed = draft.original ?: if (id == 0L) model.seed else rows.find { it.id == id }
                    if (seed == null) TextButton({ nav.popBackStack() }) { Text("Item hilang · Kembali") }
                    else Column {
                        Editor(seed, rows, offset, model.saving, { nav.popBackStack() }, { task ->
                            model.write {
                                if (task.id == 0L) taskRepository.insertTask(task) else {
                                    if (!taskRepository.updateTask(task.copy(updatedAt = System.currentTimeMillis()))) {
                                        model.error = "Item hilang. Salin isian sebelum kembali."
                                        return@write
                                    }
                                }
                                nav.popBackStack()
                                val alarm = task.reminderAt.takeUnless { task.completed || task.cancelled }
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
                                val date = task.planDay ?: task.startAt?.day() ?: task.deadlineDay()
                                if ((alarm == null || enabled) && date != null && (date != day || tab == 2)) scope.launch {
                                    if (snackbar.showSnackbar("Tersimpan", "Lihat jadwal",
                                            duration = SnackbarDuration.Short) == SnackbarResult.ActionPerformed) {
                                        selected = date
                                        tab = 1
                                        nav.popBackStack("list", false)
                                    }
                                }
                            }
                        }, draft)
                    }
                }
                composable("access") {
                    ReminderSettings(access, resume, requestPermission,
                        sync = { report -> model.reconcile(ctx, rows, enabled, refresh = true, onSynced = report) },
                        refreshAccess = { resume++ })
                }
                composable("settings") {
                    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
