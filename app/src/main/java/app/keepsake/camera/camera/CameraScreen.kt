package app.keepsake.camera.camera

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaActionSound
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.ImageCapture
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.FlashAuto
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.keepsake.camera.fonts.FontManager
import app.keepsake.camera.fonts.FontRef
import app.keepsake.camera.pipeline.AspectRatioOption
import app.keepsake.camera.pipeline.BuiltInCameras
import app.keepsake.camera.pipeline.CameraLook
import app.keepsake.camera.pipeline.DateStampPosition
import app.keepsake.camera.pipeline.DateStampStyle
import app.keepsake.camera.pipeline.PhotoOverlayRenderer
import app.keepsake.camera.ui.FramedViewfinderContainer
import app.keepsake.camera.ui.MaterialCenteredSlider
import app.keepsake.camera.ui.MiniCameraChip
import app.keepsake.camera.ui.SnapseedBottomDock
import app.keepsake.camera.ui.SnapseedGestureOverlay
import app.keepsake.camera.ui.TuneDockTab
import app.keepsake.camera.ui.TuneParam
import app.keepsake.camera.ui.UriThumbnail
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun CameraScreen(
    viewModel: CameraViewModel,
    onBackToShelf: () -> Unit,
    onOpenGallery: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var tuningActive by remember { mutableStateOf(false) }
    var activeDockTab by remember { mutableStateOf(TuneDockTab.DIAL) }
    var activeParam by remember { mutableStateOf(TuneParam.EXPOSURE) }

    BackHandler {
        if (tuningActive) tuningActive = false else onBackToShelf()
    }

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
        containerColor = Color(0xFF1A1512),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            if (hasCameraPermission) {
                CameraBodyContent(
                    state = state,
                    tuningActive = tuningActive,
                    activeDockTab = activeDockTab,
                    activeParam = activeParam,
                    onToggleTuning = {
                        tuningActive = !tuningActive
                        if (!tuningActive) activeDockTab = TuneDockTab.DIAL
                    },
                    onExitTuning = {
                        tuningActive = false
                        activeDockTab = TuneDockTab.DIAL
                    },
                    onDockTabChange = { activeDockTab = it },
                    onSelectParam = { activeParam = it },
                    onTuneValueChange = { param, value ->
                        val (nextI, nextT) = param.write(value, state.intensity, state.tweaks)
                        viewModel.setIntensity(nextI)
                        viewModel.setTweaks(nextT)
                    },
                    onTweaksChange = viewModel::setTweaks,
                    onDateStampChange = viewModel::setDateStamp,
                    onSelectAspectRatio = viewModel::setAspectRatio,
                    onResetTweaks = viewModel::resetTweaks,
                    onSavePreset = { name, hex -> viewModel.saveCustomPreset(name, hex) },
                    onBackToShelf = onBackToShelf,
                    onOpenGallery = onOpenGallery,
                    onToggleLens = viewModel::toggleLens,
                    onCycleFlash = viewModel::cycleFlash,
                    onCycleTimer = viewModel::cycleTimer,
                    onZoomBoundsReady = viewModel::setZoomBounds,
                    onZoomChange = viewModel::setZoomRatio,
                    onCountdownChange = viewModel::setCountdown,
                    onSelectLook = viewModel::selectLook,
                    onIntensityChange = viewModel::setIntensity,
                    onPhotoCaptured = viewModel::onPhotoCaptured,
                    onCameraError = viewModel::onCameraError,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                CameraPermissionPrompt(
                    onRequestPermission = {
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    },
                    onBackToShelf = onBackToShelf,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
private fun CameraBodyContent(
    state: CameraUiState,
    tuningActive: Boolean,
    activeDockTab: TuneDockTab,
    activeParam: TuneParam,
    onToggleTuning: () -> Unit,
    onExitTuning: () -> Unit,
    onDockTabChange: (TuneDockTab) -> Unit,
    onSelectParam: (TuneParam) -> Unit,
    onTuneValueChange: (TuneParam, Float) -> Unit,
    onTweaksChange: (app.keepsake.camera.pipeline.LookTweakState) -> Unit,
    onDateStampChange: (app.keepsake.camera.pipeline.DateStampConfig) -> Unit,
    onSelectAspectRatio: (AspectRatioOption) -> Unit,
    onResetTweaks: () -> Unit,
    onSavePreset: (String, Long) -> Unit,
    onBackToShelf: () -> Unit,
    onOpenGallery: () -> Unit,
    onToggleLens: () -> Unit,
    onCycleFlash: () -> Unit,
    onCycleTimer: () -> Unit,
    onZoomBoundsReady: (Float, Float) -> Unit,
    onZoomChange: (Float) -> Unit,
    onCountdownChange: (Int) -> Unit,
    onSelectLook: (CameraLook) -> Unit,
    onIntensityChange: (Float) -> Unit,
    onPhotoCaptured: (ByteArray?) -> Unit,
    onCameraError: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var pendingCaptureAfterStorageGrant by remember { mutableStateOf(false) }
    var showRatioStrip by remember { mutableStateOf(false) }
    val shutterSound = remember {
        runCatching { MediaActionSound().apply { load(MediaActionSound.SHUTTER_CLICK) } }.getOrNull()
    }
    DisposableEffect(Unit) {
        onDispose { shutterSound?.release() }
    }

    val accentColor = Color(state.selectedLook.accentHex)

    fun fireCapture() {
        val capture = imageCapture ?: return
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        if (state.settings.shutterSound) {
            try {
                shutterSound?.play(MediaActionSound.SHUTTER_CLICK)
            } catch (_: Exception) {
                // Ignore if device audio subsystem rejects shutter sound.
            }
        }
        capture.captureJpeg(ContextCompat.getMainExecutor(context)) { result ->
            onPhotoCaptured(result.getOrNull())
        }
    }

    fun captureWithTimer() {
        val seconds = state.timerOption.seconds
        if (seconds <= 0) {
            fireCapture()
        } else {
            scope.launch {
                for (rem in seconds downTo 1) {
                    onCountdownChange(rem)
                    delay(1000)
                }
                onCountdownChange(0)
                fireCapture()
            }
        }
    }

    val storagePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted && pendingCaptureAfterStorageGrant) {
            pendingCaptureAfterStorageGrant = false
            captureWithTimer()
        }
    }

    fun requestCapture() {
        if (state.isSaving || state.countdownSeconds > 0) return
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
            captureWithTimer()
        }
    }

    Column(
        modifier = modifier.background(
            Brush.verticalGradient(listOf(Color(0xFF28211C), Color(0xFF171310))),
        ),
    ) {
        // Brushed metal top plate controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBackToShelf) {
                Icon(Icons.Rounded.GridView, contentDescription = "Shelf", tint = Color(0xFFF5EBDD))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = state.selectedLook.name,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFF5EBDD),
                )
                Box(
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(width = 36.dp, height = 3.dp)
                        .background(accentColor, CircleShape),
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = state.aspectRatio.label,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (showRatioStrip) Color(0xFF1A1512) else Color(0xFFF5EBDD),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (showRatioStrip) accentColor else Color(0x28FFFFFF))
                        .clickable { showRatioStrip = !showRatioStrip }
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                )
                IconButton(onClick = onCycleFlash) {
                    val icon = when (state.flashMode) {
                        FlashModeOption.OFF -> Icons.Rounded.FlashOff
                        FlashModeOption.ON -> Icons.Rounded.FlashOn
                        FlashModeOption.AUTO -> Icons.Rounded.FlashAuto
                    }
                    Icon(icon, contentDescription = "Flash ${state.flashMode.label}", tint = Color(0xFFF5EBDD))
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onCycleTimer)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Timer, contentDescription = "Timer", tint = Color(0xFFF5EBDD), modifier = Modifier.size(18.dp))
                    if (state.timerOption != TimerOption.OFF) {
                        Text(
                            text = state.timerOption.label,
                            color = accentColor,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(start = 2.dp),
                        )
                    }
                }
            }
        }

        // Expandable aspect ratio selector strip
        AnimatedVisibility(visible = showRatioStrip) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AspectRatioOption.entries.forEach { ratio ->
                    val selected = ratio == state.aspectRatio
                    Text(
                        text = ratio.label,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        color = if (selected) Color(0xFF1A1512) else Color(0xFFE6D9C7),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) accentColor else Color(0x28FFFFFF))
                            .border(
                                1.dp,
                                if (selected) accentColor else Color(0x33F5EBDD),
                                RoundedCornerShape(12.dp),
                            )
                            .clickable {
                                onSelectAspectRatio(ratio)
                                showRatioStrip = false
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }

        // Viewfinder window honoring exact aspect ratio & rich FrameConfig design!
        val activeFrame = state.effectiveParams.frame
        val targetAspect = state.aspectRatio.targetWidthOverHeight(isPortrait = true)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            FramedViewfinderContainer(
                frame = activeFrame,
                photoAspect = targetAspect,
                modifier = Modifier.fillMaxSize(),
            ) {
                CameraPreview(
                    lensFacing = state.lensFacing,
                    flashMode = state.flashMode.cameraXMode,
                    zoomRatio = state.zoomRatio,
                    shaderParams = state.effectiveParams,
                    onImageCaptureReady = { imageCapture = it },
                    onZoomBoundsReady = onZoomBoundsReady,
                    onError = onCameraError,
                    modifier = Modifier.fillMaxSize(),
                )

                // Live date stamp preview matching PhotoOverlayRenderer (custom fonts, format, size, glow!)
                if (state.dateStamp.enabled) {
                    val stampAlign = when (state.dateStamp.position) {
                        DateStampPosition.BOTTOM_RIGHT -> Alignment.BottomEnd
                        DateStampPosition.BOTTOM_LEFT -> Alignment.BottomStart
                        DateStampPosition.TOP_RIGHT -> Alignment.TopEnd
                    }
                    val stampText = remember(
                        state.dateStamp.style,
                        state.dateStamp.customDateText,
                        state.dateStamp.format,
                    ) {
                        PhotoOverlayRenderer.formatDateStamp(
                            System.currentTimeMillis(),
                            state.dateStamp.style,
                            state.dateStamp.customDateText,
                            state.dateStamp.format,
                        )
                    }
                    val stampFontFamily = remember(state.dateStamp.font.id) {
                        FontManager.resolveComposeFontFamily(context, state.dateStamp.font)
                    }
                    val stampColor = Color(state.dateStamp.color.argb).copy(
                        alpha = state.dateStamp.opacity.coerceIn(0.3f, 1f),
                    )
                    val stampFontStyle = if (state.dateStamp.font.id == FontRef.SERIF_ITALIC.id) {
                        FontStyle.Italic
                    } else {
                        FontStyle.Normal
                    }
                    val stampStyle = TextStyle(
                        fontFamily = stampFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontStyle = stampFontStyle,
                        fontSize = (13.5f * state.dateStamp.sizeScale.coerceIn(0.6f, 1.8f)).sp,
                        letterSpacing = (state.dateStamp.letterSpacing * 14f).sp,
                        color = stampColor,
                        shadow = if (state.dateStamp.glow > 0.02f) {
                            Shadow(
                                color = stampColor.copy(alpha = state.dateStamp.glow * 0.85f),
                                offset = Offset.Zero,
                                blurRadius = 4f + state.dateStamp.glow * 14f,
                            )
                        } else null,
                    )
                    if (state.dateStamp.style == DateStampStyle.CAMCORDER) {
                        Text(
                            text = "PLAY \u25B6",
                            style = stampStyle,
                            modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
                        )
                    }
                    Text(
                        text = stampText,
                        style = stampStyle,
                        modifier = Modifier.align(stampAlign).padding(12.dp),
                    )
                }

                // Zoom toggle pill (hidden while tuning so viewfinder stays completely clean)
                if (!tuningActive && state.maxZoom > 1.2f) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 10.dp)
                            .background(Color(0x991A1512), RoundedCornerShape(20.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        listOf(1f, 2f.coerceAtMost(state.maxZoom)).distinct().forEach { z ->
                            val active = kotlin.math.abs(state.zoomRatio - z) < 0.25f
                            Text(
                                text = "${z.toInt()}x",
                                color = if (active) accentColor else Color(0xFFF5EBDD),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { onZoomChange(z) }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                // Snapseed gesture overlay over live viewfinder (hidden while editing Frame/Date so photo stays clean!)
                SnapseedGestureOverlay(
                    tuningActive = tuningActive && activeDockTab == TuneDockTab.DIAL,
                    activeParam = activeParam,
                    baseParams = state.selectedLook.baseParams,
                    intensity = state.intensity,
                    tweaks = state.tweaks,
                    accentColor = accentColor,
                    onSelectParam = onSelectParam,
                    onValueChange = onTuneValueChange,
                    modifier = Modifier.fillMaxSize(),
                )

                // Big countdown overlay
                if (state.countdownSeconds > 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0x55000000)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "${state.countdownSeconds}",
                            fontSize = 84.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFFF4E2),
                        )
                    }
                }
            }
        }

        if (tuningActive) {
            SnapseedBottomDock(
                accentHex = state.selectedLook.accentHex,
                activeParam = activeParam,
                baseParams = state.selectedLook.baseParams,
                intensity = state.intensity,
                tweaks = state.tweaks,
                dateStamp = state.dateStamp,
                onSelectParam = onSelectParam,
                onValueChange = onTuneValueChange,
                onTweaksChange = onTweaksChange,
                onDateStampChange = onDateStampChange,
                onReset = onResetTweaks,
                onSavePreset = onSavePreset,
                onDone = onExitTuning,
                onActiveTabChange = onDockTabChange,
            )
        } else {
            // Leatherette bottom deck: slider, shutter controls, swipeable mini shelf
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        MaterialCenteredSlider(
                            param = TuneParam.STRENGTH,
                            value = state.intensity,
                            accentColor = accentColor,
                            onValueChange = onIntensityChange,
                        )
                    }
                    IconButton(onClick = onToggleTuning) {
                        Icon(Icons.Rounded.Tune, contentDescription = "Tune dials", tint = Color(0xFFF5EBDD))
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Last shot thumbnail -> Gallery
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF2D241E))
                            .border(1.dp, Color(0xFF5A4A3E), RoundedCornerShape(10.dp))
                            .clickable(onClick = onOpenGallery),
                        contentAlignment = Alignment.Center,
                    ) {
                        val last = state.lastSavedUri
                        if (last != null) {
                            UriThumbnail(uri = last, maxEdge = 160, modifier = Modifier.fillMaxSize())
                        } else {
                            Icon(Icons.Rounded.Collections, contentDescription = "Gallery", tint = Color(0xFFCBBBA5))
                        }
                    }

                    // Tactile shutter button
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFD8D0C4))
                            .padding(5.dp)
                            .clip(CircleShape)
                            .background(if (state.isSaving) Color(0xFF6B5E52) else accentColor)
                            .clickable(enabled = imageCapture != null && !state.isSaving) {
                                requestCapture()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .border(2.dp, Color.White.copy(alpha = 0.45f), CircleShape),
                        )
                    }

                    // Flip lens
                    IconButton(
                        onClick = onToggleLens,
                        modifier = Modifier
                            .size(48.dp)
                            .background(Color(0xFF2D241E), CircleShape),
                    ) {
                        Icon(Icons.Rounded.Cameraswitch, contentDescription = "Flip camera", tint = Color(0xFFF5EBDD))
                    }
                }

                // Swipeable mini shelf
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    (BuiltInCameras.all + state.customLooks).forEach { look ->
                        MiniCameraChip(
                            look = look,
                            selected = look.id == state.selectedLook.id,
                            onClick = { onSelectLook(look) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraPermissionPrompt(
    onRequestPermission: () -> Unit,
    onBackToShelf: () -> Unit,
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
            color = Color(0xFFF5EBDD),
        )
        Row(
            modifier = Modifier.padding(top = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(onClick = onBackToShelf) {
                Text("Back to shelf")
            }
            Button(onClick = onRequestPermission) {
                Text("Allow camera")
            }
        }
    }
}
