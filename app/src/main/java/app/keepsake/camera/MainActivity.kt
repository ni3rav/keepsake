package app.keepsake.camera

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import app.keepsake.camera.update.ReleaseInfo
import app.keepsake.camera.update.UpdateCheckResult
import app.keepsake.camera.update.UpdateChecker
import java.io.File
import kotlinx.coroutines.launch

object Keepsake {
    const val NAME = "Keepsake"
}

private sealed interface AppRoute {
    data object Shelf : AppRoute
    data object Camera : AppRoute
    data object Gallery : AppRoute
    data object Settings : AppRoute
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
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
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
                var availableRelease by remember { mutableStateOf<ReleaseInfo?>(null) }
                var cachedUpdateApk by remember { mutableStateOf<File?>(null) }
                var updateStatusText by remember { mutableStateOf<String?>(null) }
                var isCheckingUpdates by remember { mutableStateOf(false) }
                var isDownloadingUpdate by remember { mutableStateOf(false) }
                var downloadProgress by remember { mutableFloatStateOf(0f) }
                var downloadError by remember { mutableStateOf<String?>(null) }

                // On launch: clean stale APKs and check for updates if online (fails silently offline).
                LaunchedEffect(Unit) {
                    updater.cleanupStaleDownloads()
                    val result = updater.checkLatestRelease()
                    if (result is UpdateCheckResult.UpdateAvailable) {
                        availableRelease = result.release
                        cachedUpdateApk = result.cachedApk
                    }
                }

                val photoPicker = rememberLauncherForActivityResult(
                    ActivityResultContracts.PickVisualMedia(),
                ) { uri ->
                    if (uri != null) {
                        route = AppRoute.Editor(uri)
                    }
                }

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
                                val result = updater.checkLatestRelease()
                                isCheckingUpdates = false
                                when (result) {
                                    is UpdateCheckResult.UpdateAvailable -> {
                                        availableRelease = result.release
                                        cachedUpdateApk = result.cachedApk
                                        updateStatusText = if (result.cachedApk != null) {
                                            "Update v${result.release.versionName} is downloaded and ready to install."
                                        } else {
                                            "Update v${result.release.versionName} is available."
                                        }
                                    }
                                    UpdateCheckResult.UpToDate -> {
                                        updateStatusText = "App is up to date."
                                    }
                                    UpdateCheckResult.Offline -> {
                                        updateStatusText = "You're offline. Check your connection and try again."
                                    }
                                    is UpdateCheckResult.Error -> {
                                        updateStatusText = result.message
                                    }
                                }
                            }
                        },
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
                }

                availableRelease?.let { release ->
                    AlertDialog(
                        onDismissRequest = { if (!isDownloadingUpdate) availableRelease = null },
                        title = { Text("Update available: v${release.versionName}") },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 280.dp)
                                        .verticalScroll(rememberScrollState()),
                                ) {
                                    Text(release.notes)
                                }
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
                            val readyApk = cachedUpdateApk
                            Button(
                                enabled = !isDownloadingUpdate,
                                onClick = {
                                    if (readyApk != null && readyApk.exists()) {
                                        availableRelease = null
                                        updater.launchInstaller(readyApk)
                                        return@Button
                                    }
                                    isDownloadingUpdate = true
                                    downloadError = null
                                    downloadProgress = 0f
                                    scope.launch {
                                        updater.downloadAndVerify(release) { p ->
                                            downloadProgress = p
                                        }.onSuccess { apk ->
                                            isDownloadingUpdate = false
                                            cachedUpdateApk = apk
                                            availableRelease = null
                                            updater.launchInstaller(apk)
                                        }.onFailure { err ->
                                            isDownloadingUpdate = false
                                            downloadError = err.message ?: "Download failed"
                                        }
                                    }
                                },
                            ) {
                                Text(
                                    when {
                                        isDownloadingUpdate -> "Downloading..."
                                        readyApk != null && readyApk.exists() -> "Install update"
                                        else -> "Download & install"
                                    },
                                )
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
