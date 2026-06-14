package dev.anish.receiptiq.ui.capture

import android.Manifest
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview as CameraPreview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import dev.anish.receiptiq.ui.theme.ReceiptIQTheme
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

@Composable
fun CaptureRoute(
    innerPadding: PaddingValues,
    onNavigateToReview: (String) -> Unit,
    viewModel: CaptureViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    var hasCameraPermission by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasCameraPermission = granted
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) {
            val encoded = URLEncoder.encode(uri.toString(), StandardCharsets.UTF_8.toString())
            onNavigateToReview(encoded)
        }
    }

    LaunchedEffect(Unit) {
        val permission = Manifest.permission.CAMERA
        val granted = ContextCompat.checkSelfPermission(context, permission) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        hasCameraPermission = granted
        if (!granted) {
            permissionLauncher.launch(permission)
        }
    }

    CaptureContent(
        hasCameraPermission = hasCameraPermission,
        innerPadding = innerPadding,
        onGrantPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
        onPickFromGallery = {
            galleryLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        },
        onCapture = { file ->
            val uri = Uri.fromFile(file)
            val encoded = URLEncoder.encode(uri.toString(), StandardCharsets.UTF_8.toString())
            onNavigateToReview(encoded)
        },
        createCaptureFile = viewModel::createCaptureFile,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CaptureContent(
    hasCameraPermission: Boolean,
    innerPadding: PaddingValues = PaddingValues(),
    onGrantPermission: () -> Unit,
    onPickFromGallery: () -> Unit,
    onCapture: (java.io.File) -> Unit,
    createCaptureFile: () -> java.io.File,
) {
    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Capture Receipt") })
        },
    ) { scaffoldPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(scaffoldPadding)
                .padding(bottom = innerPadding.calculateBottomPadding()),
        ) {
            if (hasCameraPermission) {
                CameraPreviewWithCapture(
                    onCapture = onCapture,
                    createCaptureFile = createCaptureFile,
                    onPickFromGallery = onPickFromGallery,
                )
            } else {
                PermissionDeniedContent(
                    onGrantPermission = onGrantPermission,
                    onPickFromGallery = onPickFromGallery,
                )
            }
        }
    }
}

@Composable
private fun CameraPreviewWithCapture(
    onCapture: (java.io.File) -> Unit,
    createCaptureFile: () -> java.io.File,
    onPickFromGallery: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val previewView = remember { PreviewView(context) }
    val imageCapture = remember { ImageCapture.Builder().build() }

    LaunchedEffect(Unit) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()
            val preview = CameraPreview.Builder().build().also {
                it.surfaceProvider = previewView.surfaceProvider
            }
            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    imageCapture,
                )
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }, ContextCompat.getMainExecutor(context))
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize(),
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FloatingActionButton(
                onClick = {
                    val file = createCaptureFile()
                    val outputFileOptions = ImageCapture.OutputFileOptions.Builder(file).build()
                    imageCapture.takePicture(
                        outputFileOptions,
                        ContextCompat.getMainExecutor(context),
                        object : ImageCapture.OnImageSavedCallback {
                            override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                                onCapture(file)
                            }

                            override fun onError(exception: ImageCaptureException) {
                                exception.printStackTrace()
                            }
                        },
                    )
                },
                modifier = Modifier.size(72.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.CameraAlt,
                    contentDescription = "Take photo",
                    modifier = Modifier.size(36.dp),
                )
            }

            OutlinedButton(onClick = onPickFromGallery) {
                Icon(
                    imageVector = Icons.Filled.Image,
                    contentDescription = null,
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text("From gallery")
            }
        }
    }
}

@Composable
private fun PermissionDeniedContent(
    onGrantPermission: () -> Unit,
    onPickFromGallery: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "Camera permission is required to capture receipts.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onGrantPermission) {
            Text("Grant")
        }
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedButton(onClick = onPickFromGallery) {
            Icon(
                imageVector = Icons.Filled.Image,
                contentDescription = null,
            )
            Spacer(modifier = Modifier.size(8.dp))
            Text("From gallery")
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CaptureContentPermissionDeniedPreview() {
    ReceiptIQTheme {
        CaptureContent(
            hasCameraPermission = false,
            onGrantPermission = {},
            onPickFromGallery = {},
            onCapture = {},
            createCaptureFile = { java.io.File("") },
        )
    }
}
