package app.keepsake.camera.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.keepsake.camera.pipeline.BuiltInCameras
import app.keepsake.camera.pipeline.CameraLook
import kotlinx.coroutines.delay

@Composable
fun ShelfScreen(
    customLooks: List<CameraLook>,
    onPickCamera: (CameraLook) -> Unit,
    onOpenGallery: () -> Unit,
    onImportPhoto: () -> Unit,
    onOpenSettings: () -> Unit,
    onRenamePreset: (String, String) -> Unit,
    onDeletePreset: (String) -> Unit,
) {
    var liftingCameraId by remember { mutableStateOf<String?>(null) }
    var managingPreset by remember { mutableStateOf<CameraLook?>(null) }
    var renamingPreset by remember { mutableStateOf<CameraLook?>(null) }

    LaunchedEffect(liftingCameraId) {
        val id = liftingCameraId ?: return@LaunchedEffect
        val target = (BuiltInCameras.all + customLooks).firstOrNull { it.id == id } ?: return@LaunchedEffect
        delay(220)
        onPickCamera(target)
        liftingCameraId = null
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF33271F), Color(0xFF231A14), Color(0xFF1A1410)),
                ),
            )
            .safeDrawingPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 28.dp),
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Keepsake",
                        fontFamily = FontFamily.Serif,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFF6EBDD),
                    )
                    Text(
                        text = "Pick a camera off the shelf",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFCBBBA5),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(onClick = onImportPhoto) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = "Import", tint = Color(0xFFF6EBDD))
                    }
                    IconButton(onClick = onOpenGallery) {
                        Icon(Icons.Rounded.Collections, contentDescription = "Gallery", tint = Color(0xFFF6EBDD))
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = Color(0xFFF6EBDD))
                    }
                }
            }

            // Wooden shelves for the 8 built-in cameras (2 rows of 4 -> comfortable 4 shelves of 2).
            BuiltInCameras.all.chunked(2).forEach { pair ->
                WoodenShelfRow(
                    cameras = pair,
                    liftingCameraId = liftingCameraId,
                    onTap = { liftingCameraId = it.id },
                    onLongPress = {},
                )
                Spacer(Modifier.height(14.dp))
            }

            // Custom "My cameras" shelf.
            if (customLooks.isNotEmpty()) {
                Text(
                    text = "MY CAMERAS",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp,
                    color = Color(0xFFD9B27E),
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 6.dp),
                )
                customLooks.chunked(2).forEach { pair ->
                    WoodenShelfRow(
                        cameras = pair,
                        liftingCameraId = liftingCameraId,
                        onTap = { liftingCameraId = it.id },
                        onLongPress = { managingPreset = it },
                    )
                    Spacer(Modifier.height(14.dp))
                }
                Text(
                    text = "Hold a custom camera to rename or remove it.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFA69580),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                )
            }
        }
    }

    managingPreset?.let { preset ->
        AlertDialog(
            onDismissRequest = { managingPreset = null },
            title = { Text(preset.name) },
            text = { Text("Manage this custom camera from your shelf.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        renamingPreset = preset
                        managingPreset = null
                    },
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null)
                    Text(" Rename")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        onDeletePreset(preset.id)
                        managingPreset = null
                    },
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, tint = Color(0xFFE05E4E))
                    Text(" Delete", color = Color(0xFFE05E4E))
                }
            },
        )
    }

    renamingPreset?.let { preset ->
        var text by remember(preset.id) { mutableStateOf(preset.name) }
        AlertDialog(
            onDismissRequest = { renamingPreset = null },
            title = { Text("Rename camera") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    label = { Text("Name") },
                )
            },
            confirmButton = {
                Button(
                    enabled = text.trim().isNotEmpty(),
                    onClick = {
                        onRenamePreset(preset.id, text.trim())
                        renamingPreset = null
                    },
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { renamingPreset = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun WoodenShelfRow(
    cameras: List<CameraLook>,
    liftingCameraId: String?,
    onTap: (CameraLook) -> Unit,
    onLongPress: (CameraLook) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            cameras.forEach { look ->
                ShelfCameraSlot(
                    look = look,
                    isLifting = liftingCameraId == look.id,
                    onTap = { onTap(look) },
                    onLongPress = { onLongPress(look) },
                    modifier = Modifier.weight(1f),
                )
            }
            if (cameras.size == 1) {
                Spacer(Modifier.weight(1f))
            }
        }
        // Wooden plank ledge
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp)
                .shadow(10.dp, RoundedCornerShape(4.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF9A6B43), Color(0xFF70492B), Color(0xFF4A2E1A)),
                    ),
                    RoundedCornerShape(4.dp),
                ),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .background(
                    Brush.verticalGradient(listOf(Color(0x88000000), Color.Transparent)),
                ),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ShelfCameraSlot(
    look: CameraLook,
    isLifting: Boolean,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scale by animateFloatAsState(
        targetValue = if (isLifting) 1.18f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "cameraLiftScale",
    )
    val liftY by animateFloatAsState(
        targetValue = if (isLifting) -28f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "cameraLiftY",
    )

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationY = liftY
            }
            .combinedClickable(
                onClick = onTap,
                onLongClick = onLongPress,
            )
            .padding(top = 6.dp, bottom = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CameraIllustration(
            look = look,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.22f),
        )
        // Brass nameplate
        Box(
            modifier = Modifier
                .background(Color(0xFF1F1914), RoundedCornerShape(6.dp))
                .padding(horizontal = 10.dp, vertical = 3.dp),
        ) {
            Text(
                text = look.name,
                color = Color(0xFFF3E4CE),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun MiniCameraChip(
    look: CameraLook,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .background(
                color = if (selected) Color(look.accentHex).copy(alpha = 0.28f) else Color(0x22FFFFFF),
                shape = RoundedCornerShape(12.dp),
            )
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CameraIllustration(
            look = look,
            modifier = Modifier.size(width = 48.dp, height = 38.dp),
        )
        Text(
            text = look.name,
            color = if (selected) Color(0xFFFFF4E2) else Color(0xFFCBBBA5),
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
