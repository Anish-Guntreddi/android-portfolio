package dev.anish.focusgrid.ui.focus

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.anish.focusgrid.data.db.FocusSessionEntity
import dev.anish.focusgrid.data.db.RoutineEntity
import dev.anish.focusgrid.ui.theme.FocusGridTheme
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun FocusRoute(
    innerPadding: PaddingValues,
    viewModel: FocusViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.isRunning) {
        while (state.isRunning) {
            delay(1000)
            viewModel.tick()
        }
    }

    FocusContent(
        state = state,
        innerPadding = innerPadding,
        onStart = viewModel::start,
        onStop = viewModel::stop,
        onLabelChange = viewModel::setLabel,
        onSelectRoutine = viewModel::selectRoutine,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusContent(
    state: FocusUiState,
    innerPadding: PaddingValues,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onLabelChange: (String) -> Unit,
    onSelectRoutine: (Long?) -> Unit,
) {
    Scaffold(
        topBar = { TopAppBar(title = { Text("Focus") }) },
    ) { scaffoldPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(scaffoldPadding)
                .padding(bottom = innerPadding.calculateBottomPadding()),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                TimerDisplay(
                    elapsedSeconds = state.elapsedSeconds,
                    isRunning = state.isRunning,
                    onStart = onStart,
                    onStop = onStop,
                )
            }

            item {
                OutlinedTextField(
                    value = state.label,
                    onValueChange = onLabelChange,
                    label = { Text("Label (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !state.isRunning,
                )
            }

            item {
                RoutineDropdown(
                    routines = state.routines,
                    selectedRoutineId = state.selectedRoutineId,
                    onSelectRoutine = onSelectRoutine,
                    enabled = !state.isRunning,
                )
            }

            if (state.todaySessions.isNotEmpty()) {
                item {
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Today's Sessions",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                items(state.todaySessions) { session ->
                    SessionCard(session = session, routines = state.routines)
                }
            }
        }
    }
}

@Composable
private fun TimerDisplay(
    elapsedSeconds: Long,
    isRunning: Boolean,
    onStart: () -> Unit,
    onStop: () -> Unit,
) {
    val minutes = elapsedSeconds / 60
    val seconds = elapsedSeconds % 60
    val timerText = "%02d:%02d".format(minutes, seconds)

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = timerText,
            fontSize = 64.sp,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.primary,
        )
        Button(
            onClick = if (isRunning) onStop else onStart,
            modifier = Modifier.fillMaxWidth(0.5f),
        ) {
            Text(if (isRunning) "Stop" else "Start")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RoutineDropdown(
    routines: List<RoutineEntity>,
    selectedRoutineId: Long?,
    onSelectRoutine: (Long?) -> Unit,
    enabled: Boolean,
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedRoutine = routines.firstOrNull { it.id == selectedRoutineId }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { if (enabled) expanded = !expanded },
    ) {
        OutlinedTextField(
            value = selectedRoutine?.title ?: "None",
            onValueChange = {},
            readOnly = true,
            label = { Text("Routine (optional)") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled),
            enabled = enabled,
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            DropdownMenuItem(
                text = { Text("None") },
                onClick = { onSelectRoutine(null); expanded = false },
            )
            routines.forEach { routine ->
                DropdownMenuItem(
                    text = { Text(routine.title) },
                    onClick = { onSelectRoutine(routine.id); expanded = false },
                )
            }
        }
    }
}

@Composable
private fun SessionCard(
    session: FocusSessionEntity,
    routines: List<RoutineEntity>,
) {
    val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    val startTime = Instant.ofEpochMilli(session.startedAt)
        .atZone(ZoneId.systemDefault())
        .toLocalTime()
        .format(timeFormatter)
    val routineName = session.routineId?.let { id -> routines.firstOrNull { it.id == id }?.title }

    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = session.label.ifBlank { "Focus session" },
                    style = MaterialTheme.typography.bodyLarge,
                )
                if (routineName != null) {
                    Text(
                        text = routineName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${session.durationMinutes} min",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = startTime,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun FocusContentPreview() {
    val today = LocalDate.now()
    val startedAt = today.toEpochDay() * 86_400_000L + 9 * 3_600_000L
    val sampleSessions = listOf(
        FocusSessionEntity(
            id = 1L,
            label = "Morning focus",
            startedAt = startedAt,
            durationMinutes = 25,
        ),
        FocusSessionEntity(
            id = 2L,
            label = "Deep work",
            startedAt = startedAt + 3_600_000L,
            durationMinutes = 45,
        ),
    )
    val sampleRoutines = listOf(
        RoutineEntity(
            id = 1L,
            title = "Gym",
            rule = "W:MON,WED,FRI",
            anchorDate = today.toEpochDay(),
            createdAt = System.currentTimeMillis(),
        ),
    )
    FocusGridTheme {
        FocusContent(
            state = FocusUiState(
                isRunning = false,
                elapsedSeconds = 0L,
                label = "",
                routines = sampleRoutines,
                todaySessions = sampleSessions,
            ),
            innerPadding = PaddingValues(0.dp),
            onStart = {},
            onStop = {},
            onLabelChange = {},
            onSelectRoutine = {},
        )
    }
}
