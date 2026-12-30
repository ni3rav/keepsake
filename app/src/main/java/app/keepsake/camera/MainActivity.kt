package app.keepsake.camera

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.keepsake.camera.camera.CameraScreen
import app.keepsake.camera.camera.CameraViewModel
import app.keepsake.camera.editor.PhotoEditorScreen

object Keepsake {
    const val NAME = "Keepsake"
}

private val KeepsakeColors = darkColorScheme(
    primary = Color(0xFFD98A3E),
    onPrimary = Color(0xFF1A1614),
    secondary = Color(0xFFB08D6E),
    background = Color(0xFF231C17),
    surface = Color(0xFF2D241E),
    onBackground = Color(0xFFF5EBDD),
    onSurface = Color(0xFFF5EBDD),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            KeepsakeTheme {
                val cameraViewModel: CameraViewModel = viewModel()
                val state by cameraViewModel.uiState.collectAsStateWithLifecycle()
                var editingUri by remember { mutableStateOf<Uri?>(null) }

                val photoPicker = rememberLauncherForActivityResult(
                    ActivityResultContracts.PickVisualMedia(),
                ) { uri ->
                    if (uri != null) {
                        editingUri = uri
                    }
                }

                val currentEdit = editingUri
                if (currentEdit != null) {
                    PhotoEditorScreen(
                        sourceUri = currentEdit,
                        customLooks = state.customLooks,
                        initialLook = state.selectedLook,
                        saveQuality = state.settings.saveQuality,
                        onSavePreset = { baseLook, name, hex, intensity, tweaks, stamp ->
                            cameraViewModel.selectLook(baseLook)
                            cameraViewModel.setIntensity(intensity)
                            cameraViewModel.setTweaks(tweaks)
                            cameraViewModel.setDateStamp(stamp)
                            cameraViewModel.saveCustomPreset(name, hex)
                        },
                        onSaved = { uri ->
                            cameraViewModel.setLastSavedUri(uri)
                        },
                        onBack = { editingUri = null },
                    )
                } else {
                    CameraScreen(
                        viewModel = cameraViewModel,
                        onImportPhoto = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun KeepsakeTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = KeepsakeColors, content = content)
}
