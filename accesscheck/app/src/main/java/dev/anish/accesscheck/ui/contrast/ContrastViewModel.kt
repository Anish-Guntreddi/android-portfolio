package dev.anish.accesscheck.ui.contrast

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.anish.accesscheck.data.db.AuditEntity
import dev.anish.accesscheck.data.repo.AuditRepository
import dev.anish.accesscheck.domain.ContrastMath
import dev.anish.accesscheck.domain.ContrastVerdict
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ContrastUiState(
    val fgHex: String = "777777",
    val bgHex: String = "FFFFFF",
    val ratio: Double? = null,
    val verdict: ContrastVerdict? = null,
    val fgError: String? = null,
    val bgError: String? = null,
    val audits: List<AuditEntity> = emptyList(),
)

@HiltViewModel
class ContrastViewModel @Inject constructor(
    private val repository: AuditRepository,
) : ViewModel() {

    private val _inputState = MutableStateFlow(
        ContrastUiState(fgHex = "777777", bgHex = "FFFFFF")
    )

    val uiState: StateFlow<ContrastUiState> = combine(
        _inputState,
        repository.observeAudits(),
    ) { inputState, audits ->
        inputState.copy(audits = audits)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ContrastUiState(),
    )

    init {
        recalculate()
    }

    fun updateFgHex(hex: String) {
        _inputState.update { it.copy(fgHex = hex) }
        recalculate()
    }

    fun updateBgHex(hex: String) {
        _inputState.update { it.copy(bgHex = hex) }
        recalculate()
    }

    private fun recalculate() {
        val fg = _inputState.value.fgHex
        val bg = _inputState.value.bgHex
        val fgClean = fg.trimStart('#').trim()
        val bgClean = bg.trimStart('#').trim()

        fun isHex(c: Char) = c.isDigit() || c in 'a'..'f' || c in 'A'..'F'

        val fgError = if (fgClean.length != 6 || !fgClean.all(::isHex)) {
            "Enter 6 hex characters (RRGGBB)"
        } else null

        val bgError = if (bgClean.length != 6 || !bgClean.all(::isHex)) {
            "Enter 6 hex characters (RRGGBB)"
        } else null

        if (fgError == null && bgError == null) {
            try {
                val fgArgb = android.graphics.Color.parseColor("#$fgClean")
                val bgArgb = android.graphics.Color.parseColor("#$bgClean")
                val ratio = ContrastMath.contrastRatio(fgArgb, bgArgb)
                val verdict = ContrastMath.verdict(ratio)
                _inputState.update {
                    it.copy(
                        fgError = null,
                        bgError = null,
                        ratio = ratio,
                        verdict = verdict,
                    )
                }
            } catch (e: IllegalArgumentException) {
                _inputState.update {
                    it.copy(
                        fgError = "Invalid hex color",
                        bgError = null,
                        ratio = null,
                        verdict = null,
                    )
                }
            }
        } else {
            _inputState.update {
                it.copy(
                    fgError = fgError,
                    bgError = bgError,
                    ratio = null,
                    verdict = null,
                )
            }
        }
    }

    fun attachToAudit(auditId: Long, ratio: Double, verdict: ContrastVerdict) {
        viewModelScope.launch {
            val fgHex = _inputState.value.fgHex.trimStart('#')
            val bgHex = _inputState.value.bgHex.trimStart('#')
            val resultSummary = buildString {
                append("%.2f".format(ratio))
                append(" – ")
                append(if (verdict.aaNormal) "PASS AA" else "FAIL AA")
            }
            repository.attachSavedCheck(
                auditId = auditId,
                type = "CONTRAST",
                inputsSummary = "#$fgHex on #$bgHex",
                resultSummary = resultSummary,
            )
        }
    }
}
