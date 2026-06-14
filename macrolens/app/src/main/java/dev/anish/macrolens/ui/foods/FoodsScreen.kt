package dev.anish.macrolens.ui.foods

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.anish.macrolens.domain.Food
import dev.anish.macrolens.ui.components.PortionSheetContent
import dev.anish.macrolens.ui.theme.MacroLensTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodsRoute(
    innerPadding: PaddingValues,
    viewModel: FoodsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    FoodsContent(
        state = state,
        innerPadding = innerPadding,
        onQueryChange = viewModel::onQueryChange,
        onToggleFavorite = viewModel::toggleFavorite,
        onFoodTap = viewModel::onFoodTap,
        onLogPortion = viewModel::logPortion,
        onDismissPortionSheet = viewModel::dismissPortionSheet,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodsContent(
    state: FoodsUiState,
    innerPadding: PaddingValues = PaddingValues(),
    onQueryChange: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onFoodTap: (Food) -> Unit,
    onLogPortion: (Food, Double, String) -> Unit,
    onDismissPortionSheet: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    Scaffold(
        topBar = { TopAppBar(title = { Text("Foods") }) },
    ) { scaffoldPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(scaffoldPadding)
                .padding(bottom = innerPadding.calculateBottomPadding()),
        ) {
            OutlinedTextField(
                value = state.query,
                onValueChange = onQueryChange,
                placeholder = { Text("Search foods…") },
                leadingIcon = {
                    Icon(imageVector = Icons.Filled.Search, contentDescription = null)
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )

            if (state.results.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                ) {
                    Text(
                        text = if (state.query.isBlank()) "No foods saved yet." else "No results for \"${state.query}\".",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(state.results, key = { it.barcode }) { food ->
                        val isFav = food.barcode in state.favoriteBarcodes
                        FoodRow(
                            food = food,
                            isFavorite = isFav,
                            onTap = { onFoodTap(food) },
                            onToggleFavorite = { onToggleFavorite(food.barcode) },
                        )
                    }
                }
            }
        }
    }

    // Portion sheet
    state.portionFood?.let { food ->
        ModalBottomSheet(
            onDismissRequest = onDismissPortionSheet,
            sheetState = sheetState,
        ) {
            PortionSheetContent(
                food = food,
                initialMeal = "SNACK",
                onDismiss = onDismissPortionSheet,
                onAdd = { grams, meal -> onLogPortion(food, grams, meal) },
            )
        }
    }
}

@Composable
private fun FoodRow(
    food: Food,
    isFavorite: Boolean,
    onTap: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    ListItem(
        headlineContent = { Text(food.name) },
        supportingContent = {
            val brand = food.brand?.let { "$it · " } ?: ""
            Text("${brand}%.0f kcal / 100 g".format(food.kcalPer100g))
        },
        trailingContent = {
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                    contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                    tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        modifier = Modifier.clickable { onTap() },
    )
}

// ── Previews ──────────────────────────────────────────────────────────────────

@Preview(showBackground = true)
@Composable
private fun FoodsContentPreview() {
    val sampleFoods = listOf(
        Food("3017624010701", "Nutella", "Ferrero", 539.0, 6.3, 57.5, 30.9, 15.0),
        Food("0011110891334", "Banana", "Chiquita", 89.0, 1.1, 23.0, 0.3, 118.0),
        Food("0016000275287", "Rolled Oats", "Quaker", 379.0, 13.0, 68.0, 7.0, 40.0),
    )
    MacroLensTheme {
        FoodsContent(
            state = FoodsUiState(
                query = "",
                results = sampleFoods,
                favoriteBarcodes = setOf("3017624010701"),
            ),
            onQueryChange = {},
            onToggleFavorite = {},
            onFoodTap = {},
            onLogPortion = { _, _, _ -> },
            onDismissPortionSheet = {},
        )
    }
}
