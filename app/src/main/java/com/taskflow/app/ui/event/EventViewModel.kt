package com.taskflow.app.ui.event

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.taskflow.app.data.model.Task
import com.taskflow.app.data.repository.TaskRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

data class EventUiState(
    val isLoading: Boolean = false,
    val dayTitle: String = "",
    val dayTasks: List<Task> = emptyList(),
    val monthTasks: List<Task> = emptyList(),
    val month: Int = Calendar.getInstance().get(Calendar.MONTH),
    val year: Int = Calendar.getInstance().get(Calendar.YEAR),
    val selectedDay: Int = Calendar.getInstance().get(Calendar.DAY_OF_MONTH),
    val error: String? = null
)

class EventViewModel(
    private val taskRepository: TaskRepository
) : ViewModel() {

    private var _currentMonth: Int = 0
    private var _currentYear: Int = 0
    private var _currentDay: Int = 0

    val currentMonth: Int
        get() = _currentMonth
    val currentYear: Int
        get() = _currentYear
    val currentDay: Int
        get() = _currentDay

    private val _uiState = MutableStateFlow<EventUiState>(EventUiState(isLoading = true))
    val uiState = _uiState.asStateFlow()

    init {
        val calendar = Calendar.getInstance()
        _currentYear = calendar.get(Calendar.YEAR)
        _currentMonth = calendar.get(Calendar.MONTH)
        _currentDay = calendar.get(Calendar.DAY_OF_MONTH)
    }

    fun loadEvents() {
        viewModelScope.launch {
            try {
                _uiState.value = EventUiState(
                    isLoading = true,
                    month = _currentMonth,
                    year = _currentYear,
                    selectedDay = _currentDay
                )
                val tasks = taskRepository.getAllTasks().first()
                val dayTasks = filterTasksForCurrentDay(tasks)
                val monthTasks = filterTasksForCurrentMonth(tasks)
                _uiState.value = EventUiState(
                    dayTasks = dayTasks,
                    monthTasks = monthTasks,
                    dayTitle = getDayTitleInternal(),
                    month = _currentMonth,
                    year = _currentYear,
                    selectedDay = _currentDay,
                    isLoading = false
                )
            } catch (e: Exception) {
                _uiState.value = EventUiState(
                    error = e.message ?: "Unknown error",
                    month = _currentMonth,
                    year = _currentYear,
                    selectedDay = _currentDay,
                    isLoading = false
                )
            }
        }
    }

    private fun filterTasksForCurrentDay(tasks: List<Task>): List<Task> {
        val calendar = Calendar.getInstance()
        calendar.set(_currentYear, _currentMonth, _currentDay, 0, 0, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        val startOfDay = calendar.timeInMillis

        calendar.set(_currentYear, _currentMonth, _currentDay + 1, 0, 0, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        val endOfDay = calendar.timeInMillis

        return tasks.filter { task ->
            task.dueDate != null && task.dueDate >= startOfDay && task.dueDate < endOfDay
        }.sortedBy { it.dueDate }
    }

    private fun filterTasksForCurrentMonth(tasks: List<Task>): List<Task> {
        val calendar = Calendar.getInstance()
        calendar.set(_currentYear, _currentMonth, 1, 0, 0, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        val startOfMonth = calendar.timeInMillis

        calendar.set(
            _currentYear,
            _currentMonth,
            calendar.getActualMaximum(Calendar.DAY_OF_MONTH) + 1,
            0, 0, 0
        )
        calendar.set(Calendar.MILLISECOND, 0)
        val startOfNextMonth = calendar.timeInMillis

        return tasks.filter { task ->
            task.dueDate != null && task.dueDate >= startOfMonth && task.dueDate < startOfNextMonth
        }.sortedBy { it.dueDate }
    }

    /** Pilih tanggal pada bulan yang sedang ditampilkan (tanpa mengganti bulan). */
    fun selectDay(day: Int) {
        val calendar = Calendar.getInstance()
        calendar.set(_currentYear, _currentMonth, 1)
        val maxDay = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
        _currentDay = day.coerceIn(1, maxDay)
        loadEvents()
    }

    private fun getDayTitleInternal(): String {
        val calendar = Calendar.getInstance()
        calendar.set(_currentYear, _currentMonth, _currentDay)
        val dayOfWeek = calendar.getDisplayName(Calendar.DAY_OF_WEEK, Calendar.SHORT, Locale.getDefault())
        val month = calendar.getDisplayName(Calendar.MONTH, Calendar.SHORT, Locale.getDefault())
        return "$dayOfWeek, ${calendar.get(Calendar.DATE)} $month ${calendar.get(Calendar.YEAR)}"
    }

    fun prevMonth() = shiftMonth(-1)

    fun nextMonth() = shiftMonth(1)

    private fun shiftMonth(delta: Int) {
        val previousDay = _currentDay
        val calendar = Calendar.getInstance()
        // Set ke tanggal 1 dulu: tanggal 31 di bulan pendek bisa ter-normalisasi
        // ke bulan berikutnya saat add(MONTH) dan membuat bulan terasa "tidak jalan".
        calendar.set(_currentYear, _currentMonth, 1)
        calendar.add(Calendar.MONTH, delta)
        _currentYear = calendar.get(Calendar.YEAR)
        _currentMonth = calendar.get(Calendar.MONTH)
        _currentDay = previousDay.coerceAtMost(calendar.getActualMaximum(Calendar.DAY_OF_MONTH))
        loadEvents()
    }

    /** Kembali ke bulan dan hari ini (bukan sekadar reload data). */
    fun goToToday() {
        val today = Calendar.getInstance()
        _currentYear = today.get(Calendar.YEAR)
        _currentMonth = today.get(Calendar.MONTH)
        _currentDay = today.get(Calendar.DAY_OF_MONTH)
        loadEvents()
    }

    fun refresh() {
        loadEvents()
    }

    fun getDayTitle(): String {
        return getDayTitleInternal()
    }
}
