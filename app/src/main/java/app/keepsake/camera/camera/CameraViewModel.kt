package app.keepsake.camera.camera

import android.app.Application
import android.net.Uri
import androidx.camera.core.CameraSelector
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.keepsake.camera.data.PhotoRepository
import app.keepsake.camera.pipeline.BuiltInCameras
import app.keepsake.camera.pipeline.CameraLook
import app.keepsake.camera.pipeline.DateStampConfig
import app.keepsake.camera.pipeline.EffectiveShaderParams
import app.keepsake.camera.pipeline.OffscreenPhotoRenderer
import app.keepsake.camera.pipeline.resolveEffectiveParams
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CameraUiState(
    val lensFacing: Int = CameraLens.BACK.lensFacing,
    val selectedLook: CameraLook = BuiltInCameras.GOLDEN_SUMMER,
    val intensity: Float = 1f,
    val isSaving: Boolean = false,
    val lastSavedUri: Uri? = null,
    val message: String? = null,
) {
    val effectiveParams: EffectiveShaderParams
        get() = resolveEffectiveParams(selectedLook.baseParams, intensity)
}

enum class CameraLens(val lensFacing: Int) {
    BACK(CameraSelector.LENS_FACING_BACK),
    FRONT(CameraSelector.LENS_FACING_FRONT),
}

class CameraViewModel(application: Application) : AndroidViewModel(application) {
    private val photos = PhotoRepository(application)

    private val _uiState = MutableStateFlow(CameraUiState())
    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    fun toggleLens() {
        _uiState.update { state ->
            state.copy(
                lensFacing = if (state.lensFacing == CameraLens.BACK.lensFacing) {
                    CameraLens.FRONT.lensFacing
                } else {
                    CameraLens.BACK.lensFacing
                },
            )
        }
    }

    fun selectLook(look: CameraLook) {
        _uiState.update { it.copy(selectedLook = look) }
    }

    fun setIntensity(value: Float) {
        _uiState.update { it.copy(intensity = value.coerceIn(0f, 1f)) }
    }

    /** Captures raw JPEG bytes, applies the active shader offscreen, and saves to Pictures/Keepsake. */
    fun onPhotoCaptured(rawJpeg: ByteArray?) {
        if (rawJpeg == null) {
            _uiState.update { it.copy(message = "Could not take photo") }
            return
        }
        val snapshot = _uiState.value
        if (snapshot.isSaving) return
        _uiState.update { it.copy(isSaving = true) }
        val takenAt = System.currentTimeMillis()
        val mirrorFront = snapshot.lensFacing == CameraLens.FRONT.lensFacing
        viewModelScope.launch {
            runCatching {
                val processed = OffscreenPhotoRenderer.renderJpeg(
                    sourceJpeg = rawJpeg,
                    params = snapshot.effectiveParams,
                    dateStamp = DateStampConfig(
                        enabled = snapshot.selectedLook.baseParams.defaultDateStamp,
                        style = snapshot.selectedLook.baseParams.defaultDateStyle,
                    ),
                    takenAtMs = takenAt,
                    mirrorHorizontally = mirrorFront,
                )
                photos.saveJpeg(processed, takenAt)
            }
                .onSuccess { uri ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            lastSavedUri = uri,
                            message = "Saved to Pictures/Keepsake",
                        )
                    }
                }
                .onFailure {
                    _uiState.update {
                        it.copy(isSaving = false, message = "Could not save photo")
                    }
                }
        }
    }

    fun onCameraError(message: String) {
        _uiState.update { it.copy(message = message) }
    }

    fun onMessageShown() {
        _uiState.update { it.copy(message = null) }
    }
}
