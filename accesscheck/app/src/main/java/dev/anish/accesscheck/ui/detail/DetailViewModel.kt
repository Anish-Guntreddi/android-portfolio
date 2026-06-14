package dev.anish.accesscheck.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.anish.accesscheck.data.db.AuditWithItems
import dev.anish.accesscheck.data.db.ItemStatus
import dev.anish.accesscheck.data.db.SavedCheckEntity
import dev.anish.accesscheck.data.repo.AuditRepository
import dev.anish.accesscheck.data.seed.ChecklistItem
import dev.anish.accesscheck.data.seed.ChecklistSeed
import dev.anish.accesscheck.domain.AuditSnapshot
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class DetailUiState {
    data object Loading : DetailUiState()
    data class Success(
        val auditWithItems: AuditWithItems,
        val savedChecks: List<SavedCheckEntity>,
        val checklistItems: Map<String, ChecklistItem>,
    ) : DetailUiState()
}

@HiltViewModel
class DetailViewModel @Inject constructor(
    private val repository: AuditRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val auditId: Long = savedStateHandle.get<String>("auditId")!!.toLong()

    private val checklistItemsMap: Map<String, ChecklistItem> =
        ChecklistSeed.items.associateBy { it.id }

    val uiState: StateFlow<DetailUiState> = combine(
        repository.observeAuditWithItems(auditId).filterNotNull(),
        repository.observeSavedChecks(auditId),
    ) { auditWithItems, savedChecks ->
        DetailUiState.Success(
            auditWithItems = auditWithItems,
            savedChecks = savedChecks,
            checklistItems = checklistItemsMap,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DetailUiState.Loading,
    )

    fun setItemStatus(checklistItemId: String, status: ItemStatus, note: String = "") {
        viewModelScope.launch {
            repository.setItemStatus(auditId, checklistItemId, status, note)
        }
    }

    suspend fun buildSnapshot(): AuditSnapshot {
        return repository.buildSnapshot(auditId)
    }
}
