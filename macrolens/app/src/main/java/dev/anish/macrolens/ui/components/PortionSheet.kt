package dev.anish.macrolens.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.anish.macrolens.domain.Food
import dev.anish.macrolens.domain.LoggedPortion
import dev.anish.macrolens.domain.MacroMath
import dev.anish.macrolens.domain.Macros
import dev.anish.macrolens.ui.theme.MacroLensTheme

private val MEALS = listOf("BREAKFAST", "LUNCH", "DINNER", "SNACK")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PortionSheet(
    food: Food,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    onDismiss: () -> Unit,
    onAdd: (grams: Double, meal: String) -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        PortionSheetContent(
            food = food,
            onDismiss = onDismiss,
            onAdd = onAdd,
        )
    }
}

@Composable
fun PortionSheetContent(
    food: Food,
    initialMeal: String = "SNACK",
    onDismiss: () -> Unit,
    onAdd: (grams: Double, meal: String) -> Unit,
) {
    val initialGrams = food.servingGrams ?: 100.0
    var gramsText by remember { mutableStateOf(initialGrams.toBigDecimal().stripTrailingZeros().toPlainString()) }
    var selectedMeal by remember { mutableStateOf(initialMeal) }

    val grams = gramsText.toDoubleOrNull()
    val macros: Macros? = grams?.let { g ->
        if (g > 0) MacroMath.portionMacros(LoggedPortion(food, g)) else null
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = food.name,
            style = MaterialTheme.typography.titleLarge,
        )
        food.brand?.let { brand ->
            Text(
                text = brand,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        HorizontalDivider()

        OutlinedTextField(
            value = gramsText,
            onValueChange = { gramsText = it },
            label = { Text("Grams") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        // Meal selector
        Text(
            text = "Meal",
            style = MaterialTheme.typography.labelLarge,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            MEALS.forEach { meal ->
                FilterChip(
                    selected = meal == selectedMeal,
                    onClick = { selectedMeal = meal },
                    label = { Text(meal.lowercase().replaceFirstChar { it.uppercase() }) },
                )
            }
        }

        // Live macro preview
        if (macros != null) {
            HorizontalDivider()
            Text(
                text = "Per this portion",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier.fillMaxWidth(),
            ) {
                MacroPreviewItem(label = "kcal", value = macros.kcal)
                MacroPreviewItem(label = "protein", value = macros.protein, unit = "g")
                MacroPreviewItem(label = "carbs", value = macros.carbs, unit = "g")
                MacroPreviewItem(label = "fat", value = macros.fat, unit = "g")
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Button(
            onClick = { grams?.let { onAdd(it, selectedMeal) } },
            enabled = grams != null && grams > 0,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Add to log")
        }
    }
}

@Composable
private fun MacroPreviewItem(label: String, value: Double, unit: String = "") {
    Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
        Text(
            text = "%.1f%s".format(value, unit),
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview(showBackground = true)
@Composable
private fun PortionSheetContentPreview() {
    MacroLensTheme {
        PortionSheetContent(
            food = Food(
                barcode = "0011110891334",
                name = "Banana",
                brand = "Chiquita",
                kcalPer100g = 89.0,
                proteinPer100g = 1.1,
                carbsPer100g = 23.0,
                fatPer100g = 0.3,
                servingGrams = 118.0,
            ),
            onDismiss = {},
            onAdd = { _, _ -> },
        )
    }
}
