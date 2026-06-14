package dev.anish.macrolens.ui.scan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.anish.macrolens.data.repo.NutritionRepository
import dev.anish.macrolens.domain.Food
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface ScanLookupState {
    data object Idle : ScanLookupState
    data object Loading : ScanLookupState
    data class Found(val food: Food) : ScanLookupState
    data class NotFound(val barcode: String) : ScanLookupState
    data object ManualCreate : ScanLookupState
    data object Logged : ScanLookupState
}

data class ScanUiState(
    val lookupState: ScanLookupState = ScanLookupState.Idle,
    val manualBarcode: String = "",
)

@HiltViewModel
class ScanViewModel @Inject constructor(
    private val repo: NutritionRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ScanUiState())
    val uiState: StateFlow<ScanUiState> = _uiState.asStateFlow()

    // Debounce: track last scan time to ignore repeats within 2 seconds
    private var lastScannedAt: Long = 0L
    private var lastScannedBarcode: String = ""

    fun onBarcodeDetected(barcode: String) {
        val now = System.currentTimeMillis()
        if (barcode == lastScannedBarcode && (now - lastScannedAt) < 2_000L) return
        // Ignore if already processing
        if (_uiState.value.lookupState is ScanLookupState.Loading) return

        lastScannedBarcode = barcode
        lastScannedAt = now
        lookupBarcode(barcode)
    }

    fun onManualBarcodeChange(value: String) {
        _uiState.update { it.copy(manualBarcode = value) }
    }

    fun onManualLookup() {
        val barcode = _uiState.value.manualBarcode.trim()
        if (barcode.isBlank()) return
        lookupBarcode(barcode)
    }

    private fun lookupBarcode(barcode: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(lookupState = ScanLookupState.Loading) }
            val food = repo.lookupFood(barcode)
            _uiState.update {
                it.copy(
                    lookupState = if (food != null) ScanLookupState.Found(food)
                    else ScanLookupState.NotFound(barcode),
                )
            }
        }
    }

    fun onCreateManually() {
        _uiState.update { it.copy(lookupState = ScanLookupState.ManualCreate) }
    }

    fun onManualFoodCreate(
        name: String,
        kcalPer100g: Double,
        proteinPer100g: Double,
        carbsPer100g: Double,
        fatPer100g: Double,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(lookupState = ScanLookupState.Loading) }
            val food = repo.createManualFood(name, kcalPer100g, proteinPer100g, carbsPer100g, fatPer100g)
            _uiState.update { it.copy(lookupState = ScanLookupState.Found(food)) }
        }
    }

    fun logPortion(food: Food, grams: Double, meal: String) {
        viewModelScope.launch {
            repo.log(food.barcode, grams, meal, LocalDate.now())
            _uiState.update { it.copy(lookupState = ScanLookupState.Logged) }
        }
    }

    fun reset() {
        lastScannedBarcode = ""
        lastScannedAt = 0L
        _uiState.update { ScanUiState() }
    }
}
