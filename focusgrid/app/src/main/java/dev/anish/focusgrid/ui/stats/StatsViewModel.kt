package dev.anish.focusgrid.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.anish.focusgrid.data.repo.PlannerRepository
import dev.anish.focusgrid.domain.Analytics
import dev.anish.focusgrid.domain.RecurrenceEngine
import dev.anish.focusgrid.domain.RecurrenceRule
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import javax.inject.Inject

data class StatsUiState(
    val completionRateThisWeek: Double = 0.0,
    val focusMinutesPerDay: Map<LocalDate, Long> = emptyMap(),
    val totalSessions: Int = 0,
    val totalFocusMinutes: Long = 0L,
)

@HiltViewModel
class StatsViewModel @Inject constructor(
    private val repository: PlannerRepository,
) : ViewModel() {

    private val today = LocalDate.now()
    private val weekStart = today.minusDays(6)

    val uiState: StateFlow<StatsUiState> = combine(
        repository.observeAllRoutines(),
        repository.observeCompletionsInRange(weekStart, today),
        repository.observeSessionSpans(7, today),
        repository.observeAllSessions(),
    ) { routines, completions, sessionSpans, allSessions ->
        // Compute completion rate: due occurrences in last 7 days vs completed
        var dueCount = 0
        for (routine in routines) {
            val rule = RecurrenceRule.decode(routine.rule)
            val anchor = LocalDate.ofEpochDay(routine.anchorDate)
            for (i in 0..6) {
                val date = weekStart.plusDays(i.toLong())
                if (RecurrenceEngine.occursOn(rule, anchor, date)) {
                    dueCount++
                }
            }
        }
        val completedRoutineCount = completions.size

        val completionRate = Analytics.completionRate(dueCount, completedRoutineCount)
        val focusMap = Analytics.focusMinutesPerDay(sessionSpans, 7, today)
        val totalMinutes = focusMap.values.sum()

        StatsUiState(
            completionRateThisWeek = completionRate,
            focusMinutesPerDay = focusMap,
            totalSessions = allSessions.size,
            totalFocusMinutes = totalMinutes,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StatsUiState(),
    )
}
