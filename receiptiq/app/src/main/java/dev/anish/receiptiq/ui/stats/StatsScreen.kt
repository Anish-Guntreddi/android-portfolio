package dev.anish.receiptiq.ui.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.anish.receiptiq.domain.BudgetStatus
import dev.anish.receiptiq.domain.Category
import dev.anish.receiptiq.ui.theme.ReceiptIQTheme
import java.time.YearMonth

@Composable
fun StatsRoute(
    innerPadding: PaddingValues,
    viewModel: StatsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    StatsContent(
        state = state,
        innerPadding = innerPadding,
        onBudgetInputChange = viewModel::onBudgetInputChange,
        onSaveBudget = viewModel::saveBudget,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsContent(
    state: StatsUiState,
    innerPadding: PaddingValues = PaddingValues(),
    onBudgetInputChange: (String) -> Unit,
    onSaveBudget: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Stats") })
        },
    ) { scaffoldPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(scaffoldPadding)
                .padding(bottom = innerPadding.calculateBottomPadding())
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            val monthStr = state.selectedMonth.let { ym ->
                "${ym.month.name.lowercase().replaceFirstChar { it.uppercase() }} ${ym.year}"
            }

            // Month total card
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = monthStr,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    val totalStr = "$${state.monthTotalCents / 100}.${(state.monthTotalCents % 100).toString().padStart(2, '0')}"
                    val budgetStr = if (state.budgetCents > 0) {
                        "$${state.budgetCents / 100}.${(state.budgetCents % 100).toString().padStart(2, '0')}"
                    } else "no budget set"
                    Text(
                        text = "$totalStr of $budgetStr",
                        style = MaterialTheme.typography.headlineMedium,
                    )
                }
            }

            // Budget status banner
            when (state.budgetStatus) {
                BudgetStatus.NEAR -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFFFF8F00).copy(alpha = 0.15f),
                        ),
                    ) {
                        Text(
                            text = "Approaching budget",
                            color = Color(0xFFE65100),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
                BudgetStatus.OVER -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                        ),
                    ) {
                        Text(
                            text = "Over budget",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
                BudgetStatus.UNDER -> { /* no banner */ }
            }

            // Per-category horizontal bars
            if (state.categoryTotals.isNotEmpty()) {
                Text(
                    text = "By category",
                    style = MaterialTheme.typography.titleMedium,
                )
                val maxCents = state.categoryTotals.values.maxOrNull() ?: 1L
                val barColor = MaterialTheme.colorScheme.primary

                state.categoryTotals.entries
                    .sortedByDescending { it.value }
                    .forEach { (category, cents) ->
                        val label = category.name.lowercase().replaceFirstChar { it.uppercase() }
                        val amtStr = "$${cents / 100}.${(cents % 100).toString().padStart(2, '0')}"
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(text = label, style = MaterialTheme.typography.bodyMedium)
                                Text(text = amtStr, style = MaterialTheme.typography.bodyMedium)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(12.dp),
                            ) {
                                val fraction = if (maxCents > 0) cents.toFloat() / maxCents.toFloat() else 0f
                                val barWidth = size.width * fraction
                                drawRect(
                                    color = barColor,
                                    topLeft = Offset.Zero,
                                    size = Size(barWidth, size.height),
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
            }

            // Budget editor
            Text(
                text = "Monthly budget",
                style = MaterialTheme.typography.titleMedium,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = state.budgetInput,
                    onValueChange = onBudgetInputChange,
                    label = { Text("Budget ($)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = onSaveBudget,
                    enabled = state.budgetInput.toDoubleOrNull() != null,
                ) {
                    Text("Save")
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun StatsContentPreview() {
    ReceiptIQTheme {
        StatsContent(
            state = StatsUiState(
                selectedMonth = YearMonth.now(),
                monthTotalCents = 30_000L,
                budgetCents = 50_000L,
                budgetStatus = BudgetStatus.NEAR,
                categoryTotals = mapOf(
                    Category.GROCERIES to 12_000L,
                    Category.DINING to 8_000L,
                    Category.TRANSPORT to 10_000L,
                ),
                budgetInput = "500.00",
            ),
            onBudgetInputChange = {},
            onSaveBudget = {},
        )
    }
}
