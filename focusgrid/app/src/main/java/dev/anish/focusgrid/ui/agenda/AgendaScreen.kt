package dev.anish.focusgrid.ui.agenda

import android.app.DatePickerDialog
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.Task
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.anish.focusgrid.data.repo.AgendaItem
import dev.anish.focusgrid.ui.theme.FocusGridTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun AgendaRoute(
    innerPadding: PaddingValues,
    viewModel: AgendaViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    AgendaContent(
        state = state,
        innerPadding = innerPadding,
        onSelectDate = viewModel::selectDate,
        onToggleTaskDone = viewModel::toggleTaskDone,
        onToggleRoutineCompletion = { id, completed ->
            viewModel.toggleRoutineCompletion(id, state.selectedDate, completed)
        },
        onCreateTask = viewModel::createTask,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgendaContent(
    state: AgendaUiState,
    innerPadding: PaddingValues,
    onSelectDate: (LocalDate) -> Unit,
    onToggleTaskDone: (Long) -> Unit,
    onToggleRoutineCompletion: (Long, Boolean) -> Unit,
    onCreateTask: (String, LocalDate?, String?) -> Unit,
) {
    var showNewTaskDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Agenda") })
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showNewTaskDialog = true }) {
                Icon(imageVector = Icons.Filled.Add, contentDescription = "New task")
            }
        },
    ) { scaffoldPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(scaffoldPadding)
                .padding(bottom = innerPadding.calculateBottomPadding()),
        ) {
            DateChipRow(
                selectedDate = state.selectedDate,
                onSelectDate = onSelectDate,
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(state.items) { item ->
                    when (item) {
                        is AgendaItem.Task -> TaskItemCard(
                            item = item,
                            onToggle = { onToggleTaskDone(item.id) },
                        )
                        is AgendaItem.Routine -> RoutineItemCard(
                            item = item,
                            onToggle = { onToggleRoutineCompletion(item.id, item.isCompleted) },
                        )
                    }
                }
                if (state.items.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Nothing scheduled for this day",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showNewTaskDialog) {
        NewTaskDialog(
            selectedDate = state.selectedDate,
            onDismiss = { showNewTaskDialog = false },
            onCreate = { title, dueDate, notes ->
                onCreateTask(title, dueDate, notes)
                showNewTaskDialog = false
            },
        )
    }
}

@Composable
private fun DateChipRow(
    selectedDate: LocalDate,
    onSelectDate: (LocalDate) -> Unit,
) {
    val today = LocalDate.now()
    val dates = (-3..3).map { today.plusDays(it.toLong()) }
    val dayFormatter = DateTimeFormatter.ofPattern("EEE")
    val dayNumFormatter = DateTimeFormatter.ofPattern("d")

    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(dates) { date ->
            FilterChip(
                selected = date == selectedDate,
                onClick = { onSelectDate(date) },
                label = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = date.format(dayFormatter),
                            style = MaterialTheme.typography.labelSmall,
                        )
                        Text(
                            text = date.format(dayNumFormatter),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                },
            )
        }
    }
}

@Composable
private fun TaskItemCard(
    item: AgendaItem.Task,
    onToggle: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onToggle, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = if (item.isDone) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank,
                    contentDescription = if (item.isDone) "Mark undone" else "Mark done",
                    tint = if (item.isDone) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyLarge,
                    textDecoration = if (item.isDone) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!item.notes.isNullOrBlank()) {
                    Text(
                        text = item.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Filled.Task,
                contentDescription = "Task",
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun RoutineItemCard(
    item: AgendaItem.Routine,
    onToggle: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onToggle, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = if (item.isCompleted) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank,
                    contentDescription = if (item.isCompleted) "Mark incomplete" else "Mark complete",
                    tint = if (item.isCompleted) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyLarge,
                textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Filled.Loop,
                contentDescription = "Routine",
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun NewTaskDialog(
    selectedDate: LocalDate,
    onDismiss: () -> Unit,
    onCreate: (String, LocalDate?, String?) -> Unit,
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var dueDate by remember { mutableStateOf<LocalDate?>(selectedDate) }
    val dateFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Task") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Due: ${dueDate?.format(dateFormatter) ?: "None"}",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = {
                            val current = dueDate ?: LocalDate.now()
                            DatePickerDialog(
                                context,
                                { _, year, month, day ->
                                    dueDate = LocalDate.of(year, month + 1, day)
                                },
                                current.year,
                                current.monthValue - 1,
                                current.dayOfMonth,
                            ).show()
                        }
                    ) {
                        Text("Pick date")
                    }
                    if (dueDate != null) {
                        TextButton(onClick = { dueDate = null }) {
                            Text("Clear")
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (title.isNotBlank()) onCreate(title.trim(), dueDate, notes.trim()) },
                enabled = title.isNotBlank(),
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Preview(showBackground = true)
@Composable
private fun AgendaContentPreview() {
    val today = LocalDate.now()
    val sampleItems = listOf(
        AgendaItem.Task(
            id = 1L,
            title = "Review today's plan",
            notes = "Check goals for the week",
            dueDate = today,
            isDone = false,
        ),
        AgendaItem.Task(
            id = 2L,
            title = "Done task",
            notes = null,
            dueDate = today,
            isDone = true,
        ),
        AgendaItem.Routine(
            id = 1L,
            title = "Stretch",
            rule = "D:1",
            isCompleted = false,
        ),
        AgendaItem.Routine(
            id = 2L,
            title = "Gym",
            rule = "W:MON,WED,FRI",
            isCompleted = true,
        ),
    )
    FocusGridTheme {
        AgendaContent(
            state = AgendaUiState(selectedDate = today, items = sampleItems),
            innerPadding = PaddingValues(0.dp),
            onSelectDate = {},
            onToggleTaskDone = {},
            onToggleRoutineCompletion = { _, _ -> },
            onCreateTask = { _, _, _ -> },
        )
    }
}
