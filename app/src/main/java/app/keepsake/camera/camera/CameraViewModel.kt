package app.keepsake.camera.camera

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.keepsake.camera.data.PhotoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CameraUiState(
    val lensFacing: Int = CameraLens.BACK.lensFacing,
    val isSaving: Boolean = false,
    val lastSavedUri: Uri? = null,
    val message: String? = null,
)

enum class CameraLens(val lensFacing: Int) {
    BACK(androidx.camera.core.CameraSelector.LENS_FACING_BACK),
    FRONT(androidx.camera.core.CameraSelector.LENS_FACING_FRONT),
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

    /** A null byte array represents a failed camera capture. */
    fun onPhotoCaptured(jpeg: ByteArray?) {
        if (jpeg == null) {
            _uiState.update { it.copy(message = "Could not take photo") }
            return
        }
        if (_uiState.value.isSaving) return
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            runCatching { photos.saveJpeg(jpeg) }
                .onSuccess { uri ->
                    _uiState.update {
                        it.copy(isSaving = false, lastSavedUri = uri, message = "Saved to Pictures/Keepsake")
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
