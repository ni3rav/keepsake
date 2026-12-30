package app.keepsake.camera.camera

import android.app.Application
import android.net.Uri
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.keepsake.camera.data.AppSettings
import app.keepsake.camera.data.KeepsakeStore
import app.keepsake.camera.data.PhotoRepository
import app.keepsake.camera.pipeline.AspectRatioOption
import app.keepsake.camera.pipeline.BuiltInCameras
import app.keepsake.camera.pipeline.CameraLook
import app.keepsake.camera.pipeline.CustomPreset
import app.keepsake.camera.pipeline.DateStampConfig
import app.keepsake.camera.pipeline.DateStampFormat
import app.keepsake.camera.pipeline.DateStampStyle
import app.keepsake.camera.pipeline.EffectiveShaderParams
import app.keepsake.camera.pipeline.LookTweakState
import app.keepsake.camera.pipeline.OffscreenPhotoRenderer
import app.keepsake.camera.pipeline.resolveEffectiveParams
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

enum class CameraLens(val lensFacing: Int) {
    BACK(CameraSelector.LENS_FACING_BACK),
    FRONT(CameraSelector.LENS_FACING_FRONT),
}

enum class FlashModeOption(val label: String, val cameraXMode: Int) {
    OFF("Off", ImageCapture.FLASH_MODE_OFF),
    ON("On", ImageCapture.FLASH_MODE_ON),
    AUTO("Auto", ImageCapture.FLASH_MODE_AUTO),
}

enum class TimerOption(val label: String, val seconds: Int) {
    OFF("Off", 0),
    S3("3s", 3),
    S10("10s", 10),
}

data class CameraUiState(
    val lensFacing: Int = CameraLens.BACK.lensFacing,
    val selectedLook: CameraLook = BuiltInCameras.GOLDEN_SUMMER,
    val intensity: Float = 1f,
    val tweaks: LookTweakState = LookTweakState(),
    val dateStamp: DateStampConfig = DateStampConfig(),
    val flashMode: FlashModeOption = FlashModeOption.OFF,
    val timerOption: TimerOption = TimerOption.OFF,
    val aspectRatio: AspectRatioOption = AspectRatioOption.RATIO_4_3,
    val countdownSeconds: Int = 0,
    val zoomRatio: Float = 1f,
    val minZoom: Float = 1f,
    val maxZoom: Float = 4f,
    val isSaving: Boolean = false,
    val lastSavedUri: Uri? = null,
    val message: String? = null,
    val customPresets: List<CustomPreset> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val settingsLoaded: Boolean = false,
) {
    val effectiveParams: EffectiveShaderParams
        get() = resolveEffectiveParams(selectedLook.baseParams, intensity, tweaks)

    val customLooks: List<CameraLook>
        get() = customPresets.map { it.toCameraLook() }
}

class CameraViewModel(application: Application) : AndroidViewModel(application) {
    private val photos = PhotoRepository(application)
    val store = KeepsakeStore(application)

    private val _uiState = MutableStateFlow(CameraUiState())
    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            store.customPresetsFlow.collect { presets ->
                _uiState.update { it.copy(customPresets = presets) }
            }
        }
        viewModelScope.launch {
            store.settingsFlow.collect { settings ->
                _uiState.update { state ->
                    val dateStamp = if (!state.selectedLook.baseParams.defaultDateStamp && !state.selectedLook.isCustom) {
                        state.dateStamp.copy(
                            enabled = settings.globalDateStamp.enabled || state.dateStamp.enabled,
                            color = if (state.dateStamp.customDateText == null) settings.globalDateStamp.color else state.dateStamp.color,
                            position = settings.globalDateStamp.position,
                            font = if (!state.settingsLoaded) settings.globalDateStamp.font else state.dateStamp.font,
                            format = if (!state.settingsLoaded) settings.globalDateStamp.format else state.dateStamp.format,
                            sizeScale = if (!state.settingsLoaded) settings.globalDateStamp.sizeScale else state.dateStamp.sizeScale,
                            glow = if (!state.settingsLoaded) settings.globalDateStamp.glow else state.dateStamp.glow,
                            opacity = if (!state.settingsLoaded) settings.globalDateStamp.opacity else state.dateStamp.opacity,
                            letterSpacing = if (!state.settingsLoaded) settings.globalDateStamp.letterSpacing else state.dateStamp.letterSpacing,
                        )
                    } else {
                        state.dateStamp
                    }
                    val aspect = if (!state.settingsLoaded) settings.defaultAspectRatio else state.aspectRatio
                    state.copy(
                        settings = settings,
                        dateStamp = dateStamp,
                        aspectRatio = aspect,
                        settingsLoaded = true,
                    )
                }
            }
        }
    }

    fun toggleLens() {
        _uiState.update { state ->
            state.copy(
                lensFacing = if (state.lensFacing == CameraLens.BACK.lensFacing) {
                    CameraLens.FRONT.lensFacing
                } else {
                    CameraLens.BACK.lensFacing
                },
                zoomRatio = 1f,
            )
        }
    }

    fun cycleFlash() {
        val all = FlashModeOption.entries
        _uiState.update { state ->
            val next = all[(all.indexOf(state.flashMode) + 1) % all.size]
            state.copy(flashMode = next)
        }
    }

    fun cycleTimer() {
        val all = TimerOption.entries
        _uiState.update { state ->
            val next = all[(all.indexOf(state.timerOption) + 1) % all.size]
            state.copy(timerOption = next)
        }
    }

    fun setAspectRatio(ratio: AspectRatioOption) {
        _uiState.update { it.copy(aspectRatio = ratio) }
        viewModelScope.launch {
            store.updateSettings { it.copy(defaultAspectRatio = ratio) }
        }
    }

    fun cycleAspectRatio() {
        val all = AspectRatioOption.entries
        val current = _uiState.value.aspectRatio
        setAspectRatio(all[(all.indexOf(current) + 1) % all.size])
    }

    fun setZoomBounds(min: Float, max: Float) {
        _uiState.update { state ->
            state.copy(
                minZoom = min,
                maxZoom = max.coerceAtLeast(min),
                zoomRatio = state.zoomRatio.coerceIn(min, max.coerceAtLeast(min)),
            )
        }
    }

    fun setZoomRatio(ratio: Float) {
        _uiState.update { state ->
            state.copy(zoomRatio = ratio.coerceIn(state.minZoom, state.maxZoom))
        }
    }

    fun setCountdown(seconds: Int) {
        _uiState.update { it.copy(countdownSeconds = seconds) }
    }

    fun selectLook(look: CameraLook) {
        _uiState.update { state ->
            val stamp = if (look.isCustom) {
                look.defaultDateStamp
            } else {
                DateStampConfig(
                    enabled = look.baseParams.defaultDateStamp || state.settings.globalDateStamp.enabled,
                    customDateText = state.settings.globalDateStamp.customDateText,
                    color = state.settings.globalDateStamp.color,
                    position = state.settings.globalDateStamp.position,
                    style = look.baseParams.defaultDateStyle,
                    format = if (look.baseParams.defaultDateStyle == DateStampStyle.CAMCORDER) {
                        DateStampFormat.CAMCORDER_FULL
                    } else {
                        state.settings.globalDateStamp.format
                    },
                    font = state.settings.globalDateStamp.font,
                    sizeScale = state.settings.globalDateStamp.sizeScale,
                    glow = state.settings.globalDateStamp.glow,
                    opacity = state.settings.globalDateStamp.opacity,
                    letterSpacing = state.settings.globalDateStamp.letterSpacing,
                )
            }
            state.copy(
                selectedLook = look,
                intensity = look.defaultIntensity,
                tweaks = look.defaultTweaks,
                dateStamp = stamp,
            )
        }
    }

    fun setIntensity(value: Float) {
        _uiState.update { it.copy(intensity = value.coerceIn(0f, 1f)) }
    }

    fun setTweaks(tweaks: LookTweakState) {
        _uiState.update { it.copy(tweaks = tweaks) }
    }

    fun setDateStamp(config: DateStampConfig) {
        _uiState.update { it.copy(dateStamp = config) }
    }

    fun resetTweaks() {
        _uiState.update { state ->
            state.copy(
                intensity = 1f,
                tweaks = LookTweakState(),
                dateStamp = DateStampConfig(
                    enabled = state.selectedLook.baseParams.defaultDateStamp ||
                        state.settings.globalDateStamp.enabled,
                    customDateText = state.settings.globalDateStamp.customDateText,
                    color = state.settings.globalDateStamp.color,
                    position = state.settings.globalDateStamp.position,
                    style = state.selectedLook.baseParams.defaultDateStyle,
                    format = state.settings.globalDateStamp.format,
                    font = state.settings.globalDateStamp.font,
                    sizeScale = state.settings.globalDateStamp.sizeScale,
                    glow = state.settings.globalDateStamp.glow,
                    opacity = state.settings.globalDateStamp.opacity,
                    letterSpacing = state.settings.globalDateStamp.letterSpacing,
                ),
            )
        }
    }

    fun saveCustomPreset(name: String, accentHex: Long) {
        val state = _uiState.value
        val preset = CustomPreset(
            id = "custom_${UUID.randomUUID().toString().take(8)}",
            name = name.trim(),
            baseCameraId = state.selectedLook.baseCameraId,
            accentHex = accentHex,
            intensity = state.intensity,
            tweaks = state.tweaks,
            dateStamp = state.dateStamp,
            createdAtMs = System.currentTimeMillis(),
        )
        viewModelScope.launch {
            store.savePreset(preset)
            _uiState.update {
                it.copy(
                    selectedLook = preset.toCameraLook(),
                    message = "Saved \"${preset.name}\" to My cameras",
                )
            }
        }
    }

    fun renameCustomPreset(id: String, newName: String) {
        viewModelScope.launch {
            store.renamePreset(id, newName)
            _uiState.update { state ->
                val updated = if (state.selectedLook.id == id) {
                    state.selectedLook.copy(name = newName.trim())
                } else {
                    state.selectedLook
                }
                state.copy(selectedLook = updated, message = "Renamed preset")
            }
        }
    }

    fun deleteCustomPreset(id: String) {
        viewModelScope.launch {
            store.deletePreset(id)
            _uiState.update { state ->
                val updated = if (state.selectedLook.id == id) BuiltInCameras.GOLDEN_SUMMER else state.selectedLook
                state.copy(selectedLook = updated, message = "Removed preset")
            }
        }
    }

    fun setLastSavedUri(uri: Uri?) {
        _uiState.update { it.copy(lastSavedUri = uri) }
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
                    dateStamp = snapshot.dateStamp,
                    takenAtMs = takenAt,
                    mirrorHorizontally = mirrorFront,
                    jpegQuality = snapshot.settings.saveQuality,
                    aspectRatio = snapshot.aspectRatio,
                    context = getApplication(),
                )
                photos.saveJpeg(processed, takenAt)
            }
                .onSuccess { uri ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            lastSavedUri = uri,
                            message = "Saved to ${PhotoRepository.SAVE_FOLDER_LABEL}",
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
