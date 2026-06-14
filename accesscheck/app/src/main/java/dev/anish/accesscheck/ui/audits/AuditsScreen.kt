package dev.anish.accesscheck.ui.audits

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.anish.accesscheck.data.db.AuditEntity
import dev.anish.accesscheck.data.db.AuditItemEntity
import dev.anish.accesscheck.data.db.AuditWithItems
import dev.anish.accesscheck.data.db.ItemStatus
import dev.anish.accesscheck.data.db.TemplateEntity
import dev.anish.accesscheck.ui.theme.AccessCheckTheme

@Composable
fun AuditsRoute(
    innerPadding: PaddingValues,
    onAuditClick: (Long) -> Unit,
    viewModel: AuditsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    AuditsContent(
        state = state,
        innerPadding = innerPadding,
        onAuditClick = onAuditClick,
        onCreateAudit = viewModel::createAudit,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuditsContent(
    state: AuditsUiState,
    innerPadding: PaddingValues,
    onAuditClick: (Long) -> Unit,
    onCreateAudit: (String, String, Long) -> Unit,
) {
    var showCreateDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Audits") }) },
        floatingActionButton = {
            FloatingActionButton(onClick = { showCreateDialog = true }) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Create new audit",
                )
            }
        },
    ) { scaffoldPadding ->
        when (state) {
            is AuditsUiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(scaffoldPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
            is AuditsUiState.Success -> {
                if (state.audits.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(scaffoldPadding),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "No audits yet. Tap + to create one.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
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
                        items(state.audits, key = { it.audit.id }) { auditWithItems ->
                            AuditCard(
                                auditWithItems = auditWithItems,
                                onClick = { onAuditClick(auditWithItems.audit.id) },
                            )
                        }
                    }
                }

                if (showCreateDialog) {
                    CreateAuditDialog(
                        templates = state.templates,
                        onConfirm = { name, appUnderTest, templateId ->
                            onCreateAudit(name, appUnderTest, templateId)
                            showCreateDialog = false
                        },
                        onDismiss = { showCreateDialog = false },
                    )
                }
            }
        }
    }
}

@Composable
private fun AuditCard(
    auditWithItems: AuditWithItems,
    onClick: () -> Unit,
) {
    val total = auditWithItems.items.size
    val answered = auditWithItems.items.count { it.status != ItemStatus.PENDING }
    val progress = if (total > 0) answered.toFloat() / total else 0f

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = auditWithItems.audit.name,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = auditWithItems.audit.appUnderTest,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "$answered / $total",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateAuditDialog(
    templates: List<TemplateEntity>,
    onConfirm: (String, String, Long) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var appUnderTest by remember { mutableStateOf("") }
    var selectedTemplate by remember {
        mutableStateOf(templates.firstOrNull())
    }
    var selectedTemplateId by remember {
        mutableLongStateOf(templates.firstOrNull()?.id ?: 0L)
    }
    var templateDropdownExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Audit") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Audit name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = appUnderTest,
                    onValueChange = { appUnderTest = it },
                    label = { Text("App under test") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (templates.isNotEmpty()) {
                    ExposedDropdownMenuBox(
                        expanded = templateDropdownExpanded,
                        onExpandedChange = { templateDropdownExpanded = it },
                    ) {
                        OutlinedTextField(
                            value = selectedTemplate?.name ?: "Select template",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Template") },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = templateDropdownExpanded)
                            },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth(),
                        )
                        ExposedDropdownMenu(
                            expanded = templateDropdownExpanded,
                            onDismissRequest = { templateDropdownExpanded = false },
                        ) {
                            templates.forEach { template ->
                                DropdownMenuItem(
                                    text = { Text(template.name) },
                                    onClick = {
                                        selectedTemplate = template
                                        selectedTemplateId = template.id
                                        templateDropdownExpanded = false
                                    },
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (name.isNotBlank() && appUnderTest.isNotBlank() && selectedTemplateId != 0L) {
                        onConfirm(name.trim(), appUnderTest.trim(), selectedTemplateId)
                    }
                },
                enabled = name.isNotBlank() && appUnderTest.isNotBlank() && selectedTemplateId != 0L,
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Preview(showBackground = true)
@Composable
private fun AuditsContentPreview() {
    val templates = listOf(
        TemplateEntity(id = 1L, name = "Full audit", description = "All items", itemIds = ""),
        TemplateEntity(id = 2L, name = "Quick pass", description = "8 items", itemIds = ""),
    )
    val audits = listOf(
        AuditWithItems(
            audit = AuditEntity(id = 1L, name = "Settings screen", appUnderTest = "com.example.app", createdAt = 0L),
            items = listOf(
                AuditItemEntity(auditId = 1L, checklistItemId = "content_01", status = ItemStatus.PASS),
                AuditItemEntity(auditId = 1L, checklistItemId = "content_02", status = ItemStatus.FAIL),
                AuditItemEntity(auditId = 1L, checklistItemId = "visual_01", status = ItemStatus.PENDING),
            ),
        ),
        AuditWithItems(
            audit = AuditEntity(id = 2L, name = "Home screen", appUnderTest = "com.example.app", createdAt = 0L),
            items = listOf(
                AuditItemEntity(auditId = 2L, checklistItemId = "content_01", status = ItemStatus.PASS),
                AuditItemEntity(auditId = 2L, checklistItemId = "visual_01", status = ItemStatus.PASS),
            ),
        ),
    )
    AccessCheckTheme {
        AuditsContent(
            state = AuditsUiState.Success(audits = audits, templates = templates),
            innerPadding = PaddingValues(0.dp),
            onAuditClick = {},
            onCreateAudit = { _, _, _ -> },
        )
    }
}
