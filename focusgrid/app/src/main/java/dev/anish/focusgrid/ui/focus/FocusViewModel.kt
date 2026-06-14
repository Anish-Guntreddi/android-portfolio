package dev.anish.focusgrid.ui.focus

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.anish.focusgrid.data.db.FocusSessionEntity
import dev.anish.focusgrid.data.db.RoutineEntity
import dev.anish.focusgrid.data.repo.PlannerRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class FocusUiState(
    val isRunning: Boolean = false,
    val elapsedSeconds: Long = 0L,
    val label: String = "",
    val selectedRoutineId: Long? = null,
    val routines: List<RoutineEntity> = emptyList(),
    val todaySessions: List<FocusSessionEntity> = emptyList(),
)

@HiltViewModel
class FocusViewModel @Inject constructor(
    private val repository: PlannerRepository,
) : ViewModel() {

    private val _timerState = MutableStateFlow(
        TimerState(isRunning = false, elapsedSeconds = 0L, startedAtMillis = null)
    )
    private val _label = MutableStateFlow("")
    private val _selectedRoutineId = MutableStateFlow<Long?>(null)

    private data class TimerState(
        val isRunning: Boolean,
        val elapsedSeconds: Long,
        val startedAtMillis: Long?,
    )

    private val todayStartMillis: Long
        get() {
            val today = LocalDate.now()
            return today.toEpochDay() * 86_400_000L
        }

    private val todayEndMillis: Long
        get() {
            val today = LocalDate.now()
            return today.plusDays(1).toEpochDay() * 86_400_000L - 1
        }

    val uiState: StateFlow<FocusUiState> = combine(
        _timerState,
        _label,
        _selectedRoutineId,
        repository.observeAllRoutines(),
        repository.observeSessionsInRange(todayStartMillis, todayEndMillis),
    ) { timer, label, routineId, routines, sessions ->
        FocusUiState(
            isRunning = timer.isRunning,
            elapsedSeconds = timer.elapsedSeconds,
            label = label,
            selectedRoutineId = routineId,
            routines = routines,
            todaySessions = sessions,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FocusUiState(),
    )

    fun start() {
        _timerState.value = TimerState(
            isRunning = true,
            elapsedSeconds = 0L,
            startedAtMillis = System.currentTimeMillis(),
        )
    }

    fun tick() {
        val current = _timerState.value
        if (!current.isRunning) return
        _timerState.value = current.copy(elapsedSeconds = current.elapsedSeconds + 1)
    }

    fun stop() {
        val current = _timerState.value
        if (!current.isRunning) return
        val durationMinutes = current.elapsedSeconds / 60
        val startedAt = current.startedAtMillis ?: System.currentTimeMillis()
        _timerState.value = TimerState(isRunning = false, elapsedSeconds = 0L, startedAtMillis = null)

        if (durationMinutes >= 1) {
            viewModelScope.launch {
                repository.saveFocusSession(
                    FocusSessionEntity(
                        label = _label.value.ifBlank { "Focus session" },
                        startedAt = startedAt,
                        durationMinutes = durationMinutes,
                        routineId = _selectedRoutineId.value,
                    )
                )
            }
        }
    }

    fun setLabel(label: String) {
        _label.value = label
    }

    fun selectRoutine(routineId: Long?) {
        _selectedRoutineId.value = routineId
    }
}
