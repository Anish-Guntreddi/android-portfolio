package dev.anish.accesscheck.ui.detail

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.anish.accesscheck.data.db.AuditEntity
import dev.anish.accesscheck.data.db.AuditItemEntity
import dev.anish.accesscheck.data.db.AuditWithItems
import dev.anish.accesscheck.data.db.ItemStatus
import dev.anish.accesscheck.data.db.SavedCheckEntity
import dev.anish.accesscheck.data.seed.ChecklistItem
import dev.anish.accesscheck.data.seed.ChecklistSeed
import dev.anish.accesscheck.domain.ReportBuilder
import dev.anish.accesscheck.ui.theme.AccessCheckTheme
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun DetailRoute(
    innerPadding: PaddingValues,
    onBack: () -> Unit,
    viewModel: DetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    DetailContent(
        state = state,
        innerPadding = innerPadding,
        onBack = onBack,
        onSetStatus = { checklistItemId, status, note ->
            viewModel.setItemStatus(checklistItemId, status, note)
        },
        onExport = {
            scope.launch {
                val snapshot = viewModel.buildSnapshot()
                val markdown = ReportBuilder.toMarkdown(snapshot)
                val sanitized = snapshot.auditName.replace(Regex("[^A-Za-z0-9_-]"), "_")
                val dir = File(context.filesDir, "exports").also { it.mkdirs() }
                val file = File(dir, "$sanitized.md").also { it.writeText(markdown) }
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file,
                )
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/markdown"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, "Export Report"))
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailContent(
    state: DetailUiState,
    innerPadding: PaddingValues,
    onBack: () -> Unit,
    onSetStatus: (String, ItemStatus, String) -> Unit,
    onExport: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    if (state is DetailUiState.Success) {
                        Text(
                            text = state.auditWithItems.audit.name,
                            maxLines = 1,
                        )
                    } else {
                        Text("Audit Detail")
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Navigate back",
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onExport) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Export report",
                        )
                    }
                },
            )
        },
    ) { scaffoldPadding ->
        when (state) {
            is DetailUiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(scaffoldPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
            is DetailUiState.Success -> {
                val itemStatusMap = state.auditWithItems.items.associateBy { it.checklistItemId }
                val expandedNotes = remember { mutableStateOf(setOf<String>()) }
                val noteValues = remember {
                    mutableStateOf(
                        state.auditWithItems.items.associate { it.checklistItemId to it.note }
                    )
                }

                LazyColumn(
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = innerPadding.calculateBottomPadding() + 8.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(scaffoldPadding),
                ) {
                    ChecklistSeed.sections.forEach { sectionName ->
                        val sectionItems = ChecklistSeed.bySection[sectionName] ?: emptyList()
                        val auditItemsInSection = sectionItems.filter { seedItem ->
                            itemStatusMap.containsKey(seedItem.id)
                        }
                        if (auditItemsInSection.isNotEmpty()) {
                            item(key = "section_$sectionName") {
                                Text(
                                    text = sectionName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(vertical = 4.dp),
                                )
                            }
                            items(auditItemsInSection, key = { it.id }) { seedItem ->
                                val auditItem = itemStatusMap[seedItem.id]
                                val currentStatus = auditItem?.status ?: ItemStatus.PENDING
                                val isExpanded = seedItem.id in expandedNotes.value
                                val noteText = noteValues.value[seedItem.id] ?: ""

                                ChecklistItemCard(
                                    item = seedItem,
                                    currentStatus = currentStatus,
                                    isNoteExpanded = isExpanded,
                                    noteText = noteText,
                                    onStatusChange = { newStatus ->
                                        onSetStatus(seedItem.id, newStatus, noteText)
                                    },
                                    onNoteToggle = {
                                        expandedNotes.value = if (isExpanded) {
                                            expandedNotes.value - seedItem.id
                                        } else {
                                            expandedNotes.value + seedItem.id
                                        }
                                    },
                                    onNoteChange = { newNote ->
                                        noteValues.value = noteValues.value + (seedItem.id to newNote)
                                        onSetStatus(seedItem.id, currentStatus, newNote)
                                    },
                                )
                            }
                        }
                    }

                    if (state.savedChecks.isNotEmpty()) {
                        item(key = "saved_checks_header") {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Attached Checks",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(vertical = 4.dp),
                            )
                        }
                        items(state.savedChecks, key = { "check_${it.id}" }) { check ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "[${check.type}]",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                    )
                                    Text(
                                        text = "${check.inputsJson} → ${check.resultSummary}",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChecklistItemCard(
    item: ChecklistItem,
    currentStatus: ItemStatus,
    isNoteExpanded: Boolean,
    noteText: String,
    onStatusChange: (ItemStatus) -> Unit,
    onNoteToggle: () -> Unit,
    onNoteChange: (String) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            AssistChip(
                onClick = {},
                label = { Text("WCAG ${item.wcagRef}", style = MaterialTheme.typography.labelSmall) },
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = item.oneLineRationale,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                listOf(ItemStatus.PASS, ItemStatus.FAIL, ItemStatus.NA).forEachIndexed { idx, status ->
                    SegmentedButton(
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = 3),
                        onClick = { onStatusChange(status) },
                        selected = currentStatus == status,
                        label = { Text(status.name) },
                    )
                }
            }
            if (isNoteExpanded) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = noteText,
                    onValueChange = onNoteChange,
                    label = { Text("Note") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                )
            }
            androidx.compose.material3.TextButton(
                onClick = onNoteToggle,
            ) {
                Text(if (isNoteExpanded) "Hide note" else "Add note")
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DetailContentPreview() {
    val items = ChecklistSeed.quickPassIds.mapIndexed { index, id ->
        AuditItemEntity(
            auditId = 1L,
            checklistItemId = id,
            status = if (index % 3 == 0) ItemStatus.PASS else if (index % 3 == 1) ItemStatus.FAIL else ItemStatus.PENDING,
        )
    }
    val auditWithItems = AuditWithItems(
        audit = AuditEntity(
            id = 1L,
            name = "Settings screen",
            appUnderTest = "com.example.app",
            createdAt = System.currentTimeMillis(),
        ),
        items = items,
    )
    val savedChecks = listOf(
        SavedCheckEntity(
            id = 1L,
            auditId = 1L,
            type = "CONTRAST",
            inputsJson = "#777777 on #FFFFFF",
            resultSummary = "4.48 - FAIL AA",
        ),
    )
    AccessCheckTheme {
        DetailContent(
            state = DetailUiState.Success(
                auditWithItems = auditWithItems,
                savedChecks = savedChecks,
                checklistItems = ChecklistSeed.items.associateBy { it.id },
            ),
            innerPadding = PaddingValues(0.dp),
            onBack = {},
            onSetStatus = { _, _, _ -> },
            onExport = {},
        )
    }
}
