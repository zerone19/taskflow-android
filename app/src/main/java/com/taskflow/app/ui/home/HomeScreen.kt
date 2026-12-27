package com.taskflow.app.ui.home

import android.view.View
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.taskflow.app.R
import com.taskflow.app.data.repository.TaskRepository
import com.taskflow.app.ui.component.EmptyState
import com.taskflow.app.ui.component.FilterChips
import com.taskflow.app.ui.component.MomentumCard
import com.taskflow.app.ui.component.TaskCard
import com.taskflow.app.ui.component.TaskSortChip
import com.taskflow.app.ui.theme.MarginMobile
import com.taskflow.app.ui.theme.SpaceMD
import com.taskflow.app.ui.theme.SpaceSM
import com.taskflow.app.ui.theme.SpaceXS
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.wrapContentWidth

/**
 * HomeScreen — modern corporate design (per DESIGN.md + screen.png).
 *
 * Anatomy:
 * 1. TopAppBar (top left): logo + "TaskFlow" + "Personal Workspace"
 *    TopAppBar actions (top right): "Sprint Ready" pill + search + theme + menu
 * 2. Search mode: full-width TextField di atas TopAppBar
 * 3. Empty state: logo + "No tasks yet" + substate + "Create Task" pill button
 * 4. Success: SummaryCard + Filter/Sort chips row + task list
 * 5. FAB "New Task" (umum, posisi default Scaffold = bottom-right)
 * 6. Bottom navigation (TaskFlowNavHost): Hari Ini / Kalender / Tugas / Activity
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    taskRepository: TaskRepository,
    onTaskClick: (Long) -> Unit,
    onAddTaskClick: () -> Unit,
    modifier: Modifier = Modifier,
    isDarkMode: Boolean = false,
    onToggleTheme: (Boolean) -> Unit = {}
) {
    val viewModel: HomeViewModel = viewModel(
        factory = HomeViewModelFactory(taskRepository)
    )
    LaunchedEffect(Unit) {
        viewModel.startObserving()
    }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var isSearching by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(Unit) {
        if (isSearching) viewModel.setSearchQuery(searchQuery)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            if (isSearching) {
                // Search mode: full-width TextField
                TextField(
                    value = searchQuery,
                    onValueChange = { q ->
                        searchQuery = q
                        viewModel.setSearchQuery(q)
                    },
                    placeholder = { Text("Search tasks...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = {
                            if (searchQuery.isNotEmpty()) {
                                searchQuery = ""
                                viewModel.setSearchQuery("")
                            } else {
                                isSearching = false
                                viewModel.setSearchQuery("")
                            }
                        }) {
                            Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            } else {
                // Modern top bar: brand left + "Sprint Ready" pill & actions right
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Logo
                            Image(
                                painter = painterResource(R.drawable.ic_taskflow_logo),
                                contentDescription = "TaskFlow logo",
                                modifier = Modifier.size(40.dp),
                                contentScale = ContentScale.Fit
                            )
                            Spacer(modifier = Modifier.width(SpaceSM))
                            // Title + subtitle — wrapContentWidth agar tidak memenuhi lebar
                            Column(
                                horizontalAlignment = Alignment.Start,
                                modifier = Modifier
                                    .wrapContentWidth()
                            ) {
                                Text(
                                    text = "TaskFlow",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Personal Workspace",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    actions = {
                        // Search
                        IconButton(onClick = { isSearching = true }) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = "Search tasks",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        // Theme toggle
                        IconButton(onClick = { onToggleTheme(!isDarkMode) }) {
                            Icon(
                                imageVector = if (isDarkMode) Icons.Filled.LightMode
                                else Icons.Filled.DarkMode,
                                contentDescription = if (isDarkMode) "Switch to light mode"
                                else "Switch to dark mode",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        // Menu
                        IconButton(onClick = { /* more options */ }) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = "More options",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                )
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddTaskClick,
                icon = { Icon(Icons.Filled.Add, contentDescription = "Add Task") },
                text = { Text("New Task") }
            )
        }
    ) { paddingValues ->
        when (val state = uiState) {
            is HomeUiState.Loading -> {
                Box(Modifier.fillMaxSize().padding(paddingValues), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            is HomeUiState.Empty -> {
                EmptyState(
                    onCreateClick = onAddTaskClick,
                    modifier = Modifier.padding(paddingValues)
                )
            }

            is HomeUiState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Error: ${state.message}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            is HomeUiState.Success -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(paddingValues),
                    contentPadding = PaddingValues(start = SpaceMD, end = SpaceMD, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(SpaceSM)
                ) {
                    item {
                        SummaryCard(
                            totalTasks = state.momentum.total,
                            completed = state.momentum.completed,
                            remaining = state.momentum.remaining,
                            progressPercent = state.momentum.progressPercent
                        )
                        FilterChips(
                            selectedFilter = state.filter,
                            onFilterSelected = viewModel::setFilter
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(SpaceSM)) {
                            items(TaskSort.entries.toList()) { sort ->
                                TaskSortChip(
                                    sort = sort,
                                    selected = sort == state.sort,
                                    onClick = { viewModel.setSort(sort) }
                                )
                            }
                        }
                        if (state.tasks.isEmpty()) {
                            Text("Tidak ada tugas yang cocok.", modifier = Modifier.padding(SpaceMD))
                        }
                    }
                    items(state.tasks, key = { it.id }) { task ->
                        TaskCard(
                            task = task,
                            onToggleComplete = viewModel::toggleComplete,
                            onClick = { onTaskClick(task.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(
    totalTasks: Int,
    completed: Int,
    remaining: Int,
    progressPercent: Int,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = SpaceMD, vertical = SpaceSM)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .padding(SpaceMD),
        verticalArrangement = Arrangement.spacedBy(SpaceXS)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.BarChart,
                    contentDescription = "Daily Overview",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(SpaceMD)
                )
                Spacer(modifier = Modifier.width(SpaceXS))
                Text(
                    text = "Daily Overview",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = "$progressPercent% Completed",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            MetricPill(
                label = "Total Tasks",
                value = totalTasks.toString(),
                modifier = Modifier.weight(1f),
                isSecondary = false
            )
            MetricPill(
                label = "Completed",
                value = completed.toString(),
                modifier = Modifier.weight(1f),
                isSecondary = true
            )
            MetricPill(
                label = "Remaining",
                value = remaining.toString(),
                modifier = Modifier.weight(1f),
                isSecondary = false
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(MaterialTheme.shapes.small)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(((progressPercent * 100).toFloat() / 100f))
                    .height(8.dp)
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                if (progressPercent > 0) {
                    Text(
                        text = "$progressPercent%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricPill(
    label: String,
    value: String,
    isSecondary: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .background(if (isSecondary) MaterialTheme.colorScheme.secondaryContainer
            else MaterialTheme.colorScheme.surfaceContainerHighest)
            .padding(horizontal = SpaceMD, vertical = SpaceXS),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = if (isSecondary) MaterialTheme.colorScheme.onSecondaryContainer
            else MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(SpaceXS))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (isSecondary) MaterialTheme.colorScheme.onSecondaryContainer
            else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
