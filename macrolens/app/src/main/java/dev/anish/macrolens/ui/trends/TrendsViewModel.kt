package dev.anish.macrolens.ui.trends

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.anish.macrolens.data.repo.NutritionRepository
import dev.anish.macrolens.domain.MacroMath
import dev.anish.macrolens.domain.Macros
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class TrendsUiState(
    val series: List<Pair<LocalDate, Macros>> = emptyList(),
    val goals: Macros = Macros.ZERO,
    val weekTotalKcal: Double = 0.0,
    val dailyAvgKcal: Double = 0.0,
)

@HiltViewModel
class TrendsViewModel @Inject constructor(
    repo: NutritionRepository,
) : ViewModel() {

    private val today = LocalDate.now()

    val uiState: StateFlow<TrendsUiState> = combine(
        repo.weekMacros(today),
        repo.goals(),
    ) { byDay, goals ->
        val series = MacroMath.weeklySeries(byDay, today)
        val weekTotalKcal = series.sumOf { it.second.kcal }
        val dailyAvgKcal = weekTotalKcal / 7.0
        TrendsUiState(
            series = series,
            goals = goals,
            weekTotalKcal = weekTotalKcal,
            dailyAvgKcal = dailyAvgKcal,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TrendsUiState(),
    )
}
