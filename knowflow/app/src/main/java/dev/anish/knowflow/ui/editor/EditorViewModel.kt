package dev.anish.knowflow.ui.editor

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.anish.knowflow.data.db.NoteEntity
import dev.anish.knowflow.data.repo.NoteRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EditorUiState(
    val noteId: Long = -1L,
    val title: String = "",
    val body: String = "",
    val tags: String = "",
    val isPreviewMode: Boolean = false,
    val isSaving: Boolean = false,
    val savedNoteId: Long? = null,
    val error: String? = null,
    val createdAt: Long = 0L,
    val isFavorite: Boolean = false,
)

@HiltViewModel
class EditorViewModel @Inject constructor(
    private val repository: NoteRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val noteId: Long = savedStateHandle["noteId"] ?: -1L
    private val prefilledTitle: String? = savedStateHandle["title"]

    private val _uiState = MutableStateFlow(EditorUiState(noteId = noteId))
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    init {
        if (noteId != -1L) {
            viewModelScope.launch {
                repository.observeNoteById(noteId).collect { noteWithTags ->
                    if (noteWithTags != null) {
                        val note = noteWithTags.note
                        val tagString = noteWithTags.tags.joinToString(", ") { it.name }
                        _uiState.update {
                            it.copy(
                                noteId = note.id,
                                title = note.title,
                                body = note.body,
                                tags = tagString,
                                createdAt = note.createdAt,
                                isFavorite = note.isFavorite,
                            )
                        }
                    }
                }
            }
        } else if (!prefilledTitle.isNullOrBlank()) {
            _uiState.update { it.copy(title = prefilledTitle) }
        }
    }

    fun onTitleChange(title: String) {
        _uiState.update { it.copy(title = title, error = null) }
    }

    fun onBodyChange(body: String) {
        _uiState.update { it.copy(body = body) }
    }

    fun onTagsChange(tags: String) {
        _uiState.update { it.copy(tags = tags) }
    }

    fun onTogglePreview() {
        _uiState.update { it.copy(isPreviewMode = !it.isPreviewMode) }
    }

    fun save() {
        val current = _uiState.value
        if (current.title.isBlank()) {
            _uiState.update { it.copy(error = "Title cannot be empty") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, error = null) }
            try {
                val now = System.currentTimeMillis()
                val existingCreatedAt = if (current.createdAt != 0L) current.createdAt else now
                val note = NoteEntity(
                    id = if (current.noteId == -1L) 0L else current.noteId,
                    title = current.title.trim(),
                    body = current.body,
                    createdAt = existingCreatedAt,
                    updatedAt = now,
                    isFavorite = current.isFavorite,
                )
                val tagNames = current.tags
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                val savedId = repository.save(note, tagNames)
                _uiState.update { it.copy(isSaving = false, savedNoteId = savedId) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isSaving = false, error = e.message) }
            }
        }
    }
}
