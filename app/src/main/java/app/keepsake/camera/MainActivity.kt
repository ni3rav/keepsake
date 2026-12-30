package app.keepsake.camera

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.keepsake.camera.camera.CameraScreen
import app.keepsake.camera.camera.CameraViewModel
import app.keepsake.camera.editor.PhotoEditorScreen
import app.keepsake.camera.ui.GalleryScreen
import app.keepsake.camera.ui.SettingsScreen
import app.keepsake.camera.ui.ShelfScreen
import app.keepsake.camera.ui.WelcomeScreen
import app.keepsake.camera.update.ReleaseInfo
import app.keepsake.camera.update.UpdateChecker
import kotlinx.coroutines.launch

object Keepsake {
    const val NAME = "Keepsake"
}

private sealed interface AppRoute {
    data object Shelf : AppRoute
    data object Camera : AppRoute
    data object Gallery : AppRoute
    data object Settings : AppRoute
    data object Welcome : AppRoute
    data class Editor(val uri: Uri) : AppRoute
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
                val scope = rememberCoroutineScope()

                val context = LocalContext.current
                val updater = remember {
                    UpdateChecker(context.applicationContext, AppConfig.GITHUB_REPO, AppConfig.VERSION_NAME)
                }

                var route by remember { mutableStateOf<AppRoute>(AppRoute.Shelf) }
                var welcomeOverride by remember { mutableStateOf(false) }
                var availableRelease by remember { mutableStateOf<ReleaseInfo?>(null) }
                var updateStatusText by remember { mutableStateOf<String?>(null) }
                var isCheckingUpdates by remember { mutableStateOf(false) }
                var isDownloadingUpdate by remember { mutableStateOf(false) }
                var downloadProgress by remember { mutableFloatStateOf(0f) }
                var downloadError by remember { mutableStateOf<String?>(null) }

                // Silent daily update check on launch (fails silently when offline).
                LaunchedEffect(state.settingsLoaded) {
                    if (!state.settingsLoaded) return@LaunchedEffect
                    val now = System.currentTimeMillis()
                    if (now - state.settings.lastUpdateCheckMs >= AppConfig.UPDATE_CHECK_INTERVAL_MS) {
                        cameraViewModel.store.updateSettings { it.copy(lastUpdateCheckMs = now) }
                        val found = updater.checkLatestRelease()
                        if (found != null) {
                            availableRelease = found
                        }
                    }
                }

                val photoPicker = rememberLauncherForActivityResult(
                    ActivityResultContracts.PickVisualMedia(),
                ) { uri ->
                    if (uri != null) {
                        route = AppRoute.Editor(uri)
                    }
                }

                val showWelcome = (state.settingsLoaded && !state.settings.welcomeShown && !welcomeOverride) || route == AppRoute.Welcome
                if (!state.settingsLoaded) {
                    return@KeepsakeTheme
                }
                if (showWelcome) {
                    WelcomeScreen(
                        onContinue = {
                            welcomeOverride = true
                            scope.launch {
                                cameraViewModel.store.updateSettings { it.copy(welcomeShown = true) }
                            }
                            route = AppRoute.Shelf
                        },
                    )
                } else {
                    when (val current = route) {
                        AppRoute.Shelf -> ShelfScreen(
                            customLooks = state.customLooks,
                            onPickCamera = { look ->
                                cameraViewModel.selectLook(look)
                                route = AppRoute.Camera
                            },
                            onOpenGallery = { route = AppRoute.Gallery },
                            onImportPhoto = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                            onOpenSettings = { route = AppRoute.Settings },
                            onRenamePreset = cameraViewModel::renameCustomPreset,
                            onDeletePreset = cameraViewModel::deleteCustomPreset,
                        )
                        AppRoute.Camera -> CameraScreen(
                            viewModel = cameraViewModel,
                            onBackToShelf = { route = AppRoute.Shelf },
                            onOpenGallery = { route = AppRoute.Gallery },
                        )
                        AppRoute.Gallery -> GalleryScreen(
                            onBack = { route = AppRoute.Shelf },
                            onEditPhoto = { uri -> route = AppRoute.Editor(uri) },
                        )
                        AppRoute.Settings -> SettingsScreen(
                            settings = state.settings,
                            versionName = AppConfig.VERSION_NAME,
                            versionCode = AppConfig.VERSION_CODE,
                            updateStatusText = updateStatusText,
                            isCheckingUpdates = isCheckingUpdates,
                            onUpdateSettings = { updated ->
                                scope.launch {
                                    cameraViewModel.store.updateSettings { updated }
                                }
                            },
                            onCheckForUpdates = {
                                scope.launch {
                                    isCheckingUpdates = true
                                    updateStatusText = null
                                    val now = System.currentTimeMillis()
                                    cameraViewModel.store.updateSettings { it.copy(lastUpdateCheckMs = now) }
                                    val found = updater.checkLatestRelease()
                                    isCheckingUpdates = false
                                    if (found != null) {
                                        availableRelease = found
                                        updateStatusText = "Update ${found.versionName} is available."
                                    } else {
                                        updateStatusText = if (AppConfig.GITHUB_REPO == "owner/keepsake") {
                                            "Updater repo not configured yet."
                                        } else {
                                            "You're up to date (or offline)."
                                        }
                                    }
                                }
                            },
                            onShowWelcome = { route = AppRoute.Welcome },
                            onBack = { route = AppRoute.Shelf },
                        )
                        is AppRoute.Editor -> PhotoEditorScreen(
                            sourceUri = current.uri,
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
                            onSaved = { uri -> cameraViewModel.setLastSavedUri(uri) },
                            onBack = { route = AppRoute.Shelf },
                        )
                        AppRoute.Welcome -> Unit
                    }
                }

                availableRelease?.let { release ->
                    AlertDialog(
                        onDismissRequest = { if (!isDownloadingUpdate) availableRelease = null },
                        title = { Text("Update available: v${release.versionName}") },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(release.notes)
                                if (isDownloadingUpdate) {
                                    LinearProgressIndicator(
                                        progress = { downloadProgress },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                downloadError?.let { err ->
                                    Text(err, color = Color(0xFFE05E4E), style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        },
                        confirmButton = {
                            Button(
                                enabled = !isDownloadingUpdate,
                                onClick = {
                                    isDownloadingUpdate = true
                                    downloadError = null
                                    downloadProgress = 0f
                                    scope.launch {
                                        updater.downloadAndVerify(release) { p ->
                                            downloadProgress = p
                                        }.onSuccess { apk ->
                                            isDownloadingUpdate = false
                                            availableRelease = null
                                            updater.launchInstaller(apk)
                                        }.onFailure { err ->
                                            isDownloadingUpdate = false
                                            downloadError = err.message ?: "Download failed"
                                        }
                                    }
                                },
                            ) {
                                Text(if (isDownloadingUpdate) "Downloading..." else "Download & install")
                            }
                        },
                        dismissButton = {
                            OutlinedButton(
                                enabled = !isDownloadingUpdate,
                                onClick = { availableRelease = null },
                            ) {
                                Text("Later")
                            }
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
