package dev.anish.macrolens.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.anish.macrolens.data.repo.LogEntryWithFood
import dev.anish.macrolens.data.repo.NutritionRepository
import dev.anish.macrolens.domain.LoggedPortion
import dev.anish.macrolens.domain.MacroMath
import dev.anish.macrolens.domain.MacroProgress
import dev.anish.macrolens.domain.Macros
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TodayUiState(
    val date: LocalDate = LocalDate.now(),
    val mealSections: Map<String, List<LogEntryWithFood>> = emptyMap(),
    val totals: Macros = Macros.ZERO,
    val goals: Macros = Macros.ZERO,
    val progress: MacroProgress = MacroProgress(0.0, 0.0, 0.0, 0.0),
)

private val MEAL_ORDER = listOf("BREAKFAST", "LUNCH", "DINNER", "SNACK")

@HiltViewModel
class TodayViewModel @Inject constructor(
    private val repo: NutritionRepository,
) : ViewModel() {

    private val today = LocalDate.now()

    val uiState: StateFlow<TodayUiState> = combine(
        repo.dayEntries(today),
        repo.goals(),
    ) { entries, goals ->
        val portions = entries.map { LoggedPortion(it.food, it.entry.grams) }
        val totals = MacroMath.dayTotals(portions)
        val progress = MacroMath.goalProgress(totals, goals)
        val mealSections = MEAL_ORDER
            .associateWith { meal -> entries.filter { it.entry.meal == meal } }
            .filterValues { it.isNotEmpty() }
        TodayUiState(
            date = today,
            mealSections = mealSections,
            totals = totals,
            goals = goals,
            progress = progress,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TodayUiState(),
    )

    fun editEntryGrams(entryId: Long, grams: Double) {
        viewModelScope.launch { repo.editEntryGrams(entryId, grams) }
    }

    fun deleteEntry(entryId: Long) {
        viewModelScope.launch { repo.deleteEntry(entryId) }
    }
}
