package dev.anish.accesscheck.ui.taptarget

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.anish.accesscheck.data.db.AuditEntity
import dev.anish.accesscheck.data.repo.AuditRepository
import dev.anish.accesscheck.domain.TapTargetMath
import dev.anish.accesscheck.domain.TapTargetVerdict
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class TapTargetMode { DP, PX_DPI }

data class TapTargetUiState(
    val mode: TapTargetMode = TapTargetMode.DP,
    val widthInput: String = "48",
    val heightInput: String = "48",
    val dpiInput: String = "420",
    val widthDp: Float? = 48f,
    val heightDp: Float? = 48f,
    val verdict: TapTargetVerdict? = TapTargetVerdict(passMaterial = true, passWcag44 = true),
    val audits: List<AuditEntity> = emptyList(),
)

@HiltViewModel
class TapTargetViewModel @Inject constructor(
    private val repository: AuditRepository,
) : ViewModel() {

    private val _inputState = MutableStateFlow(TapTargetUiState())

    val uiState: StateFlow<TapTargetUiState> = combine(
        _inputState,
        repository.observeAudits(),
    ) { inputState, audits ->
        inputState.copy(audits = audits)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TapTargetUiState(),
    )

    init {
        recalculate()
    }

    fun updateMode(mode: TapTargetMode) {
        _inputState.update { it.copy(mode = mode) }
        recalculate()
    }

    fun updateWidthInput(value: String) {
        _inputState.update { it.copy(widthInput = value) }
        recalculate()
    }

    fun updateHeightInput(value: String) {
        _inputState.update { it.copy(heightInput = value) }
        recalculate()
    }

    fun updateDpiInput(value: String) {
        _inputState.update { it.copy(dpiInput = value) }
        recalculate()
    }

    private fun recalculate() {
        val state = _inputState.value
        when (state.mode) {
            TapTargetMode.DP -> {
                val w = state.widthInput.toFloatOrNull()
                val h = state.heightInput.toFloatOrNull()
                if (w != null && h != null) {
                    val verdict = TapTargetMath.verdict(w, h)
                    _inputState.update { it.copy(widthDp = w, heightDp = h, verdict = verdict) }
                } else {
                    _inputState.update { it.copy(widthDp = null, heightDp = null, verdict = null) }
                }
            }
            TapTargetMode.PX_DPI -> {
                val wPx = state.widthInput.toFloatOrNull()
                val hPx = state.heightInput.toFloatOrNull()
                val dpi = state.dpiInput.toIntOrNull()
                if (wPx != null && hPx != null && dpi != null && dpi > 0) {
                    val wDp = TapTargetMath.pxToDp(wPx, dpi)
                    val hDp = TapTargetMath.pxToDp(hPx, dpi)
                    val verdict = TapTargetMath.verdict(wDp, hDp)
                    _inputState.update { it.copy(widthDp = wDp, heightDp = hDp, verdict = verdict) }
                } else {
                    _inputState.update { it.copy(widthDp = null, heightDp = null, verdict = null) }
                }
            }
        }
    }

    fun attachToAudit(auditId: Long) {
        viewModelScope.launch {
            val state = _inputState.value
            val w = state.widthDp ?: return@launch
            val h = state.heightDp ?: return@launch
            val verdict = state.verdict ?: return@launch
            val inputsSummary = when (state.mode) {
                TapTargetMode.DP -> "${"%.1f".format(w)} × ${"%.1f".format(h)} dp"
                TapTargetMode.PX_DPI -> "${state.widthInput}×${state.heightInput}px @${state.dpiInput}dpi (${"%.1f".format(w)}×${"%.1f".format(h)}dp)"
            }
            val resultSummary = buildString {
                append(if (verdict.passMaterial) "PASS Material 48dp" else "FAIL Material 48dp")
                append(", ")
                append(if (verdict.passWcag44) "PASS WCAG 44dp" else "FAIL WCAG 44dp")
            }
            repository.attachSavedCheck(
                auditId = auditId,
                type = "TAP_TARGET",
                inputsSummary = inputsSummary,
                resultSummary = resultSummary,
            )
        }
    }
}
