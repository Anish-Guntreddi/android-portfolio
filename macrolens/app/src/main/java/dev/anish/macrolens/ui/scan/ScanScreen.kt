package dev.anish.macrolens.ui.scan

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview as CameraPreview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import dev.anish.macrolens.domain.Food
import dev.anish.macrolens.ui.components.PortionSheetContent
import dev.anish.macrolens.ui.theme.MacroLensTheme
import java.util.concurrent.Executors

@Composable
fun ScanRoute(
    innerPadding: PaddingValues,
    onNavigateToToday: () -> Unit,
    viewModel: ScanViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var hasCameraPermission by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        hasCameraPermission = granted
        if (!granted) permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    // Navigate to Today after logging
    LaunchedEffect(state.lookupState) {
        if (state.lookupState is ScanLookupState.Logged) {
            viewModel.reset()
            onNavigateToToday()
        }
    }

    ScanContent(
        state = state,
        hasCameraPermission = hasCameraPermission,
        innerPadding = innerPadding,
        onGrantPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
        onBarcodeDetected = viewModel::onBarcodeDetected,
        onManualBarcodeChange = viewModel::onManualBarcodeChange,
        onManualLookup = viewModel::onManualLookup,
        onCreateManually = viewModel::onCreateManually,
        onManualFoodCreate = viewModel::onManualFoodCreate,
        onLogPortion = viewModel::logPortion,
        onReset = viewModel::reset,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanContent(
    state: ScanUiState,
    hasCameraPermission: Boolean,
    innerPadding: PaddingValues = PaddingValues(),
    onGrantPermission: () -> Unit,
    onBarcodeDetected: (String) -> Unit,
    onManualBarcodeChange: (String) -> Unit,
    onManualLookup: () -> Unit,
    onCreateManually: () -> Unit,
    onManualFoodCreate: (String, Double, Double, Double, Double) -> Unit,
    onLogPortion: (Food, Double, String) -> Unit,
    onReset: () -> Unit,
) {
    val portionSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showPortionSheet by remember { mutableStateOf(false) }

    // Open portion sheet when food is found
    LaunchedEffect(state.lookupState) {
        showPortionSheet = state.lookupState is ScanLookupState.Found
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Scan") }) },
    ) { scaffoldPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(scaffoldPadding)
                .padding(bottom = innerPadding.calculateBottomPadding())
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Camera preview (3:2 aspect, ~240dp tall)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp),
            ) {
                if (hasCameraPermission) {
                    BarcodeCameraPreview(
                        onBarcodeDetected = onBarcodeDetected,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    PermissionDeniedSection(
                        onGrantPermission = onGrantPermission,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            // Manual barcode entry
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Or enter barcode manually",
                    style = MaterialTheme.typography.labelLarge,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedTextField(
                        value = state.manualBarcode,
                        onValueChange = onManualBarcodeChange,
                        label = { Text("Enter barcode") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = onManualLookup,
                        enabled = state.manualBarcode.isNotBlank() &&
                            state.lookupState !is ScanLookupState.Loading,
                    ) {
                        Text("Look up")
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

            // Lookup state feedback
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                when (val ls = state.lookupState) {
                    ScanLookupState.Idle -> Unit

                    ScanLookupState.Loading -> {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            Text("Looking up barcode…")
                        }
                    }

                    is ScanLookupState.Found -> {
                        // Handled via portion sheet below; show brief confirmation
                        Text(
                            text = "Found: ${ls.food.name}",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    is ScanLookupState.NotFound -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Food not found for barcode: ${ls.barcode}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                            )
                            OutlinedButton(onClick = onCreateManually) {
                                Text("Create manually")
                            }
                            TextButton(onClick = onReset) { Text("Try again") }
                        }
                    }

                    ScanLookupState.ManualCreate -> {
                        ManualFoodForm(
                            onSave = onManualFoodCreate,
                            onCancel = onReset,
                        )
                    }

                    ScanLookupState.Logged -> Unit // navigated away
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // Portion sheet
    val foundFood = (state.lookupState as? ScanLookupState.Found)?.food
    if (showPortionSheet && foundFood != null) {
        ModalBottomSheet(
            onDismissRequest = {
                showPortionSheet = false
                onReset()
            },
            sheetState = portionSheetState,
        ) {
            PortionSheetContent(
                food = foundFood,
                onDismiss = {
                    showPortionSheet = false
                    onReset()
                },
                onAdd = { grams, meal ->
                    showPortionSheet = false
                    onLogPortion(foundFood, grams, meal)
                },
            )
        }
    }
}

@androidx.annotation.OptIn(androidx.camera.core.ExperimentalGetImage::class)
@Composable
private fun BarcodeCameraPreview(
    onBarcodeDetected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context) }
    val analyzerExecutor = remember { Executors.newSingleThreadExecutor() }
    val barcodeScanner = remember { BarcodeScanning.getClient() }

    LaunchedEffect(Unit) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()

            val preview = CameraPreview.Builder().build().also {
                it.surfaceProvider = previewView.surfaceProvider
            }

            val imageAnalysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also { analysis ->
                    analysis.setAnalyzer(analyzerExecutor) { imageProxy: ImageProxy ->
                        val mediaImage = imageProxy.image
                        if (mediaImage != null) {
                            val image = InputImage.fromMediaImage(
                                mediaImage,
                                imageProxy.imageInfo.rotationDegrees,
                            )
                            barcodeScanner.process(image)
                                .addOnSuccessListener { barcodes ->
                                    barcodes.firstOrNull()?.rawValue?.let { barcode ->
                                        onBarcodeDetected(barcode)
                                    }
                                }
                                .addOnCompleteListener {
                                    imageProxy.close()
                                }
                        } else {
                            imageProxy.close()
                        }
                    }
                }

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    imageAnalysis,
                )
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }, ContextCompat.getMainExecutor(context))
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier,
    )
}

@Composable
private fun PermissionDeniedSection(
    onGrantPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "Camera permission required to scan barcodes.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Button(onClick = onGrantPermission) { Text("Grant permission") }
    }
}

@Composable
private fun ManualFoodForm(
    onSave: (name: String, kcal: Double, protein: Double, carbs: Double, fat: Double) -> Unit,
    onCancel: () -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var kcalText by remember { mutableStateOf("") }
    var proteinText by remember { mutableStateOf("") }
    var carbsText by remember { mutableStateOf("") }
    var fatText by remember { mutableStateOf("") }

    val kcal = kcalText.toDoubleOrNull()
    val protein = proteinText.toDoubleOrNull()
    val carbs = carbsText.toDoubleOrNull()
    val fat = fatText.toDoubleOrNull()
    val valid = name.isNotBlank() && kcal != null && protein != null && carbs != null && fat != null

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = "Create food manually",
            style = MaterialTheme.typography.titleMedium,
        )
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Food name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = "Per 100 g",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = kcalText,
                onValueChange = { kcalText = it },
                label = { Text("kcal") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = proteinText,
                onValueChange = { proteinText = it },
                label = { Text("Protein g") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = carbsText,
                onValueChange = { carbsText = it },
                label = { Text("Carbs g") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = fatText,
                onValueChange = { fatText = it },
                label = { Text("Fat g") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            TextButton(onClick = onCancel, modifier = Modifier.weight(1f)) {
                Text("Cancel")
            }
            Button(
                onClick = { onSave(name, kcal!!, protein!!, carbs!!, fat!!) },
                enabled = valid,
                modifier = Modifier.weight(1f),
            ) {
                Text("Create")
            }
        }
    }
}

// ── Previews ──────────────────────────────────────────────────────────────────

@Preview(showBackground = true)
@Composable
private fun ScanContentIdlePreview() {
    MacroLensTheme {
        ScanContent(
            state = ScanUiState(),
            hasCameraPermission = false,
            onGrantPermission = {},
            onBarcodeDetected = {},
            onManualBarcodeChange = {},
            onManualLookup = {},
            onCreateManually = {},
            onManualFoodCreate = { _, _, _, _, _ -> },
            onLogPortion = { _, _, _ -> },
            onReset = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ScanContentNotFoundPreview() {
    MacroLensTheme {
        ScanContent(
            state = ScanUiState(lookupState = ScanLookupState.NotFound("1234567890")),
            hasCameraPermission = false,
            onGrantPermission = {},
            onBarcodeDetected = {},
            onManualBarcodeChange = {},
            onManualLookup = {},
            onCreateManually = {},
            onManualFoodCreate = { _, _, _, _, _ -> },
            onLogPortion = { _, _, _ -> },
            onReset = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ScanContentManualCreatePreview() {
    MacroLensTheme {
        ScanContent(
            state = ScanUiState(lookupState = ScanLookupState.ManualCreate),
            hasCameraPermission = false,
            onGrantPermission = {},
            onBarcodeDetected = {},
            onManualBarcodeChange = {},
            onManualLookup = {},
            onCreateManually = {},
            onManualFoodCreate = { _, _, _, _, _ -> },
            onLogPortion = { _, _, _ -> },
            onReset = {},
        )
    }
}
