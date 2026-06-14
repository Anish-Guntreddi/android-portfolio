package dev.anish.knowflow.ui.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.anish.knowflow.data.db.NoteEntity
import dev.anish.knowflow.data.db.NoteWithTags
import dev.anish.knowflow.data.repo.NoteRepository
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DetailUiState(
    val note: NoteWithTags? = null,
    val backlinks: List<NoteEntity> = emptyList(),
    val isDeleted: Boolean = false,
    val showDeleteDialog: Boolean = false,
    val wikiLinkTarget: String? = null,
    val createNoteTitle: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class DetailViewModel @Inject constructor(
    private val repository: NoteRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val noteId: Long = savedStateHandle["noteId"] ?: -1L

    private val _extras = MutableStateFlow(
        Extras(
            isDeleted = false,
            showDeleteDialog = false,
            wikiLinkTarget = null,
            createNoteTitle = null,
        )
    )

    private data class Extras(
        val isDeleted: Boolean,
        val showDeleteDialog: Boolean,
        val wikiLinkTarget: String?,
        val createNoteTitle: String?,
    )

    private val noteFlow = repository.observeNoteById(noteId)

    private val backlinksFlow = noteFlow.flatMapLatest { noteWithTags ->
        if (noteWithTags != null) {
            repository.observeBacklinks(noteWithTags.note.title)
        } else {
            flowOf(emptyList())
        }
    }

    val uiState: StateFlow<DetailUiState> = combine(
        noteFlow,
        backlinksFlow,
        _extras,
    ) { note, backlinks, extras ->
        DetailUiState(
            note = note,
            backlinks = backlinks,
            isDeleted = extras.isDeleted,
            showDeleteDialog = extras.showDeleteDialog,
            wikiLinkTarget = extras.wikiLinkTarget,
            createNoteTitle = extras.createNoteTitle,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DetailUiState(),
    )

    fun toggleFavorite() {
        viewModelScope.launch {
            repository.toggleFavorite(noteId)
        }
    }

    fun delete() {
        viewModelScope.launch {
            repository.delete(noteId)
            _extras.update { it.copy(isDeleted = true, showDeleteDialog = false) }
        }
    }

    fun showDeleteConfirmation() {
        _extras.update { it.copy(showDeleteDialog = true) }
    }

    fun dismissDeleteDialog() {
        _extras.update { it.copy(showDeleteDialog = false) }
    }

    fun onWikiLinkClick(target: String) {
        viewModelScope.launch {
            val found = repository.getByTitle(target)
            if (found != null) {
                _extras.update { it.copy(wikiLinkTarget = found.id.toString()) }
            } else {
                _extras.update { it.copy(createNoteTitle = target) }
            }
        }
    }

    fun clearWikiLinkNavigation() {
        _extras.update { it.copy(wikiLinkTarget = null) }
    }

    fun clearCreateNote() {
        _extras.update { it.copy(createNoteTitle = null) }
    }
}
