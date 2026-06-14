package dev.anish.receiptiq.ui.expenses

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.anish.receiptiq.data.repo.ExpenseRepository
import dev.anish.receiptiq.domain.CsvBuilder
import dev.anish.receiptiq.domain.ExpenseItem
import java.io.File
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

data class ExpensesUiState(
    val selectedMonth: YearMonth = YearMonth.now(),
    val expenses: List<ExpenseItem> = emptyList(),
    val pendingDeleteItem: ExpenseItem? = null,
    val snackbarMessage: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ExpensesViewModel @Inject constructor(
    private val repository: ExpenseRepository,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _selectedMonth = MutableStateFlow(YearMonth.now())
    private val _extras = MutableStateFlow(
        Extras(pendingDeleteItem = null, snackbarMessage = null)
    )

    private data class Extras(
        val pendingDeleteItem: ExpenseItem?,
        val snackbarMessage: String?,
    )

    private val expensesFlow = _selectedMonth.flatMapLatest { month ->
        repository.expensesForMonth(month)
    }

    val uiState: StateFlow<ExpensesUiState> = combine(
        _selectedMonth,
        expensesFlow,
        _extras,
    ) { month, expenses, extras ->
        ExpensesUiState(
            selectedMonth = month,
            expenses = expenses,
            pendingDeleteItem = extras.pendingDeleteItem,
            snackbarMessage = extras.snackbarMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ExpensesUiState(),
    )

    fun previousMonth() {
        _selectedMonth.update { it.minusMonths(1) }
    }

    fun nextMonth() {
        _selectedMonth.update { it.plusMonths(1) }
    }

    fun deleteExpense(item: ExpenseItem) {
        viewModelScope.launch {
            repository.delete(item.id)
            _extras.update { it.copy(pendingDeleteItem = item, snackbarMessage = "Expense deleted") }
        }
    }

    fun undoDelete() {
        val item = _extras.value.pendingDeleteItem ?: return
        viewModelScope.launch {
            repository.save(item)
            _extras.update { it.copy(pendingDeleteItem = null, snackbarMessage = null) }
        }
    }

    fun clearSnackbar() {
        _extras.update { it.copy(snackbarMessage = null) }
    }

    /** Builds the CSV file for the current month and returns it. */
    suspend fun buildCsvFile(): File {
        val month = _selectedMonth.value
        val expenses = repository.expensesForMonth(month)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = emptyList(),
            ).value

        val csv = CsvBuilder.build(expenses)
        val dir = File(context.filesDir, "exports")
        dir.mkdirs()
        val label = "${month.year}-${month.monthValue.toString().padStart(2, '0')}"
        val file = File(dir, "expenses-$label.csv")
        file.writeText(csv)
        return file
    }
}
