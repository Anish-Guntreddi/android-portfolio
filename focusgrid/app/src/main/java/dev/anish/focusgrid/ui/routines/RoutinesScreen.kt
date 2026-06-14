package dev.anish.focusgrid.ui.routines

import android.Manifest
import android.app.TimePickerDialog
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AlarmOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.anish.focusgrid.data.db.RoutineEntity
import dev.anish.focusgrid.domain.RecurrenceRule
import dev.anish.focusgrid.ui.theme.FocusGridTheme
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun RoutinesRoute(
    innerPadding: PaddingValues,
    viewModel: RoutinesViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    RoutinesContent(
        state = state,
        innerPadding = innerPadding,
        onCreateRoutine = viewModel::createRoutine,
        onSetReminder = viewModel::setReminder,
        onDeleteRoutine = viewModel::deleteRoutine,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutinesContent(
    state: RoutinesUiState,
    innerPadding: PaddingValues,
    onCreateRoutine: (String, RecurrenceRule, LocalDate) -> Unit,
    onSetReminder: (Long, Int?) -> Unit,
    onDeleteRoutine: (Long) -> Unit,
) {
    var showCreateSheet by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    Scaffold(
        topBar = { TopAppBar(title = { Text("Routines") }) },
        floatingActionButton = {
            FloatingActionButton(onClick = { showCreateSheet = true }) {
                Icon(imageVector = Icons.Filled.Add, contentDescription = "New routine")
            }
        },
    ) { scaffoldPadding ->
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
            items(state.routines, key = { it.entity.id }) { item ->
                RoutineCard(
                    item = item,
                    onSetReminder = onSetReminder,
                    onDelete = { onDeleteRoutine(item.entity.id) },
                )
            }
        }
    }

    if (showCreateSheet) {
        ModalBottomSheet(
            onDismissRequest = { showCreateSheet = false },
            sheetState = sheetState,
        ) {
            CreateRoutineSheet(
                onCreate = { title, rule ->
                    onCreateRoutine(title, rule, LocalDate.now())
                    showCreateSheet = false
                },
                onDismiss = { showCreateSheet = false },
            )
        }
    }
}

@Composable
private fun RoutineCard(
    item: RoutineUiItem,
    onSetReminder: (Long, Int?) -> Unit,
    onDelete: () -> Unit,
) {
    val context = LocalContext.current
    val dateFormatter = DateTimeFormatter.ofPattern("MMM d")
    var showDeleteDialog by remember { mutableStateOf(false) }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            TimePickerDialog(
                context,
                { _, hour, _ -> onSetReminder(item.entity.id, hour) },
                item.entity.reminderHour ?: 9,
                0,
                true,
            ).show()
        }
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.entity.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = item.ruleText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    item.nextOccurrence?.let { next ->
                        Text(
                            text = "Next: ${next.format(dateFormatter)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(
                        onClick = {
                            if (item.entity.reminderHour != null) {
                                onSetReminder(item.entity.id, null)
                            } else {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    TimePickerDialog(
                                        context,
                                        { _, hour, _ -> onSetReminder(item.entity.id, hour) },
                                        9,
                                        0,
                                        true,
                                    ).show()
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = if (item.entity.reminderHour != null) Icons.Filled.Alarm else Icons.Filled.AlarmOff,
                            contentDescription = if (item.entity.reminderHour != null) "Disable reminder" else "Enable reminder",
                            tint = if (item.entity.reminderHour != null) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    item.entity.reminderHour?.let { hour ->
                        Text(
                            text = "%02d:00".format(hour),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Routine") },
            text = { Text("Delete \"${item.entity.title}\"?") },
            confirmButton = {
                TextButton(onClick = { onDelete(); showDeleteDialog = false }) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            },
        )
    }
}

private enum class RuleType { Daily, Weekly, Monthly }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CreateRoutineSheet(
    onCreate: (String, RecurrenceRule) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var ruleType by remember { mutableStateOf(RuleType.Daily) }
    var dailyInterval by remember { mutableIntStateOf(1) }
    var selectedDays by remember { mutableStateOf(setOf<DayOfWeek>()) }
    var dayOfMonth by remember { mutableIntStateOf(1) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("New Routine", style = MaterialTheme.typography.titleLarge)

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Title") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            RuleType.entries.forEachIndexed { index, type ->
                SegmentedButton(
                    selected = ruleType == type,
                    onClick = { ruleType = type; errorMsg = null },
                    shape = SegmentedButtonDefaults.itemShape(index, RuleType.entries.size),
                    label = { Text(type.name) },
                )
            }
        }

        when (ruleType) {
            RuleType.Daily -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Every", style = MaterialTheme.typography.bodyMedium)
                    TextButton(
                        onClick = { if (dailyInterval > 1) dailyInterval-- },
                        enabled = dailyInterval > 1,
                    ) { Text("-") }
                    Text("$dailyInterval", style = MaterialTheme.typography.bodyLarge)
                    TextButton(onClick = { dailyInterval++ }) { Text("+") }
                    Text("day(s)", style = MaterialTheme.typography.bodyMedium)
                }
            }
            RuleType.Weekly -> {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Days of week:", style = MaterialTheme.typography.bodyMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DayOfWeek.entries.forEach { day ->
                            FilterChip(
                                selected = day in selectedDays,
                                onClick = {
                                    selectedDays = if (day in selectedDays) {
                                        selectedDays - day
                                    } else {
                                        selectedDays + day
                                    }
                                    errorMsg = null
                                },
                                label = { Text(day.name.take(3)) },
                            )
                        }
                    }
                }
            }
            RuleType.Monthly -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("Day of month:", style = MaterialTheme.typography.bodyMedium)
                    TextButton(
                        onClick = { if (dayOfMonth > 1) dayOfMonth-- },
                        enabled = dayOfMonth > 1,
                    ) { Text("-") }
                    Text("$dayOfMonth", style = MaterialTheme.typography.bodyLarge)
                    TextButton(
                        onClick = { if (dayOfMonth < 31) dayOfMonth++ },
                        enabled = dayOfMonth < 31,
                    ) { Text("+") }
                }
            }
        }

        errorMsg?.let { msg ->
            Text(
                text = msg,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onDismiss) { Text("Cancel") }
            Spacer(modifier = Modifier.width(8.dp))
            TextButton(
                onClick = {
                    if (title.isBlank()) {
                        errorMsg = "Title is required"
                        return@TextButton
                    }
                    val rule = try {
                        when (ruleType) {
                            RuleType.Daily -> RecurrenceRule.Daily(dailyInterval)
                            RuleType.Weekly -> {
                                if (selectedDays.isEmpty()) {
                                    errorMsg = "Select at least one day"
                                    return@TextButton
                                }
                                RecurrenceRule.Weekly(selectedDays)
                            }
                            RuleType.Monthly -> RecurrenceRule.Monthly(dayOfMonth)
                        }
                    } catch (e: IllegalArgumentException) {
                        errorMsg = e.message ?: "Invalid rule"
                        return@TextButton
                    }
                    onCreate(title.trim(), rule)
                },
                enabled = title.isNotBlank(),
            ) { Text("Create") }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Preview(showBackground = true)
@Composable
private fun RoutinesContentPreview() {
    val today = LocalDate.now()
    val sampleRoutines = listOf(
        RoutineUiItem(
            entity = RoutineEntity(
                id = 1L,
                title = "Stretch",
                rule = "D:1",
                anchorDate = today.toEpochDay(),
                reminderHour = 7,
                createdAt = System.currentTimeMillis(),
            ),
            ruleText = "Every day",
            nextOccurrence = today,
        ),
        RoutineUiItem(
            entity = RoutineEntity(
                id = 2L,
                title = "Gym",
                rule = "W:MON,WED,FRI",
                anchorDate = today.toEpochDay(),
                reminderHour = null,
                createdAt = System.currentTimeMillis(),
            ),
            ruleText = "Weekly on Mon, Wed, Fri",
            nextOccurrence = today.plusDays(1),
        ),
    )
    FocusGridTheme {
        RoutinesContent(
            state = RoutinesUiState(routines = sampleRoutines),
            innerPadding = PaddingValues(0.dp),
            onCreateRoutine = { _, _, _ -> },
            onSetReminder = { _, _ -> },
            onDeleteRoutine = {},
        )
    }
}
