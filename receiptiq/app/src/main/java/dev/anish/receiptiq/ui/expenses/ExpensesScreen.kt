package dev.anish.receiptiq.ui.expenses

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.anish.receiptiq.domain.Category
import dev.anish.receiptiq.domain.ExpenseItem
import dev.anish.receiptiq.ui.theme.ReceiptIQTheme
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.launch

@Composable
fun ExpensesRoute(
    innerPadding: PaddingValues,
    onNavigateToCapture: () -> Unit,
    viewModel: ExpensesViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(state.snackbarMessage) {
        val message = state.snackbarMessage
        if (message != null) {
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = "Undo",
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.undoDelete()
            }
            viewModel.clearSnackbar()
        }
    }

    ExpensesContent(
        state = state,
        snackbarHostState = snackbarHostState,
        innerPadding = innerPadding,
        onPreviousMonth = viewModel::previousMonth,
        onNextMonth = viewModel::nextMonth,
        onDeleteExpense = viewModel::deleteExpense,
        onNavigateToCapture = onNavigateToCapture,
        onExportCsv = {
            scope.launch {
                try {
                    val file = viewModel.buildCsvFile()
                    val uri: Uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        file,
                    )
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/csv"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Export CSV"))
                } catch (e: Exception) {
                    snackbarHostState.showSnackbar("Export failed: ${e.message}")
                }
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpensesContent(
    state: ExpensesUiState,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    innerPadding: PaddingValues = PaddingValues(),
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onDeleteExpense: (ExpenseItem) -> Unit,
    onNavigateToCapture: () -> Unit,
    onExportCsv: () -> Unit,
) {
    var showOverflowMenu by remember { mutableStateOf(false) }

    val monthName = state.selectedMonth.month.getDisplayName(TextStyle.FULL, Locale.getDefault())
    val year = state.selectedMonth.year

    // Group expenses by epoch day (descending date)
    val grouped = state.expenses
        .sortedByDescending { it.dateEpochDay }
        .groupBy { it.dateEpochDay }
        .entries
        .sortedByDescending { it.key }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Expenses") },
                actions = {
                    Box {
                        IconButton(onClick = { showOverflowMenu = true }) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = "More options",
                            )
                        }
                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("Export CSV") },
                                onClick = {
                                    showOverflowMenu = false
                                    onExportCsv()
                                },
                            )
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onNavigateToCapture) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Add expense",
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { scaffoldPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(scaffoldPadding)
                .padding(bottom = innerPadding.calculateBottomPadding()),
        ) {
            // Month selector row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                IconButton(onClick = onPreviousMonth) {
                    Icon(
                        imageVector = Icons.Filled.ChevronLeft,
                        contentDescription = "Previous month",
                    )
                }
                Text(
                    text = "$monthName $year",
                    style = MaterialTheme.typography.titleMedium,
                )
                IconButton(onClick = onNextMonth) {
                    Icon(
                        imageVector = Icons.Filled.ChevronRight,
                        contentDescription = "Next month",
                    )
                }
            }

            HorizontalDivider()

            if (grouped.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    Text(
                        text = "No expenses for $monthName $year",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(vertical = 8.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    grouped.forEach { (epochDay, dayExpenses) ->
                        val date = LocalDate.ofEpochDay(epochDay)
                        val dayLabel = date.format(
                            java.time.format.DateTimeFormatter.ofPattern("EEE, MMM d")
                        )
                        item(key = "header-$epochDay") {
                            Text(
                                text = dayLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                            )
                        }
                        items(dayExpenses, key = { it.id }) { expense ->
                            SwipeableExpenseRow(
                                expense = expense,
                                onDelete = { onDeleteExpense(expense) },
                            )
                        }
                        item(key = "divider-$epochDay") {
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableExpenseRow(
    expense: ExpenseItem,
    onDelete: () -> Unit,
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onDelete()
                true
            } else {
                false
            }
        },
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            // Red background shown during swipe
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Text(
                    text = "Delete",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        },
    ) {
        val dollars = expense.totalCents / 100L
        val cents = expense.totalCents % 100L
        val totalStr = "$${dollars}.${cents.toString().padStart(2, '0')}"

        ListItem(
            headlineContent = { Text(expense.merchant) },
            supportingContent = { Text(expense.category.name.lowercase().replaceFirstChar { it.uppercase() }) },
            trailingContent = { Text(totalStr, style = MaterialTheme.typography.bodyLarge) },
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ExpensesContentPreview() {
    val now = YearMonth.now()
    val today = LocalDate.now()
    val sampleExpenses = listOf(
        ExpenseItem(
            id = 1L,
            merchant = "Trader Joe's",
            dateEpochDay = today.toEpochDay(),
            totalCents = 743L,
            category = Category.GROCERIES,
        ),
        ExpenseItem(
            id = 2L,
            merchant = "Starbucks",
            dateEpochDay = today.minusDays(1).toEpochDay(),
            totalCents = 550L,
            category = Category.DINING,
        ),
    )
    ReceiptIQTheme {
        ExpensesContent(
            state = ExpensesUiState(selectedMonth = now, expenses = sampleExpenses),
            onPreviousMonth = {},
            onNextMonth = {},
            onDeleteExpense = {},
            onNavigateToCapture = {},
            onExportCsv = {},
        )
    }
}
