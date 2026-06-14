package dev.anish.knowflow.ui.detail

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import dev.anish.knowflow.data.db.NoteEntity
import dev.anish.knowflow.data.db.NoteWithTags
import dev.anish.knowflow.data.db.TagEntity
import dev.anish.knowflow.ui.markdown.MarkdownBody
import dev.anish.knowflow.ui.theme.KnowFlowTheme

@Composable
fun DetailRoute(
    navController: NavController,
    viewModel: DetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.isDeleted) {
        if (state.isDeleted) {
            navController.popBackStack()
        }
    }

    LaunchedEffect(state.wikiLinkTarget) {
        val target = state.wikiLinkTarget
        if (target != null) {
            navController.navigate("detail/$target")
            viewModel.clearWikiLinkNavigation()
        }
    }

    val createNoteTitle = state.createNoteTitle
    if (createNoteTitle != null) {
        AlertDialog(
            onDismissRequest = { viewModel.clearCreateNote() },
            title = { Text("Note not found") },
            text = { Text("Create a new note titled \"$createNoteTitle\"?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearCreateNote()
                        val encodedTitle = Uri.encode(createNoteTitle)
                        navController.navigate("editor/-1?title=$encodedTitle")
                    },
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.clearCreateNote() }) {
                    Text("Cancel")
                }
            },
        )
    }

    DetailContent(
        state = state,
        onBack = { navController.navigateUp() },
        onEdit = {
            val noteId = state.note?.note?.id
            if (noteId != null) {
                navController.navigate("editor/$noteId")
            }
        },
        onDelete = { viewModel.showDeleteConfirmation() },
        onConfirmDelete = { viewModel.delete() },
        onDismissDelete = { viewModel.dismissDeleteDialog() },
        onToggleFavorite = { viewModel.toggleFavorite() },
        onBacklinkClick = { id -> navController.navigate("detail/$id") },
        onWikiLinkClick = { target -> viewModel.onWikiLinkClick(target) },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailContent(
    state: DetailUiState,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onConfirmDelete: () -> Unit,
    onDismissDelete: () -> Unit,
    onToggleFavorite: () -> Unit,
    onBacklinkClick: (Long) -> Unit,
    onWikiLinkClick: (String) -> Unit,
) {
    val note = state.note
    val isFavorite = note?.note?.isFavorite ?: false

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = note?.note?.title ?: "",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.Star,
                            contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                        )
                    }
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Filled.Create,
                            contentDescription = "Edit note",
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = "Delete note",
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        if (note != null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                MarkdownBody(
                    markdown = note.note.body,
                    onWikiLinkClick = onWikiLinkClick,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (note.tags.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        note.tags.forEach { tag ->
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
                    }
                }

                if (state.backlinks.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Backlinks",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    state.backlinks.forEach { backlink ->
                        BacklinkCard(
                            note = backlink,
                            onClick = { onBacklinkClick(backlink.id) },
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (state.showDeleteDialog) {
        AlertDialog(
            onDismissRequest = onDismissDelete,
            title = { Text("Delete note") },
            text = { Text("Delete \"${note?.note?.title}\"? This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = onConfirmDelete) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDelete) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun BacklinkCard(
    note: NoteEntity,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = note.title,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(12.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun DetailContentPreview() {
    val now = System.currentTimeMillis()
    KnowFlowTheme {
        DetailContent(
            state = DetailUiState(
                note = NoteWithTags(
                    note = NoteEntity(
                        id = 1L,
                        title = "Welcome to KnowFlow",
                        body = "# Welcome\n\nThis is a **sample** note.\n\nTry [[Markdown Tips]] for more.",
                        createdAt = now,
                        updatedAt = now,
                        isFavorite = true,
                    ),
                    tags = listOf(TagEntity(1L, "guide")),
                ),
                backlinks = listOf(
                    NoteEntity(
                        id = 2L,
                        title = "Getting Started",
                        body = "Read the [[Welcome to KnowFlow]] note first.",
                        createdAt = now,
                        updatedAt = now,
                    ),
                ),
            ),
            onBack = {},
            onEdit = {},
            onDelete = {},
            onConfirmDelete = {},
            onDismissDelete = {},
            onToggleFavorite = {},
            onBacklinkClick = {},
            onWikiLinkClick = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun DeleteDialogPreview() {
    val now = System.currentTimeMillis()
    KnowFlowTheme {
        DetailContent(
            state = DetailUiState(
                note = NoteWithTags(
                    note = NoteEntity(
                        id = 1L,
                        title = "Sample Note",
                        body = "Some content here.",
                        createdAt = now,
                        updatedAt = now,
                    ),
                    tags = emptyList(),
                ),
                showDeleteDialog = true,
            ),
            onBack = {},
            onEdit = {},
            onDelete = {},
            onConfirmDelete = {},
            onDismissDelete = {},
            onToggleFavorite = {},
            onBacklinkClick = {},
            onWikiLinkClick = {},
        )
    }
}
