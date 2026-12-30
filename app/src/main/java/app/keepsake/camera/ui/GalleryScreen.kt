package app.keepsake.camera.ui

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.util.Size
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import app.keepsake.camera.data.KeepsakePhoto
import app.keepsake.camera.data.PhotoRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GalleryScreen(
    onBack: () -> Unit,
    onEditPhoto: (Uri) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repo = remember { PhotoRepository(context) }

    var photos by remember { mutableStateOf<List<KeepsakePhoto>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var selectedPhoto by remember { mutableStateOf<KeepsakePhoto?>(null) }
    var confirmDelete by remember { mutableStateOf<KeepsakePhoto?>(null) }

    suspend fun reload() {
        isLoading = true
        photos = runCatching { repo.listPhotos() }.getOrDefault(emptyList())
        isLoading = false
    }

    LaunchedEffect(Unit) { reload() }

    val openPhoto = selectedPhoto
    if (openPhoto != null) {
        FullPhotoViewer(
            photo = openPhoto,
            onBack = { selectedPhoto = null },
            onShare = {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/jpeg"
                    putExtra(Intent.EXTRA_STREAM, openPhoto.uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, "Share photo"))
            },
            onDelete = { confirmDelete = openPhoto },
            onEdit = {
                selectedPhoto = null
                onEditPhoto(openPhoto.uri)
            },
        )
    } else {
        Scaffold(
            containerColor = Color(0xFF1F1814),
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color(0xFF1F1814),
                        titleContentColor = Color(0xFFF6EBDD),
                        navigationIconContentColor = Color(0xFFF6EBDD),
                    ),
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                    },
                    title = { Text("Keepsakes", fontFamily = FontFamily.Serif) },
                )
            },
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                when {
                    isLoading -> CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = Color(0xFFD98A3E),
                    )
                    photos.isEmpty() -> Column(
                        modifier = Modifier.align(Alignment.Center).padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "No keepsakes yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color(0xFFF6EBDD),
                        )
                        Text(
                            text = "Photos you take or edit will appear here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFCBBBA5),
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                    else -> LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        contentPadding = PaddingValues(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(photos, key = { it.uri.toString() }) { photo ->
                            UriThumbnail(
                                uri = photo.uri,
                                maxEdge = 360,
                                modifier = Modifier
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF2D241E))
                                    .clickable { selectedPhoto = photo },
                            )
                        }
                    }
                }
            }
        }
    }

    confirmDelete?.let { photo ->
        AlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text("Delete photo?") },
            text = { Text("This removes the photo from DCIM/Keepsake.") },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            repo.deletePhoto(photo.uri)
                            confirmDelete = null
                            selectedPhoto = null
                            reload()
                        }
                    },
                ) { Text("Delete") }
            },
            dismissButton = {
                OutlinedButton(onClick = { confirmDelete = null }) { Text("Cancel") }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FullPhotoViewer(
    photo: KeepsakePhoto,
    onBack: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onEdit: () -> Unit,
) {
    Scaffold(
        containerColor = Color(0xFF14110E),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF14110E),
                    titleContentColor = Color(0xFFF6EBDD),
                    navigationIconContentColor = Color(0xFFF6EBDD),
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                title = { Text(photo.displayName, maxLines = 1, style = MaterialTheme.typography.titleSmall) },
                actions = {
                    OutlinedButton(onClick = onEdit, modifier = Modifier.padding(end = 6.dp)) {
                        Text("Edit")
                    }
                    IconButton(onClick = onShare) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share", tint = Color(0xFFF6EBDD))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = Color(0xFFE05E4E))
                    }
                },
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(12.dp),
            contentAlignment = Alignment.Center,
        ) {
            UriThumbnail(
                uri = photo.uri,
                maxEdge = 1600,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
fun UriThumbnail(
    uri: Uri,
    maxEdge: Int,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(initialValue = null, uri, maxEdge) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && maxEdge <= 480) {
                    context.contentResolver.loadThumbnail(uri, Size(maxEdge, maxEdge), null)
                } else {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        val opts = BitmapFactory.Options().apply {
                            inSampleSize = if (maxEdge <= 480) 4 else 2
                        }
                        BitmapFactory.decodeStream(stream, null, opts)
                    }
                }
            }.getOrNull()
        }
    }

    DisposableEffect(bitmap) {
        onDispose { }
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        val current = bitmap
        if (current != null) {
            Image(
                bitmap = current.asImageBitmap(),
                contentDescription = "Photo",
                contentScale = contentScale,
                modifier = Modifier.fillMaxWidth().fillMaxSize(),
            )
        }
    }
}
