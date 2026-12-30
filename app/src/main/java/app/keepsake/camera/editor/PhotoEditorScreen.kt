package app.keepsake.camera.editor

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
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
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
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
import app.keepsake.camera.ui.KeepsakeSlider
import app.keepsake.camera.ui.TweakPanelContent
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
    var showTweakSheet by remember { mutableStateOf(false) }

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
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(selectedLook.accentHex),
                        ),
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
                                    )
                                    photos.saveJpeg(exported, takenAt)
                                }.onSuccess { uri ->
                                    isSaving = false
                                    snackbarHostState.showSnackbar("Saved copy to Pictures/Keepsake")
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
                .padding(padding)
                .safeDrawingPadding(),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(16.dp)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                showOriginal = true
                                tryAwaitRelease()
                                showOriginal = false
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                val bitmapToShow = if (showOriginal) previewOriginal else (previewRendered ?: previewOriginal)
                if (isLoading) {
                    CircularProgressIndicator(color = Color(selectedLook.accentHex))
                } else if (bitmapToShow != null) {
                    Image(
                        bitmap = bitmapToShow.asImageBitmap(),
                        contentDescription = "Photo preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Text(
                        text = if (showOriginal) "ORIGINAL" else "HOLD FOR BEFORE",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFF5EBDD),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .background(Color(0x991A1614), RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF26201C), RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        KeepsakeSlider(
                            value = intensity,
                            onValueChange = { intensity = it },
                            accentColor = Color(selectedLook.accentHex),
                        )
                    }
                    IconButton(onClick = { showTweakSheet = true }) {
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

    if (showTweakSheet) {
        ModalBottomSheet(
            onDismissRequest = { showTweakSheet = false },
            containerColor = Color(0xFF241E1A),
        ) {
            TweakPanelContent(
                accentHex = selectedLook.accentHex,
                intensity = intensity,
                tweaks = tweaks,
                dateStamp = dateStamp,
                baseFrameStyle = selectedLook.baseParams.frameStyle,
                onIntensityChange = { intensity = it },
                onTweaksChange = { tweaks = it },
                onDateStampChange = { dateStamp = it },
                onReset = {
                    intensity = 1f
                    tweaks = LookTweakState()
                    dateStamp = selectedLook.defaultDateStamp
                },
                onSavePreset = { name, hex ->
                    onSavePreset(selectedLook, name, hex, intensity, tweaks, dateStamp)
                    showTweakSheet = false
                },
            )
        }
    }
}
