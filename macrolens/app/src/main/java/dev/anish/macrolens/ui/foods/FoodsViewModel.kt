package dev.anish.macrolens.ui.foods

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.anish.macrolens.data.repo.NutritionRepository
import dev.anish.macrolens.domain.Food
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FoodsUiState(
    val query: String = "",
    val results: List<Food> = emptyList(),
    val favoriteBarcodes: Set<String> = emptySet(),
    val portionFood: Food? = null,
)

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class FoodsViewModel @Inject constructor(
    private val repo: NutritionRepository,
) : ViewModel() {

    private val _query = MutableStateFlow("")
    private val _portionFood = MutableStateFlow<Food?>(null)

    private val searchResults = _query
        .debounce(250L)
        .flatMapLatest { q ->
            flow { emit(repo.searchFoods(q)) }
        }

    val uiState: StateFlow<FoodsUiState> = combine(
        _query,
        searchResults,
        repo.favorites(),
        _portionFood,
    ) { query, results, favorites, portionFood ->
        FoodsUiState(
            query = query,
            results = results,
            favoriteBarcodes = favorites.map { it.barcode }.toSet(),
            portionFood = portionFood,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FoodsUiState(),
    )

    fun onQueryChange(value: String) {
        _query.update { value }
    }

    fun toggleFavorite(barcode: String) {
        viewModelScope.launch { repo.toggleFavorite(barcode) }
    }

    fun onFoodTap(food: Food) {
        _portionFood.update { food }
    }

    fun logPortion(food: Food, grams: Double, meal: String) {
        viewModelScope.launch {
            repo.log(food.barcode, grams, meal, LocalDate.now())
            _portionFood.update { null }
        }
    }

    fun dismissPortionSheet() {
        _portionFood.update { null }
    }
}
