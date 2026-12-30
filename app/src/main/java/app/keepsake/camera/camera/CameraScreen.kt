package app.keepsake.camera.camera

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.ImageCapture
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.keepsake.camera.pipeline.BuiltInCameras
import app.keepsake.camera.pipeline.CameraLook
import app.keepsake.camera.ui.KeepsakeSlider
import app.keepsake.camera.ui.TweakPanelContent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraScreen(
    viewModel: CameraViewModel = viewModel(),
    onImportPhoto: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showTweakSheet by remember { mutableStateOf(false) }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.onMessageShown()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .safeDrawingPadding(),
        ) {
            if (hasCameraPermission) {
                CameraContent(
                    state = state,
                    onToggleLens = viewModel::toggleLens,
                    onSelectLook = viewModel::selectLook,
                    onIntensityChange = viewModel::setIntensity,
                    onOpenTweak = { showTweakSheet = true },
                    onPhotoCaptured = viewModel::onPhotoCaptured,
                    onCameraError = viewModel::onCameraError,
                    onImportPhoto = onImportPhoto,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                CameraPermissionPrompt(
                    onRequestPermission = {
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }

    if (showTweakSheet) {
        ModalBottomSheet(
            onDismissRequest = { showTweakSheet = false },
            containerColor = Color(0xFF241E1A),
        ) {
            TweakPanelContent(
                accentHex = state.selectedLook.accentHex,
                intensity = state.intensity,
                tweaks = state.tweaks,
                dateStamp = state.dateStamp,
                baseFrameStyle = state.selectedLook.baseParams.frameStyle,
                onIntensityChange = viewModel::setIntensity,
                onTweaksChange = viewModel::setTweaks,
                onDateStampChange = viewModel::setDateStamp,
                onReset = viewModel::resetTweaks,
                onSavePreset = { name, hex ->
                    viewModel.saveCustomPreset(name, hex)
                    showTweakSheet = false
                },
            )
        }
    }
}

@Composable
private fun CameraContent(
    state: CameraUiState,
    onToggleLens: () -> Unit,
    onSelectLook: (CameraLook) -> Unit,
    onIntensityChange: (Float) -> Unit,
    onOpenTweak: () -> Unit,
    onPhotoCaptured: (ByteArray?) -> Unit,
    onCameraError: (String) -> Unit,
    onImportPhoto: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var pendingCaptureAfterStorageGrant by remember { mutableStateOf(false) }

    fun captureNow() {
        val capture = imageCapture ?: return
        capture.captureJpeg(ContextCompat.getMainExecutor(context)) { result ->
            onPhotoCaptured(result.getOrNull())
        }
    }

    val storagePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted && pendingCaptureAfterStorageGrant) {
            pendingCaptureAfterStorageGrant = false
            captureNow()
        }
    }

    fun requestCapture() {
        if (state.isSaving) return
        val needsLegacyStorage =
            Build.VERSION.SDK_INT <= Build.VERSION_CODES.P &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE,
                ) != PackageManager.PERMISSION_GRANTED
        if (needsLegacyStorage) {
            pendingCaptureAfterStorageGrant = true
            storagePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            captureNow()
        }
    }

    Box(modifier = modifier.background(Color(0xFF1A1614))) {
        CameraPreview(
            lensFacing = state.lensFacing,
            shaderParams = state.effectiveParams,
            onImageCaptureReady = { imageCapture = it },
            onError = onCameraError,
            modifier = Modifier.fillMaxSize(),
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color(0xBB1A1614), RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                (BuiltInCameras.all + state.customLooks).forEach { look ->
                    FilterChip(
                        selected = look.id == state.selectedLook.id,
                        onClick = { onSelectLook(look) },
                        label = { Text(look.name) },
                    )
                }
            }

            KeepsakeSlider(
                value = state.intensity,
                onValueChange = onIntensityChange,
                accentColor = Color(state.selectedLook.accentHex),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onImportPhoto) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = "Import photo",
                        tint = Color(0xFFF5EBDD),
                    )
                }
                TextButton(onClick = onToggleLens) {
                    Text("Flip", color = Color(0xFFF5EBDD))
                }
                Button(
                    onClick = { requestCapture() },
                    enabled = imageCapture != null && !state.isSaving,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(state.selectedLook.accentHex),
                    ),
                ) {
                    Text(if (state.isSaving) "Saving..." else "Shutter")
                }
                IconButton(onClick = onOpenTweak) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Tweak",
                        tint = Color(0xFFF5EBDD),
                    )
                }
            }
        }
    }
}

@Composable
private fun CameraPermissionPrompt(
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Keepsake needs the camera to take photos.",
            style = MaterialTheme.typography.titleMedium,
        )
        Box(modifier = Modifier.padding(top = 16.dp)) {
            Button(onClick = onRequestPermission) {
                Text("Allow camera")
            }
        }
    }
}
