package dev.anish.macrolens.ui.trends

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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.anish.macrolens.domain.Macros
import dev.anish.macrolens.ui.theme.MacroLensTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun TrendsRoute(
    innerPadding: PaddingValues,
    viewModel: TrendsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    TrendsContent(state = state, innerPadding = innerPadding)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrendsContent(
    state: TrendsUiState,
    innerPadding: PaddingValues = PaddingValues(),
) {
    Scaffold(
        topBar = { TopAppBar(title = { Text("Trends") }) },
    ) { scaffoldPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(scaffoldPadding)
                .padding(bottom = innerPadding.calculateBottomPadding())
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "7-Day Calories",
                style = MaterialTheme.typography.titleMedium,
            )

            if (state.series.isNotEmpty()) {
                KcalBarChart(
                    series = state.series,
                    goalKcal = state.goals.kcal,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "7-Day Protein",
                style = MaterialTheme.typography.titleMedium,
            )

            if (state.series.isNotEmpty()) {
                ProteinBarChart(
                    series = state.series,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                )
            }

            HorizontalDivider()

            // Summary stats
            Text(
                text = "Weekly summary",
                style = MaterialTheme.typography.titleMedium,
            )

            SummaryRow(label = "Week total", value = "%.0f kcal".format(state.weekTotalKcal))
            SummaryRow(label = "Daily average", value = "%.0f kcal".format(state.dailyAvgKcal))

            val diffKcal = state.dailyAvgKcal - state.goals.kcal
            val diffLabel = when {
                state.goals.kcal == 0.0 -> "No goal set"
                diffKcal > 0 -> "+%.0f kcal vs goal".format(diffKcal)
                diffKcal < 0 -> "%.0f kcal vs goal".format(diffKcal)
                else -> "On target"
            }
            SummaryRow(label = "Avg vs goal", value = diffLabel)

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

private val dayFormatter = DateTimeFormatter.ofPattern("EEE")

@Composable
private fun KcalBarChart(
    series: List<Pair<LocalDate, Macros>>,
    goalKcal: Double,
    modifier: Modifier = Modifier,
) {
    val barColor = MaterialTheme.colorScheme.primary
    val goalColor = MaterialTheme.colorScheme.error
    val labelColor = MaterialTheme.colorScheme.onSurface
    val labelStyle = MaterialTheme.typography.labelSmall

    val maxKcal = maxOf(series.maxOf { it.second.kcal }, goalKcal, 1.0)

    // Day-of-week labels below
    Column {
        Canvas(modifier = modifier) {
            drawKcalBars(series, maxKcal, goalKcal, barColor, goalColor)
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            series.forEach { (date, _) ->
                Text(
                    text = date.format(dayFormatter),
                    style = labelStyle,
                    color = labelColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

private fun DrawScope.drawKcalBars(
    series: List<Pair<LocalDate, Macros>>,
    maxKcal: Double,
    goalKcal: Double,
    barColor: Color,
    goalColor: Color,
) {
    val n = series.size
    if (n == 0) return

    val totalWidth = size.width
    val totalHeight = size.height
    val barWidth = totalWidth / (n * 2f) // gap = barWidth
    val gap = barWidth

    series.forEachIndexed { i, (_, macros) ->
        val barH = (macros.kcal / maxKcal * totalHeight).toFloat()
        val left = i * (barWidth + gap) + gap / 2f
        val top = totalHeight - barH
        drawRect(
            color = barColor,
            topLeft = Offset(left, top),
            size = Size(barWidth, barH),
        )
    }

    // Goal line
    if (goalKcal > 0) {
        val goalY = (totalHeight - (goalKcal / maxKcal * totalHeight)).toFloat()
        drawLine(
            color = goalColor,
            start = Offset(0f, goalY),
            end = Offset(totalWidth, goalY),
            strokeWidth = 2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f)),
        )
    }
}

@Composable
private fun ProteinBarChart(
    series: List<Pair<LocalDate, Macros>>,
    modifier: Modifier = Modifier,
) {
    val barColor = MaterialTheme.colorScheme.secondary
    val labelColor = MaterialTheme.colorScheme.onSurface
    val labelStyle = MaterialTheme.typography.labelSmall
    val maxProtein = maxOf(series.maxOf { it.second.protein }, 1.0)

    Column {
        Canvas(modifier = modifier) {
            val n = series.size
            if (n == 0) return@Canvas
            val totalWidth = size.width
            val totalHeight = size.height
            val barWidth = totalWidth / (n * 2f)
            val gap = barWidth

            series.forEachIndexed { i, (_, macros) ->
                val barH = (macros.protein / maxProtein * totalHeight).toFloat()
                val left = i * (barWidth + gap) + gap / 2f
                val top = totalHeight - barH
                drawRect(
                    color = barColor,
                    topLeft = Offset(left, top),
                    size = Size(barWidth, barH),
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            series.forEach { (date, _) ->
                Text(
                    text = date.format(dayFormatter),
                    style = labelStyle,
                    color = labelColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

// ── Preview ───────────────────────────────────────────────────────────────────

@Preview(showBackground = true)
@Composable
private fun TrendsContentPreview() {
    val today = LocalDate.now()
    val series = (6 downTo 0).map { daysAgo ->
        val date = today.minusDays(daysAgo.toLong())
        date to Macros(
            kcal = (1400 + daysAgo * 120).toDouble(),
            protein = (80 + daysAgo * 5).toDouble(),
            carbs = (180 + daysAgo * 10).toDouble(),
            fat = (50 + daysAgo * 3).toDouble(),
        )
    }

    MacroLensTheme {
        TrendsContent(
            state = TrendsUiState(
                series = series,
                goals = Macros(2000.0, 150.0, 250.0, 70.0),
                weekTotalKcal = series.sumOf { it.second.kcal },
                dailyAvgKcal = series.sumOf { it.second.kcal } / 7.0,
            ),
        )
    }
}
