package dev.anish.macrolens.ui.today

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.anish.macrolens.data.db.LogEntryEntity
import dev.anish.macrolens.data.repo.LogEntryWithFood
import dev.anish.macrolens.domain.Food
import dev.anish.macrolens.domain.LoggedPortion
import dev.anish.macrolens.domain.MacroMath
import dev.anish.macrolens.domain.MacroProgress
import dev.anish.macrolens.domain.Macros
import dev.anish.macrolens.ui.theme.MacroLensTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun TodayRoute(
    innerPadding: PaddingValues,
    onNavigateToScan: () -> Unit,
    viewModel: TodayViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    TodayContent(
        state = state,
        innerPadding = innerPadding,
        onNavigateToScan = onNavigateToScan,
        onEditEntryGrams = viewModel::editEntryGrams,
        onDeleteEntry = viewModel::deleteEntry,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayContent(
    state: TodayUiState,
    innerPadding: PaddingValues = PaddingValues(),
    onNavigateToScan: () -> Unit,
    onEditEntryGrams: (Long, Double) -> Unit,
    onDeleteEntry: (Long) -> Unit,
) {
    // Entry selected for edit-grams dialog
    var editEntry by remember { mutableStateOf<LogEntryWithFood?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Today") })
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onNavigateToScan) {
                Icon(imageVector = Icons.Filled.Add, contentDescription = "Scan food")
            }
        },
    ) { scaffoldPadding ->
        LazyColumn(
            contentPadding = PaddingValues(
                top = scaffoldPadding.calculateTopPadding() + 8.dp,
                bottom = scaffoldPadding.calculateBottomPadding() + innerPadding.calculateBottomPadding() + 8.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            // Date header
            item {
                Text(
                    text = state.date.format(DateTimeFormatter.ofPattern("EEEE, MMMM d")),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }

            // Macro progress bars
            item {
                MacroProgressCard(
                    totals = state.totals,
                    goals = state.goals,
                    progress = state.progress,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }

            // Meal sections
            state.mealSections.forEach { (meal, entries) ->
                item(key = "meal-$meal") {
                    Text(
                        text = meal.lowercase().replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    )
                }
                items(entries, key = { it.entry.id }) { ewf ->
                    SwipeableEntryRow(
                        ewf = ewf,
                        onTap = { editEntry = ewf },
                        onDelete = { onDeleteEntry(ewf.entry.id) },
                    )
                }
            }

            if (state.mealSections.isEmpty()) {
                item {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                    ) {
                        Text(
                            text = "No entries yet. Tap + to log food.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    // Edit grams dialog
    editEntry?.let { ewf ->
        EditGramsDialog(
            currentGrams = ewf.entry.grams,
            foodName = ewf.food.name,
            onDismiss = { editEntry = null },
            onSave = { grams ->
                onEditEntryGrams(ewf.entry.id, grams)
                editEntry = null
            },
        )
    }
}

@Composable
private fun MacroProgressCard(
    totals: Macros,
    goals: Macros,
    progress: MacroProgress,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        MacroProgressRow(
            label = "Calories",
            value = totals.kcal,
            goal = goals.kcal,
            fraction = progress.kcalFraction,
            unit = "kcal",
        )
        MacroProgressRow(
            label = "Protein",
            value = totals.protein,
            goal = goals.protein,
            fraction = progress.proteinFraction,
            unit = "g",
        )
        MacroProgressRow(
            label = "Carbs",
            value = totals.carbs,
            goal = goals.carbs,
            fraction = progress.carbsFraction,
            unit = "g",
        )
        MacroProgressRow(
            label = "Fat",
            value = totals.fat,
            goal = goals.fat,
            fraction = progress.fatFraction,
            unit = "g",
        )
    }
}

@Composable
private fun MacroProgressRow(
    label: String,
    value: Double,
    goal: Double,
    fraction: Double,
    unit: String,
) {
    val over = fraction > 1.0
    val trackColor = if (over) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = "%.0f / %.0f %s".format(value, goal, unit),
                style = MaterialTheme.typography.bodyMedium,
                color = if (over) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            )
        }
        LinearProgressIndicator(
            progress = { fraction.coerceAtMost(1.0).toFloat() },
            modifier = Modifier.fillMaxWidth(),
            color = trackColor,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableEntryRow(
    ewf: LogEntryWithFood,
    onTap: () -> Unit,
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
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "Delete",
                    tint = MaterialTheme.colorScheme.error,
                )
            }
        },
    ) {
        val portionKcal = MacroMath.portionMacros(
            LoggedPortion(ewf.food, ewf.entry.grams)
        ).kcal

        ListItem(
            headlineContent = { Text(ewf.food.name) },
            supportingContent = {
                Text("%.0f g  ·  %.0f kcal".format(ewf.entry.grams, portionKcal))
            },
            modifier = Modifier.clickable { onTap() },
        )
    }
}

@Composable
private fun EditGramsDialog(
    currentGrams: Double,
    foodName: String,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit,
) {
    var text by remember {
        mutableStateOf(currentGrams.toBigDecimal().stripTrailingZeros().toPlainString())
    }
    val parsed = text.toDoubleOrNull()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit portion") },
        text = {
            Column {
                Text(
                    text = foodName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Grams") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { parsed?.let { onSave(it) } },
                enabled = parsed != null && parsed > 0,
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

// ── Preview ───────────────────────────────────────────────────────────────────

@Preview(showBackground = true)
@Composable
private fun TodayContentPreview() {
    val food = Food(
        barcode = "3017624010701",
        name = "Nutella",
        brand = "Ferrero",
        kcalPer100g = 539.0,
        proteinPer100g = 6.3,
        carbsPer100g = 57.5,
        fatPer100g = 30.9,
        servingGrams = 15.0,
    )
    val entry = LogEntryEntity(
        id = 1L,
        foodBarcode = food.barcode,
        dateEpochDay = LocalDate.now().toEpochDay(),
        grams = 15.0,
        meal = "BREAKFAST",
        createdAt = System.currentTimeMillis(),
    )
    val ewf = LogEntryWithFood(entry = entry, food = food)
    val portions = listOf(LoggedPortion(food, 15.0))
    val totals = MacroMath.dayTotals(portions)
    val goals = Macros(2000.0, 150.0, 250.0, 70.0)
    val progress = MacroMath.goalProgress(totals, goals)

    MacroLensTheme {
        TodayContent(
            state = TodayUiState(
                date = LocalDate.now(),
                mealSections = mapOf("BREAKFAST" to listOf(ewf)),
                totals = totals,
                goals = goals,
                progress = progress,
            ),
            onNavigateToScan = {},
            onEditEntryGrams = { _, _ -> },
            onDeleteEntry = {},
        )
    }
}
