package dev.anish.accesscheck.ui.taptarget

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
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.anish.accesscheck.data.db.AuditEntity
import dev.anish.accesscheck.domain.TapTargetVerdict
import dev.anish.accesscheck.ui.theme.AccessCheckTheme

@Composable
fun TapTargetRoute(
    innerPadding: PaddingValues,
    viewModel: TapTargetViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    TapTargetContent(
        state = state,
        innerPadding = innerPadding,
        onModeChange = viewModel::updateMode,
        onWidthChange = viewModel::updateWidthInput,
        onHeightChange = viewModel::updateHeightInput,
        onDpiChange = viewModel::updateDpiInput,
        onAttachToAudit = viewModel::attachToAudit,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TapTargetContent(
    state: TapTargetUiState,
    innerPadding: PaddingValues,
    onModeChange: (TapTargetMode) -> Unit,
    onWidthChange: (String) -> Unit,
    onHeightChange: (String) -> Unit,
    onDpiChange: (String) -> Unit,
    onAttachToAudit: (Long) -> Unit,
) {
    var selectedAudit by remember { mutableStateOf(state.audits.firstOrNull()) }
    var selectedAuditId by remember { mutableLongStateOf(state.audits.firstOrNull()?.id ?: 0L) }
    var auditDropdownExpanded by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Tap Target Checker") }) },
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

            // Mode toggle
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                listOf(TapTargetMode.DP, TapTargetMode.PX_DPI).forEachIndexed { index, mode ->
                    SegmentedButton(
                        selected = state.mode == mode,
                        onClick = { onModeChange(mode) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = 2),
                        label = {
                            Text(if (mode == TapTargetMode.DP) "dp" else "px + dpi")
                        },
                    )
                }
            }

            // Width and height inputs
            when (state.mode) {
                TapTargetMode.DP -> {
                    OutlinedTextField(
                        value = state.widthInput,
                        onValueChange = onWidthChange,
                        label = { Text("Width (dp)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = state.heightInput,
                        onValueChange = onHeightChange,
                        label = { Text("Height (dp)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                TapTargetMode.PX_DPI -> {
                    OutlinedTextField(
                        value = state.widthInput,
                        onValueChange = onWidthChange,
                        label = { Text("Width (px)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = state.heightInput,
                        onValueChange = onHeightChange,
                        label = { Text("Height (px)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = state.dpiInput,
                        onValueChange = onDpiChange,
                        label = { Text("DPI") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (state.widthDp != null && state.heightDp != null) {
                        Text(
                            text = "Computed: ${"%.1f".format(state.widthDp)} × ${"%.1f".format(state.heightDp)} dp",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }

            // Verdict chips
            if (state.verdict != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VerdictChip(label = "Material 48dp", pass = state.verdict.passMaterial)
                    VerdictChip(label = "WCAG 44dp", pass = state.verdict.passWcag44)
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
                    enabled = state.verdict != null,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Attach")
                }
            }
        }
    }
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
private fun TapTargetContentPreview() {
    AccessCheckTheme {
        TapTargetContent(
            state = TapTargetUiState(
                mode = TapTargetMode.DP,
                widthInput = "48",
                heightInput = "48",
                widthDp = 48f,
                heightDp = 48f,
                verdict = TapTargetVerdict(passMaterial = true, passWcag44 = true),
                audits = listOf(
                    AuditEntity(id = 1L, name = "Settings screen", appUnderTest = "com.example.app", createdAt = 0L),
                ),
            ),
            innerPadding = PaddingValues(0.dp),
            onModeChange = {},
            onWidthChange = {},
            onHeightChange = {},
            onDpiChange = {},
            onAttachToAudit = {},
        )
    }
}
