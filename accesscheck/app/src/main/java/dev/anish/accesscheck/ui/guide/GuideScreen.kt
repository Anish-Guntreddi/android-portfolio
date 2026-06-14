package dev.anish.accesscheck.ui.guide

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.anish.accesscheck.ui.theme.AccessCheckTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuideRoute(innerPadding: PaddingValues) {
    GuideContent(innerPadding = innerPadding)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuideContent(innerPadding: PaddingValues) {
    val steps = rememberGuideSteps()

    Scaffold(
        topBar = { TopAppBar(title = { Text("TalkBack Guide") }) },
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
            items(steps, key = { it.stepNumber }) { step ->
                GuideStepCard(step = step)
            }
        }
    }
}

@Composable
private fun GuideStepCard(step: GuideStep) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Step ${step.stepNumber}: ${step.title}",
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(8.dp))
            when (step) {
                is GuideStep.TextStep -> {
                    Text(
                        text = step.body,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                is GuideStep.TableStep -> {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        step.rows.forEach { (gesture, action) ->
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = gesture,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f),
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                                Text(
                                    text = action,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

sealed class GuideStep(open val stepNumber: Int, open val title: String) {
    data class TextStep(
        override val stepNumber: Int,
        override val title: String,
        val body: String,
    ) : GuideStep(stepNumber, title)

    data class TableStep(
        override val stepNumber: Int,
        override val title: String,
        val rows: List<Pair<String, String>>,
    ) : GuideStep(stepNumber, title)
}

@Composable
private fun rememberGuideSteps(): List<GuideStep> = listOf(
    GuideStep.TextStep(
        stepNumber = 1,
        title = "Enable TalkBack",
        body = "Go to Settings → Accessibility → TalkBack and toggle it On. A confirmation dialog will appear — tap OK to proceed. On Android 8 and above, you can also hold both volume keys for 3 seconds to toggle TalkBack.",
    ),
    GuideStep.TextStep(
        stepNumber = 2,
        title = "Basic Swipe Navigation",
        body = "Swipe right to move focus to the next element. Swipe left to move focus to the previous element. Double-tap anywhere on the screen to activate the currently focused element.",
    ),
    GuideStep.TextStep(
        stepNumber = 3,
        title = "Explore by Touch",
        body = "Drag your finger slowly across the screen to hear elements as you pass over them. TalkBack announces each element's content description or text as your finger touches it, without activating it.",
    ),
    GuideStep.TextStep(
        stepNumber = 4,
        title = "Reading Controls Menu",
        body = "Swipe up then right (or down then right) to open the Local Context Menu. From there, adjust the reading unit — characters, words, lines, headings, or paragraphs — to control how TalkBack moves through content.",
    ),
    GuideStep.TableStep(
        stepNumber = 5,
        title = "Common Gestures",
        rows = listOf(
            "Swipe right" to "Next element",
            "Swipe left" to "Previous element",
            "Double-tap" to "Activate focused element",
            "Swipe up then down" to "Scroll",
            "Swipe right then left" to "Home screen",
            "Swipe left then right" to "Back",
            "2-finger swipe up" to "Scroll up",
            "2-finger swipe down" to "Scroll down",
        ),
    ),
    GuideStep.TextStep(
        stepNumber = 6,
        title = "Testing Checklist Pointer",
        body = "Use the Interaction section in this app's checklist to verify TalkBack reading order, custom accessibility actions, and focus management across your screens.",
    ),
)

@OptIn(ExperimentalMaterial3Api::class)
@Preview(showBackground = true)
@Composable
private fun GuideContentPreview() {
    AccessCheckTheme {
        GuideContent(innerPadding = PaddingValues(0.dp))
    }
}
