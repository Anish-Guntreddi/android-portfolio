package dev.anish.accesscheck.ui.contrast

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.anish.accesscheck.data.db.AuditEntity
import dev.anish.accesscheck.domain.ContrastVerdict
import dev.anish.accesscheck.ui.theme.AccessCheckTheme

@Composable
fun ContrastRoute(
    innerPadding: PaddingValues,
    viewModel: ContrastViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    ContrastContent(
        state = state,
        innerPadding = innerPadding,
        onFgHexChange = viewModel::updateFgHex,
        onBgHexChange = viewModel::updateBgHex,
        onAttachToAudit = { auditId ->
            val ratio = state.ratio
            val verdict = state.verdict
            if (ratio != null && verdict != null) {
                viewModel.attachToAudit(auditId, ratio, verdict)
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContrastContent(
    state: ContrastUiState,
    innerPadding: PaddingValues,
    onFgHexChange: (String) -> Unit,
    onBgHexChange: (String) -> Unit,
    onAttachToAudit: (Long) -> Unit,
) {
    var selectedAuditId by remember { mutableLongStateOf(state.audits.firstOrNull()?.id ?: 0L) }
    var selectedAudit by remember { mutableStateOf(state.audits.firstOrNull()) }
    var auditDropdownExpanded by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Contrast Checker") }) },
    ) { scaffoldPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(scaffoldPadding)
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    bottom = innerPadding.calculateBottomPadding() + 16.dp,
                )
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // Foreground hex
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = state.fgHex,
                    onValueChange = onFgHexChange,
                    label = { Text("Foreground (#RRGGBB)") },
                    isError = state.fgError != null,
                    supportingText = state.fgError?.let { { Text(it) } },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                ColorSwatch(hexClean = state.fgHex.trimStart('#'))
            }

            // Background hex
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = state.bgHex,
                    onValueChange = onBgHexChange,
                    label = { Text("Background (#RRGGBB)") },
                    isError = state.bgError != null,
                    supportingText = state.bgError?.let { { Text(it) } },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                ColorSwatch(hexClean = state.bgHex.trimStart('#'))
            }

            // Ratio display
            if (state.ratio != null) {
                Text(
                    // Truncate, never round up: 4.4975 must not display as a passing-looking "4.50"
                    text = "${"%.2f".format(kotlin.math.floor(state.ratio * 100) / 100.0)}:1",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }

            // Verdict chips
            if (state.verdict != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VerdictChip(label = "AA Normal", pass = state.verdict.aaNormal)
                    VerdictChip(label = "AA Large", pass = state.verdict.aaLarge)
                    VerdictChip(label = "AAA Normal", pass = state.verdict.aaaNormal)
                    VerdictChip(label = "AAA Large", pass = state.verdict.aaaLarge)
                }
            }

            // Attach to audit section
            if (state.audits.isNotEmpty()) {
                Text(
                    text = "Attach to audit",
                    style = MaterialTheme.typography.titleMedium,
                )
                ExposedDropdownMenuBox(
                    expanded = auditDropdownExpanded,
                    onExpandedChange = { auditDropdownExpanded = it },
                ) {
                    OutlinedTextField(
                        value = selectedAudit?.name ?: state.audits.firstOrNull()?.name ?: "Select audit",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Audit") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = auditDropdownExpanded)
                        },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth(),
                    )
                    ExposedDropdownMenu(
                        expanded = auditDropdownExpanded,
                        onDismissRequest = { auditDropdownExpanded = false },
                    ) {
                        state.audits.forEach { audit ->
                            DropdownMenuItem(
                                text = { Text(audit.name) },
                                onClick = {
                                    selectedAudit = audit
                                    selectedAuditId = audit.id
                                    auditDropdownExpanded = false
                                },
                            )
                        }
                    }
                }
                Button(
                    onClick = {
                        val id = selectedAudit?.id ?: state.audits.firstOrNull()?.id
                        if (id != null) onAttachToAudit(id)
                    },
                    enabled = state.ratio != null && state.verdict != null,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Attach")
                }
            }
        }
    }
}

@Composable
private fun ColorSwatch(hexClean: String) {
    val color = remember(hexClean) {
        if (hexClean.length == 6) {
            try {
                val argb = android.graphics.Color.parseColor("#$hexClean")
                Color(argb)
            } catch (e: IllegalArgumentException) {
                Color.Gray
            }
        } else {
            Color.Gray
        }
    }
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(color),
    )
}

@Composable
private fun VerdictChip(label: String, pass: Boolean) {
    FilterChip(
        selected = pass,
        onClick = {},
        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
        ),
    )
}

@Preview(showBackground = true)
@Composable
private fun ContrastContentPreview() {
    val verdict = ContrastVerdict(
        aaNormal = false,
        aaLarge = true,
        aaaNormal = false,
        aaaLarge = false,
    )
    AccessCheckTheme {
        ContrastContent(
            state = ContrastUiState(
                fgHex = "777777",
                bgHex = "FFFFFF",
                ratio = 4.48,
                verdict = verdict,
                audits = listOf(
                    AuditEntity(id = 1L, name = "Settings screen", appUnderTest = "com.example.app", createdAt = 0L),
                ),
            ),
            innerPadding = PaddingValues(0.dp),
            onFgHexChange = {},
            onBgHexChange = {},
            onAttachToAudit = {},
        )
    }
}
