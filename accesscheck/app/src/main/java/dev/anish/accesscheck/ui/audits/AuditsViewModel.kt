package dev.anish.accesscheck.ui.audits

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.anish.accesscheck.data.db.AuditWithItems
import dev.anish.accesscheck.data.db.TemplateEntity
import dev.anish.accesscheck.data.repo.AuditRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class AuditsUiState {
    data object Loading : AuditsUiState()
    data class Success(
        val audits: List<AuditWithItems>,
        val templates: List<TemplateEntity>,
    ) : AuditsUiState()
}

@HiltViewModel
class AuditsViewModel @Inject constructor(
    private val repository: AuditRepository,
) : ViewModel() {

    val uiState: StateFlow<AuditsUiState> = combine(
        repository.observeAuditsWithItems(),
        repository.observeTemplates(),
    ) { audits, templates ->
        AuditsUiState.Success(
            audits = audits,
            templates = templates,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AuditsUiState.Loading,
    )

    fun createAudit(name: String, appUnderTest: String, templateId: Long) {
        viewModelScope.launch {
            repository.createAuditFromTemplate(name, appUnderTest, templateId)
        }
    }
}
