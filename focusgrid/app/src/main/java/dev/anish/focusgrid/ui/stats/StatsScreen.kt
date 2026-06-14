package dev.anish.focusgrid.ui.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.anish.focusgrid.ui.theme.FocusGridTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun StatsRoute(
    innerPadding: PaddingValues,
    viewModel: StatsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    StatsContent(
        state = state,
        innerPadding = innerPadding,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsContent(
    state: StatsUiState,
    innerPadding: PaddingValues,
) {
    Scaffold(
        topBar = { TopAppBar(title = { Text("Stats") }) },
    ) { scaffoldPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(scaffoldPadding)
                .padding(bottom = innerPadding.calculateBottomPadding())
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            CompletionRateCard(completionRate = state.completionRateThisWeek)
            FocusBarChartCard(focusMinutesPerDay = state.focusMinutesPerDay)
            TotalsCard(
                totalSessions = state.totalSessions,
                totalFocusMinutes = state.totalFocusMinutes,
            )
        }
    }
}

@Composable
private fun CompletionRateCard(completionRate: Double) {
    val percentage = (completionRate * 100).toInt()
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("This Week's Completion", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LinearProgressIndicator(
                    progress = { completionRate.toFloat().coerceIn(0f, 1f) },
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "$percentage%",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(start = 12.dp),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun FocusBarChartCard(focusMinutesPerDay: Map<LocalDate, Long>) {
    val dayFormatter = DateTimeFormatter.ofPattern("EEE")
    val maxMinutes = focusMinutesPerDay.values.maxOrNull()?.takeIf { it > 0 } ?: 1L
    val primaryColor = MaterialTheme.colorScheme.primary
    val surfaceVariantColor = MaterialTheme.colorScheme.surfaceVariant

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Focus Minutes — Last 7 Days", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
            ) {
                val entries = focusMinutesPerDay.entries.toList()
                if (entries.isEmpty()) return@Canvas

                val barCount = entries.size
                val totalWidth = size.width
                val totalHeight = size.height
                val barWidth = (totalWidth / barCount) * 0.6f
                val gapWidth = (totalWidth / barCount) * 0.4f

                entries.forEachIndexed { index, (_, minutes) ->
                    val barHeight = (minutes.toFloat() / maxMinutes.toFloat()) * totalHeight * 0.85f
                    val left = index * (barWidth + gapWidth) + gapWidth / 2f
                    val top = totalHeight - barHeight

                    drawRect(
                        color = if (minutes > 0) primaryColor else surfaceVariantColor,
                        topLeft = Offset(left, top),
                        size = Size(barWidth, barHeight.coerceAtLeast(4f)),
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround,
            ) {
                focusMinutesPerDay.keys.forEach { date ->
                    Text(
                        text = date.format(dayFormatter),
                        style = MaterialTheme.typography.labelSmall,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun TotalsCard(
    totalSessions: Int,
    totalFocusMinutes: Long,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceAround,
        ) {
            StatItem(
                value = "$totalSessions",
                label = "Total Sessions",
            )
            StatItem(
                value = "$totalFocusMinutes",
                label = "Total Minutes\n(7 days)",
            )
        }
    }
}

@Composable
private fun StatItem(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun StatsContentPreview() {
    val today = LocalDate.now()
    val focusMap = LinkedHashMap<LocalDate, Long>().also { map ->
        for (i in 6 downTo 0) {
            map[today.minusDays(i.toLong())] = if (i % 2 == 0) 25L else 0L
        }
    }
    FocusGridTheme {
        StatsContent(
            state = StatsUiState(
                completionRateThisWeek = 0.75,
                focusMinutesPerDay = focusMap,
                totalSessions = 12,
                totalFocusMinutes = 300L,
            ),
            innerPadding = PaddingValues(0.dp),
        )
    }
}
