package dev.anish.focusgrid.ui.agenda

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.anish.focusgrid.data.db.TaskEntity
import dev.anish.focusgrid.data.repo.AgendaItem
import dev.anish.focusgrid.data.repo.PlannerRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class AgendaUiState(
    val selectedDate: LocalDate = LocalDate.now(),
    val items: List<AgendaItem> = emptyList(),
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AgendaViewModel @Inject constructor(
    private val repository: PlannerRepository,
) : ViewModel() {

    private val _selectedDate = MutableStateFlow(LocalDate.now())

    val uiState: StateFlow<AgendaUiState> = _selectedDate
        .flatMapLatest { date ->
            combine(
                kotlinx.coroutines.flow.flowOf(date),
                repository.agenda(date),
            ) { d, items ->
                AgendaUiState(selectedDate = d, items = items)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AgendaUiState(),
        )

    fun selectDate(date: LocalDate) {
        _selectedDate.value = date
    }

    fun toggleTaskDone(taskId: Long) {
        viewModelScope.launch {
            repository.toggleTaskDone(taskId)
        }
    }

    fun toggleRoutineCompletion(routineId: Long, date: LocalDate, isCurrentlyCompleted: Boolean) {
        viewModelScope.launch {
            repository.setRoutineCompleted(routineId, date, !isCurrentlyCompleted)
        }
    }

    fun createTask(title: String, dueDate: LocalDate?, notes: String?) {
        viewModelScope.launch {
            repository.insertTask(
                TaskEntity(
                    title = title,
                    dueDate = dueDate?.toEpochDay(),
                    notes = notes?.takeIf { it.isNotBlank() },
                    createdAt = System.currentTimeMillis(),
                )
            )
        }
    }
}
