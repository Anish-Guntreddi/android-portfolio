package dev.anish.knowflow.ui.notelist

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import dev.anish.knowflow.data.db.NoteEntity
import dev.anish.knowflow.data.db.NoteWithTags
import dev.anish.knowflow.data.db.TagEntity
import dev.anish.knowflow.data.db.TagWithCount
import dev.anish.knowflow.ui.theme.KnowFlowTheme
import java.io.InputStream
import kotlinx.coroutines.launch

@Composable
fun NoteListRoute(
    navController: NavController,
    viewModel: NoteListViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(state.importResultCount) {
        val count = state.importResultCount
        if (count != null) {
            snackbarHostState.showSnackbar("Imported $count notes")
            viewModel.clearImportResult()
        }
    }

    NoteListContent(
        state = state,
        snackbarHostState = snackbarHostState,
        onSearch = viewModel::onSearchQueryChange,
        onTagSelected = viewModel::onTagSelected,
        onToggleFavorites = viewModel::onToggleFavorites,
        onNoteClick = { noteId -> navController.navigate("detail/$noteId") },
        onNewNote = { navController.navigate("editor/-1") },
        onToggleFavorite = viewModel::toggleFavorite,
        onExport = {
            scope.launch {
                try {
                    val file = viewModel.export()
                    val uri: Uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        file,
                    )
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/zip"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Export Notes"))
                } catch (e: Exception) {
                    snackbarHostState.showSnackbar("Export failed: ${e.message}")
                }
            }
        },
        onImport = { inputStream ->
            viewModel.importNotes(inputStream)
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteListContent(
    state: NoteListUiState,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onSearch: (String) -> Unit,
    onTagSelected: (String?) -> Unit,
    onToggleFavorites: () -> Unit,
    onNoteClick: (Long) -> Unit,
    onNewNote: () -> Unit,
    onToggleFavorite: (Long) -> Unit,
    onExport: () -> Unit,
    onImport: (InputStream) -> Unit,
) {
    val context = LocalContext.current
    var showOverflowMenu by remember { mutableStateOf(false) }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
            if (inputStream != null) {
                onImport(inputStream)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("KnowFlow") },
                actions = {
                    IconButton(onClick = onToggleFavorites) {
                        Icon(
                            imageVector = if (state.showFavoritesOnly) Icons.Filled.Star else Icons.Outlined.Star,
                            contentDescription = if (state.showFavoritesOnly) "Show all notes" else "Show favorites",
                        )
                    }
                    Box {
                        IconButton(onClick = { showOverflowMenu = true }) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = "More options",
                            )
                        }
                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("Export notes") },
                                onClick = {
                                    showOverflowMenu = false
                                    onExport()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Import notes") },
                                onClick = {
                                    showOverflowMenu = false
                                    importLauncher.launch(
                                        arrayOf("application/zip", "application/octet-stream")
                                    )
                                },
                            )
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onNewNote) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "New note",
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearch,
                label = { Text("Search") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "Search",
                    )
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )

            if (state.tags.isNotEmpty()) {
                TagFilterRow(
                    tags = state.tags,
                    selectedTag = state.selectedTag,
                    onTagSelected = onTagSelected,
                )
            }

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(state.notes, key = { it.note.id }) { noteWithTags ->
                    NoteCard(
                        noteWithTags = noteWithTags,
                        onClick = { onNoteClick(noteWithTags.note.id) },
                        onToggleFavorite = { onToggleFavorite(noteWithTags.note.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun TagFilterRow(
    tags: List<TagWithCount>,
    selectedTag: String?,
    onTagSelected: (String?) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(
            selected = selectedTag == null,
            onClick = { onTagSelected(null) },
            label = { Text("All") },
        )
        tags.forEach { tagWithCount ->
            FilterChip(
                selected = selectedTag == tagWithCount.tag.name,
                onClick = {
                    onTagSelected(
                        if (selectedTag == tagWithCount.tag.name) null else tagWithCount.tag.name
                    )
                },
                label = { Text("${tagWithCount.tag.name} (${tagWithCount.noteCount})") },
            )
        }
    }
}

@Composable
private fun NoteCard(
    noteWithTags: NoteWithTags,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    val note = noteWithTags.note
    val snippet = remember(note.body) {
        note.body
            .replace(Regex("[#*`\\[\\]]"), "")
            .trim()
            .take(120)
    }

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = note.title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = if (note.isFavorite) Icons.Filled.Star else Icons.Outlined.Star,
                        contentDescription = if (note.isFavorite) "Remove from favorites" else "Add to favorites",
                        tint = if (note.isFavorite) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (snippet.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = snippet,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (noteWithTags.tags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    noteWithTags.tags.take(4).forEach { tag ->
                        AssistChip(
                            onClick = {},
                            label = {
                                Text(
                                    text = tag.name,
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            },
                        )
                    }
                    if (noteWithTags.tags.size > 4) {
                        AssistChip(
                            onClick = {},
                            label = {
                                Text(
                                    text = "+${noteWithTags.tags.size - 4}",
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun NoteListContentPreview() {
    val now = System.currentTimeMillis()
    val sampleNotes = listOf(
        NoteWithTags(
            note = NoteEntity(
                id = 1L,
                title = "Welcome to KnowFlow",
                body = "This is a **sample** note with some content to preview.",
                createdAt = now,
                updatedAt = now,
                isFavorite = true,
            ),
            tags = listOf(TagEntity(1L, "guide")),
        ),
        NoteWithTags(
            note = NoteEntity(
                id = 2L,
                title = "Markdown Tips",
                body = "Use `**bold**`, `*italic*`, and inline code for emphasis.",
                createdAt = now,
                updatedAt = now,
                isFavorite = false,
            ),
            tags = listOf(TagEntity(1L, "guide"), TagEntity(2L, "tips")),
        ),
    )
    val sampleTags = listOf(
        TagWithCount(TagEntity(1L, "guide"), 2),
        TagWithCount(TagEntity(2L, "tips"), 1),
    )
    KnowFlowTheme {
        NoteListContent(
            state = NoteListUiState(
                notes = sampleNotes,
                tags = sampleTags,
            ),
            onSearch = {},
            onTagSelected = {},
            onToggleFavorites = {},
            onNoteClick = {},
            onNewNote = {},
            onToggleFavorite = {},
            onExport = {},
            onImport = {},
        )
    }
}
