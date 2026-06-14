package dev.anish.receiptiq.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.anish.receiptiq.data.repo.ExpenseRepository
import dev.anish.receiptiq.domain.BudgetStatus
import dev.anish.receiptiq.domain.Category
import dev.anish.receiptiq.domain.ExpenseMath
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StatsUiState(
    val selectedMonth: YearMonth = YearMonth.now(),
    val monthTotalCents: Long = 0L,
    val budgetCents: Long = 0L,
    val budgetStatus: BudgetStatus = BudgetStatus.UNDER,
    val categoryTotals: Map<Category, Long> = emptyMap(),
    val budgetInput: String = "",
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class StatsViewModel @Inject constructor(
    private val repository: ExpenseRepository,
) : ViewModel() {

    private val _selectedMonth = MutableStateFlow(YearMonth.now())
    private val _budgetInput = MutableStateFlow("")

    private val expensesFlow = _selectedMonth.flatMapLatest { month ->
        repository.expensesForMonth(month)
    }

    val uiState: StateFlow<StatsUiState> = combine(
        _selectedMonth,
        expensesFlow,
        repository.budgetFlow(),
        _budgetInput,
    ) { month, expenses, budget, budgetInput ->
        val total = ExpenseMath.monthTotalCents(expenses, month)
        val catTotals = ExpenseMath.monthlyTotals(expenses, month)
        StatsUiState(
            selectedMonth = month,
            monthTotalCents = total,
            budgetCents = budget,
            budgetStatus = ExpenseMath.budgetStatus(total, budget),
            categoryTotals = catTotals,
            budgetInput = budgetInput.ifBlank { if (budget > 0) "%.2f".format(budget / 100.0) else "" },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StatsUiState(),
    )

    fun onBudgetInputChange(value: String) {
        _budgetInput.update { value }
    }

    fun saveBudget() {
        val cents = _budgetInput.value.toDoubleOrNull()?.let { (it * 100).toLong() } ?: return
        viewModelScope.launch {
            repository.setBudget(cents)
            _budgetInput.update { "" }
        }
    }
}
