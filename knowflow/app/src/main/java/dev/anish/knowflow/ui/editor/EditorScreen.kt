package dev.anish.knowflow.ui.editor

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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import dev.anish.knowflow.ui.markdown.MarkdownBody
import dev.anish.knowflow.ui.theme.KnowFlowTheme

@Composable
fun EditorRoute(
    navController: NavController,
    viewModel: EditorViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.savedNoteId) {
        if (state.savedNoteId != null) {
            navController.navigateUp()
        }
    }

    EditorContent(
        state = state,
        onTitleChange = viewModel::onTitleChange,
        onBodyChange = viewModel::onBodyChange,
        onTagsChange = viewModel::onTagsChange,
        onTogglePreview = viewModel::onTogglePreview,
        onSave = viewModel::save,
        onBack = { navController.navigateUp() },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorContent(
    state: EditorUiState,
    onTitleChange: (String) -> Unit,
    onBodyChange: (String) -> Unit,
    onTagsChange: (String) -> Unit,
    onTogglePreview: () -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (state.noteId == -1L) "New Note" else "Edit Note",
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
                    TextButton(
                        onClick = onSave,
                        enabled = !state.isSaving,
                    ) {
                        Text("Save")
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = state.title,
                onValueChange = onTitleChange,
                label = { Text("Title") },
                singleLine = true,
                isError = state.error != null,
                supportingText = state.error?.let { { Text(it) } },
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = state.tags,
                onValueChange = onTagsChange,
                label = { Text("Tags (comma separated)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { if (state.isPreviewMode) onTogglePreview() },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = "Edit",
                        color = if (!state.isPreviewMode) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurface,
                    )
                }
                OutlinedButton(
                    onClick = { if (!state.isPreviewMode) onTogglePreview() },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = "Preview",
                        color = if (state.isPreviewMode) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (state.isPreviewMode) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 16.dp),
                ) {
                    MarkdownBody(
                        markdown = state.body,
                        onWikiLinkClick = {},
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else {
                OutlinedTextField(
                    value = state.body,
                    onValueChange = onBodyChange,
                    label = { Text("Body") },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = FontFamily.Monospace,
                    ),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 16.dp),
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun EditorContentEditPreview() {
    KnowFlowTheme {
        EditorContent(
            state = EditorUiState(
                noteId = -1L,
                title = "Sample Note",
                body = "# Hello\n\nThis is a **sample** note.",
                tags = "guide, tips",
                isPreviewMode = false,
            ),
            onTitleChange = {},
            onBodyChange = {},
            onTagsChange = {},
            onTogglePreview = {},
            onSave = {},
            onBack = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun EditorContentPreviewMode() {
    KnowFlowTheme {
        EditorContent(
            state = EditorUiState(
                noteId = 1L,
                title = "Existing Note",
                body = "# Hello\n\nThis is **bold** and *italic* text.\n\n- Item 1\n- Item 2",
                tags = "guide",
                isPreviewMode = true,
            ),
            onTitleChange = {},
            onBodyChange = {},
            onTagsChange = {},
            onTogglePreview = {},
            onSave = {},
            onBack = {},
        )
    }
}
