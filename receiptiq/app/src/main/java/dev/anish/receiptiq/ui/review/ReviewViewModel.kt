package dev.anish.receiptiq.ui.review

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.anish.receiptiq.data.ocr.OcrService
import dev.anish.receiptiq.data.repo.ExpenseRepository
import dev.anish.receiptiq.domain.Category
import dev.anish.receiptiq.domain.ExpenseItem
import dev.anish.receiptiq.domain.ReceiptParser
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ReviewUiState(
    val isLoading: Boolean = true,
    val ocrText: String = "",
    val ocrError: String? = null,
    val merchant: String = "",
    val date: LocalDate = LocalDate.now(),
    val totalInput: String = "",
    val totalError: String? = null,
    val category: Category = Category.OTHER,
    val note: String = "",
    val isSaving: Boolean = false,
    val savedOk: Boolean = false,
    val ocrExpanded: Boolean = false,
)

@HiltViewModel
class ReviewViewModel @Inject constructor(
    private val ocrService: OcrService,
    private val repository: ExpenseRepository,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReviewUiState())
    val uiState: StateFlow<ReviewUiState> = _uiState.asStateFlow()

    fun loadUri(encodedUri: String) {
        if (encodedUri.isBlank()) {
            _uiState.update { it.copy(isLoading = false, ocrError = "No image provided") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val decoded = URLDecoder.decode(encodedUri, StandardCharsets.UTF_8.toString())
                val uri = Uri.parse(decoded)
                val ocrText = try {
                    ocrService.recognize(context, uri)
                } catch (e: Exception) {
                    _uiState.update { it.copy(ocrError = "Couldn't read text") }
                    ""
                }
                val parsed = ReceiptParser.parse(ocrText)
                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        ocrText = ocrText,
                        merchant = parsed.merchant ?: "",
                        date = parsed.date ?: LocalDate.now(),
                        totalInput = parsed.totalCents?.let { "%.2f".format(it / 100.0) } ?: "",
                        category = Category.OTHER,
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, ocrError = "Couldn't read text")
                }
            }
        }
    }

    fun onMerchantChange(value: String) {
        _uiState.update { it.copy(merchant = value) }
    }

    fun onDateChange(date: LocalDate) {
        _uiState.update { it.copy(date = date) }
    }

    fun onTotalInputChange(value: String) {
        val error = if (value.isBlank()) {
            "Required"
        } else {
            val parsed = value.toDoubleOrNull()
            if (parsed == null || parsed < 0) "Enter a valid amount" else null
        }
        _uiState.update { it.copy(totalInput = value, totalError = error) }
    }

    fun onCategoryChange(category: Category) {
        _uiState.update { it.copy(category = category) }
    }

    fun onNoteChange(value: String) {
        _uiState.update { it.copy(note = value) }
    }

    fun toggleOcrExpanded() {
        _uiState.update { it.copy(ocrExpanded = !it.ocrExpanded) }
    }

    fun save() {
        val state = _uiState.value
        val totalCents = state.totalInput.toDoubleOrNull()?.let { (it * 100).toLong() }
            ?: run {
                _uiState.update { it.copy(totalError = "Enter a valid amount") }
                return
            }
        if (state.merchant.isBlank()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            repository.save(
                ExpenseItem(
                    merchant = state.merchant,
                    dateEpochDay = state.date.toEpochDay(),
                    totalCents = totalCents,
                    category = state.category,
                    note = state.note.takeIf { it.isNotBlank() },
                )
            )
            _uiState.update { it.copy(isSaving = false, savedOk = true) }
        }
    }
}
