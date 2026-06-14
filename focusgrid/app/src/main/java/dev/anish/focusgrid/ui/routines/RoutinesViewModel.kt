package dev.anish.focusgrid.ui.routines

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.anish.focusgrid.data.db.RoutineEntity
import dev.anish.focusgrid.data.reminder.ReminderScheduler
import dev.anish.focusgrid.data.repo.PlannerRepository
import dev.anish.focusgrid.domain.RecurrenceEngine
import dev.anish.focusgrid.domain.RecurrenceRule
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import javax.inject.Inject

data class RoutineUiItem(
    val entity: RoutineEntity,
    val ruleText: String,
    val nextOccurrence: LocalDate?,
)

data class RoutinesUiState(
    val routines: List<RoutineUiItem> = emptyList(),
)

@HiltViewModel
class RoutinesViewModel @Inject constructor(
    private val repository: PlannerRepository,
    private val reminderScheduler: ReminderScheduler,
) : ViewModel() {

    private val _today = MutableStateFlow(LocalDate.now())

    val uiState: StateFlow<RoutinesUiState> = combine(
        repository.observeAllRoutines(),
        _today,
    ) { routines, today ->
        RoutinesUiState(
            routines = routines.map { entity ->
                val rule = RecurrenceRule.decode(entity.rule)
                val anchor = LocalDate.ofEpochDay(entity.anchorDate)
                val next = RecurrenceEngine.nextOccurrences(rule, anchor, today, 1).firstOrNull()
                RoutineUiItem(
                    entity = entity,
                    ruleText = ruleText(rule),
                    nextOccurrence = next,
                )
            }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RoutinesUiState(),
    )

    fun createRoutine(title: String, rule: RecurrenceRule, anchorDate: LocalDate) {
        viewModelScope.launch {
            repository.insertRoutine(
                RoutineEntity(
                    title = title,
                    rule = rule.encode(),
                    anchorDate = anchorDate.toEpochDay(),
                    reminderHour = null,
                    createdAt = System.currentTimeMillis(),
                )
            )
        }
    }

    fun setReminder(routineId: Long, hour: Int?) {
        viewModelScope.launch {
            val entity = repository.getRoutineById(routineId) ?: return@launch
            val updated = entity.copy(reminderHour = hour)
            repository.updateRoutine(updated)
            if (hour != null) {
                reminderScheduler.schedule(updated)
            } else {
                reminderScheduler.cancel(routineId)
            }
        }
    }

    fun deleteRoutine(routineId: Long) {
        viewModelScope.launch {
            reminderScheduler.cancel(routineId)
            repository.deleteRoutine(routineId)
        }
    }

    private fun ruleText(rule: RecurrenceRule): String = when (rule) {
        is RecurrenceRule.Daily -> if (rule.interval == 1) "Every day" else "Every ${rule.interval} days"
        is RecurrenceRule.Weekly -> {
            val dayNames = rule.days
                .sortedBy { it.value }
                .joinToString(", ") { it.name.take(3).lowercase().replaceFirstChar { c -> c.uppercase() } }
            "Weekly on $dayNames"
        }
        is RecurrenceRule.Monthly -> "Monthly on day ${rule.dayOfMonth}"
    }
}
