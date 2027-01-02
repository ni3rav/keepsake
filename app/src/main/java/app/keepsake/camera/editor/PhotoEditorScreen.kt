package app.keepsake.camera.editor

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.keepsake.camera.data.PhotoRepository
import app.keepsake.camera.pipeline.BuiltInCameras
import app.keepsake.camera.pipeline.CameraLook
import app.keepsake.camera.pipeline.DateStampConfig
import app.keepsake.camera.pipeline.LookTweakState
import app.keepsake.camera.pipeline.OffscreenPhotoRenderer
import app.keepsake.camera.pipeline.resolveEffectiveParams
import app.keepsake.camera.ui.MaterialCenteredSlider
import app.keepsake.camera.ui.SnapseedBottomDock
import app.keepsake.camera.ui.SnapseedGestureOverlay
import app.keepsake.camera.ui.TuneDockTab
import app.keepsake.camera.ui.TuneParam
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoEditorScreen(
    sourceUri: Uri,
    customLooks: List<CameraLook>,
    initialLook: CameraLook,
    saveQuality: Int,
    onSavePreset: (baseLook: CameraLook, name: String, accentHex: Long, intensity: Float, tweaks: LookTweakState, dateStamp: DateStampConfig) -> Unit,
    onSaved: (Uri) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val photos = remember { PhotoRepository(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedLook by remember { mutableStateOf(initialLook) }
    var intensity by remember { mutableFloatStateOf(initialLook.defaultIntensity) }
    var tweaks by remember { mutableStateOf(initialLook.defaultTweaks) }
    var dateStamp by remember { mutableStateOf(initialLook.defaultDateStamp) }

    var originalBytes by remember { mutableStateOf<ByteArray?>(null) }
    var previewOriginal by remember { mutableStateOf<Bitmap?>(null) }
    var previewRendered by remember { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }
    var showOriginal by remember { mutableStateOf(false) }
    var tuningActive by remember { mutableStateOf(false) }
    var activeDockTab by remember { mutableStateOf(TuneDockTab.DIAL) }
    var activeParam by remember { mutableStateOf(TuneParam.EXPOSURE) }

    val accentColor = Color(selectedLook.accentHex)
    val effectiveParams = remember(selectedLook, intensity, tweaks) {
        resolveEffectiveParams(selectedLook.baseParams, intensity, tweaks)
    }

    LaunchedEffect(sourceUri) {
        isLoading = true
        runCatching {
            val bytes = photos.readBytes(sourceUri)
            val preview = OffscreenPhotoRenderer.decodeOrientedBitmap(
                jpegBytes = bytes,
                mirrorHorizontally = false,
                maxEdge = 1280,
            )
            bytes to preview
        }.onSuccess { (bytes, preview) ->
            originalBytes = bytes
            previewOriginal = preview
            isLoading = false
        }.onFailure {
            isLoading = false
            snackbarHostState.showSnackbar("Could not open this photo")
        }
    }

    LaunchedEffect(previewOriginal, effectiveParams, dateStamp) {
        val base = previewOriginal ?: return@LaunchedEffect
        runCatching {
            OffscreenPhotoRenderer.renderPreviewBitmap(
                source = base,
                params = effectiveParams,
                dateStamp = dateStamp,
                context = context,
            )
        }.onSuccess { rendered ->
            val old = previewRendered
            previewRendered = rendered
            if (old != null && old !== rendered && old !== base) {
                old.recycle()
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            previewRendered?.takeIf { it !== previewOriginal }?.recycle()
            previewOriginal?.recycle()
        }
    }

    Scaffold(
        containerColor = Color(0xFF1A1614),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF1A1614),
                    titleContentColor = Color(0xFFF5EBDD),
                    navigationIconContentColor = Color(0xFFF5EBDD),
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                title = {
                    Text(
                        text = if (showOriginal) "Original" else selectedLook.name,
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                actions = {
                    Button(
                        enabled = originalBytes != null && !isSaving,
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                        onClick = {
                            val bytes = originalBytes ?: return@Button
                            isSaving = true
                            scope.launch {
                                val takenAt = System.currentTimeMillis()
                                runCatching {
                                    // Always exports a new copy — never overwrites the original.
                                    val exported = OffscreenPhotoRenderer.renderJpeg(
                                        sourceJpeg = bytes,
                                        params = effectiveParams,
                                        dateStamp = dateStamp,
                                        takenAtMs = takenAt,
                                        jpegQuality = saveQuality,
                                        context = context,
                                    )
                                    photos.saveJpeg(exported, takenAt)
                                }.onSuccess { uri ->
                                    isSaving = false
                                    snackbarHostState.showSnackbar("Saved copy to DCIM/Keepsake")
                                    onSaved(uri)
                                }.onFailure {
                                    isSaving = false
                                    snackbarHostState.showSnackbar("Could not export photo")
                                }
                            }
                        },
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null)
                        Text(if (isSaving) " Saving..." else " Save")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                val bitmapToShow = if (showOriginal) previewOriginal else (previewRendered ?: previewOriginal)
                if (isLoading) {
                    CircularProgressIndicator(color = accentColor)
                } else if (bitmapToShow != null) {
                    Image(
                        bitmap = bitmapToShow.asImageBitmap(),
                        contentDescription = "Photo preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (!tuningActive) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 6.dp)
                                .background(Color(0x991A1614), RoundedCornerShape(14.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Compare,
                                contentDescription = null,
                                tint = Color(0xFFF5EBDD),
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = if (showOriginal) "Original" else "Hold to compare",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFF5EBDD),
                            )
                        }
                    }
                }

                // Snapseed gesture layer sits invisibly over the photo — hidden on Frame/Date tabs for a clean preview.
                SnapseedGestureOverlay(
                    tuningActive = tuningActive && activeDockTab == TuneDockTab.DIAL,
                    activeParam = activeParam,
                    baseParams = selectedLook.baseParams,
                    intensity = intensity,
                    tweaks = tweaks,
                    accentColor = accentColor,
                    onSelectParam = { activeParam = it },
                    onValueChange = { param, newVal ->
                        val (nextI, nextT) = param.write(newVal, intensity, tweaks)
                        intensity = nextI
                        tweaks = nextT
                    },
                    onHoldBeforeAfter = { showOriginal = it },
                    modifier = Modifier.fillMaxSize(),
                )
            }

            if (tuningActive) {
                SnapseedBottomDock(
                    accentHex = selectedLook.accentHex,
                    activeParam = activeParam,
                    baseParams = selectedLook.baseParams,
                    intensity = intensity,
                    tweaks = tweaks,
                    dateStamp = dateStamp,
                    onSelectParam = { activeParam = it },
                    onValueChange = { param, newVal ->
                        val (nextI, nextT) = param.write(newVal, intensity, tweaks)
                        intensity = nextI
                        tweaks = nextT
                    },
                    onTweaksChange = { tweaks = it },
                    onDateStampChange = { dateStamp = it },
                    onReset = {
                        intensity = 1f
                        tweaks = LookTweakState()
                        dateStamp = selectedLook.defaultDateStamp
                    },
                    onSavePreset = { name, hex ->
                        onSavePreset(selectedLook, name, hex, intensity, tweaks, dateStamp)
                    },
                    onDone = {
                        tuningActive = false
                        activeDockTab = TuneDockTab.DIAL
                    },
                    onActiveTabChange = { activeDockTab = it },
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF211A15), RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        (BuiltInCameras.all + customLooks).forEach { look ->
                            FilterChip(
                                selected = look.id == selectedLook.id,
                                onClick = {
                                    selectedLook = look
                                    intensity = look.defaultIntensity
                                    tweaks = look.defaultTweaks
                                    dateStamp = look.defaultDateStamp
                                },
                                label = { Text(look.name) },
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            MaterialCenteredSlider(
                                param = TuneParam.STRENGTH,
                                value = intensity,
                                accentColor = accentColor,
                                onValueChange = { intensity = it },
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .border(1.dp, Color(0x44F5EBDD), CircleShape)
                                .clickable { tuningActive = true },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Tune dials",
                                tint = Color(0xFFF5EBDD),
                            )
                        }
                    }
                }
            }
        }
    }
}
