package app.keepsake.camera.camera

import android.view.Surface
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.camera.core.Camera
import androidx.camera.core.CameraEffect
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.UseCaseGroup
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.media3.effect.Media3Effect
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.util.UnstableApi
import app.keepsake.camera.pipeline.EffectiveShaderParams
import app.keepsake.camera.pipeline.KeepsakeGlEffect
import java.util.concurrent.Executor
import java.util.concurrent.atomic.AtomicReference

@OptIn(UnstableApi::class)
@Composable
fun CameraPreview(
    lensFacing: Int,
    flashMode: Int,
    zoomRatio: Float,
    shaderParams: EffectiveShaderParams,
    onImageCaptureReady: (ImageCapture?) -> Unit,
    onZoomBoundsReady: (Float, Float) -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val paramsRef = remember { AtomicReference(shaderParams) }
    val glEffect = remember { KeepsakeGlEffect(paramsRef) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var boundImageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            // TextureView mode ensures Compose clipping, inner shadows, and frame overlays
            // composite accurately over the live viewfinder on all Android devices.
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            clipChildren = true
            clipToPadding = true
            clipToOutline = true
            outlineProvider = ViewOutlineProvider.BOUNDS
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
        }
    }
    // Wrap PreviewView in a bounds-clipped FrameLayout so its internal TextureView never
    // overflows into surrounding frame borders on OEM Android builds (e.g., ColorOS/OneUI).
    val container = remember {
        FrameLayout(context).apply {
            clipChildren = true
            clipToPadding = true
            clipToOutline = true
            outlineProvider = ViewOutlineProvider.BOUNDS
            addView(
                previewView,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                ),
            )
        }
    }

    LaunchedEffect(shaderParams) {
        paramsRef.set(shaderParams)
    }

    LaunchedEffect(flashMode, boundImageCapture) {
        boundImageCapture?.flashMode = flashMode
    }

    LaunchedEffect(zoomRatio, boundCamera) {
        boundCamera?.cameraControl?.setZoomRatio(zoomRatio)
    }

    DisposableEffect(lifecycleOwner, lensFacing) {
        var disposed = false
        var provider: ProcessCameraProvider? = null
        val mainExecutor = ContextCompat.getMainExecutor(context)
        val media3Effect = Media3Effect(
            context,
            CameraEffect.PREVIEW,
            mainExecutor,
        ) { error ->
            if (!disposed) {
                onError(error.message ?: "Preview filter unavailable")
            }
        }
        media3Effect.setEffects(listOf(glEffect))

        val future = ProcessCameraProvider.getInstance(context)
        future.addListener(
            {
                if (disposed) {
                    media3Effect.close()
                    return@addListener
                }
                try {
                    val cameraProvider = future.get()
                    provider = cameraProvider
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                    val displayRotation = previewView.display?.rotation ?: Surface.ROTATION_0
                    val imageCapture = ImageCapture.Builder()
                        .setTargetRotation(displayRotation)
                        .setFlashMode(flashMode)
                        .build()
                    val selector = CameraSelector.Builder()
                        .requireLensFacing(lensFacing)
                        .build()
                    val useCaseGroup = UseCaseGroup.Builder()
                        .addUseCase(preview)
                        .addUseCase(imageCapture)
                        .addEffect(media3Effect)
                        .build()
                    cameraProvider.unbindAll()
                    val camera = cameraProvider.bindToLifecycle(lifecycleOwner, selector, useCaseGroup)
                    boundCamera = camera
                    boundImageCapture = imageCapture
                    val zoomState = camera.cameraInfo.zoomState.value
                    if (zoomState != null) {
                        onZoomBoundsReady(zoomState.minZoomRatio, zoomState.maxZoomRatio)
                    }
                    onImageCaptureReady(imageCapture)
                } catch (e: Exception) {
                    media3Effect.close()
                    boundCamera = null
                    boundImageCapture = null
                    onImageCaptureReady(null)
                    onError("Camera unavailable")
                }
            },
            mainExecutor,
        )

        onDispose {
            disposed = true
            boundCamera = null
            boundImageCapture = null
            onImageCaptureReady(null)
            provider?.unbindAll()
            media3Effect.close()
        }
    }

    AndroidView(
        factory = { container },
        update = { view ->
            view.clipChildren = true
            view.clipToOutline = true
            view.invalidateOutline()
            previewView.clipToOutline = true
            previewView.invalidateOutline()
            view.requestLayout()
            previewView.requestLayout()
        },
        modifier = modifier.clipToBounds(),
    )
}

/** Captures a full-resolution JPEG in memory and closes the ImageProxy. */
fun ImageCapture.captureJpeg(executor: Executor, onResult: (Result<ByteArray>) -> Unit) {
    takePicture(
        executor,
        object : ImageCapture.OnImageCapturedCallback() {
            override fun onCaptureSuccess(image: ImageProxy) {
                val result = runCatching {
                    val buffer = image.planes[0].buffer
                    ByteArray(buffer.remaining()).also { buffer.get(it) }
                }
                image.close()
                onResult(result)
            }

            override fun onError(exception: ImageCaptureException) {
                onResult(Result.failure(exception))
            }
        },
    )
}
