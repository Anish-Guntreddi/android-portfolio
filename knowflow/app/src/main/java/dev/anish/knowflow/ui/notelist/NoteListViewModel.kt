package dev.anish.knowflow.ui.notelist

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.anish.knowflow.data.backup.ZipExporter
import dev.anish.knowflow.data.backup.ZipImporter
import dev.anish.knowflow.data.db.NoteWithTags
import dev.anish.knowflow.data.db.TagWithCount
import dev.anish.knowflow.data.repo.NoteRepository
import java.io.File
import java.io.InputStream
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NoteListUiState(
    val notes: List<NoteWithTags> = emptyList(),
    val tags: List<TagWithCount> = emptyList(),
    val selectedTag: String? = null,
    val searchQuery: String = "",
    val showFavoritesOnly: Boolean = false,
    val isExporting: Boolean = false,
    val importResultCount: Int? = null,
    val exportError: String? = null,
)

private data class FilterState(
    val searchQuery: String = "",
    val selectedTag: String? = null,
    val showFavoritesOnly: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@HiltViewModel
class NoteListViewModel @Inject constructor(
    private val repository: NoteRepository,
    private val zipExporter: ZipExporter,
    private val zipImporter: ZipImporter,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _filterState = MutableStateFlow(FilterState())
    private val _uiExtras = MutableStateFlow(
        UiExtras(isExporting = false, importResultCount = null, exportError = null)
    )

    private data class UiExtras(
        val isExporting: Boolean,
        val importResultCount: Int?,
        val exportError: String?,
    )

    private val _searchQueryFlow = MutableStateFlow("")

    private val debouncedSearch = _searchQueryFlow
        .debounce(300L)

    private val notesFlow = combine(
        debouncedSearch,
        _filterState,
    ) { query, filter -> filter.copy(searchQuery = query) }
        .flatMapLatest { filter ->
            when {
                filter.searchQuery.isNotBlank() -> repository.search(filter.searchQuery)
                filter.showFavoritesOnly -> repository.observeFavorites()
                filter.selectedTag != null -> repository.observeNotesByTag(filter.selectedTag)
                else -> repository.observeAllNotes()
            }
        }

    val uiState: StateFlow<NoteListUiState> = combine(
        notesFlow,
        repository.observeAllTagsWithCounts(),
        _filterState,
        _searchQueryFlow,
        _uiExtras,
    ) { notes, tags, filter, searchQuery, extras ->
        NoteListUiState(
            notes = notes,
            tags = tags,
            selectedTag = filter.selectedTag,
            searchQuery = searchQuery,
            showFavoritesOnly = filter.showFavoritesOnly,
            isExporting = extras.isExporting,
            importResultCount = extras.importResultCount,
            exportError = extras.exportError,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = NoteListUiState(),
    )

    fun onSearchQueryChange(query: String) {
        _searchQueryFlow.value = query
        _filterState.update { it.copy(searchQuery = query) }
    }

    fun onTagSelected(tag: String?) {
        _filterState.update { it.copy(selectedTag = tag, showFavoritesOnly = false) }
    }

    fun onToggleFavorites() {
        _filterState.update { it.copy(showFavoritesOnly = !it.showFavoritesOnly, selectedTag = null) }
    }

    fun toggleFavorite(noteId: Long) {
        viewModelScope.launch {
            repository.toggleFavorite(noteId)
        }
    }

    suspend fun export(): File {
        _uiExtras.update { it.copy(isExporting = true, exportError = null) }
        return try {
            val outputDir = File(context.filesDir, "exports")
            val file = zipExporter.exportToDir(context, outputDir)
            _uiExtras.update { it.copy(isExporting = false) }
            file
        } catch (e: Exception) {
            _uiExtras.update { it.copy(isExporting = false, exportError = e.message) }
            throw e
        }
    }

    fun importNotes(inputStream: InputStream) {
        viewModelScope.launch {
            val count = zipImporter.importFromStream(inputStream)
            _uiExtras.update { it.copy(importResultCount = count) }
        }
    }

    fun clearImportResult() {
        _uiExtras.update { it.copy(importResultCount = null) }
    }
}
