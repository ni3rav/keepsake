package app.keepsake.camera.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val PresetSwatches = listOf(
    0xFFD98A3EL,
    0xFFC74636L,
    0xFF6DA6A8L,
    0xFFD49E87L,
    0xFF6A8D5EL,
    0xFF567EA8L,
    0xFF9E7F56L,
    0xFF4D4D54L,
)

@Composable
fun SavePresetDialog(
    initialName: String = "",
    initialColor: Long = PresetSwatches.first(),
    title: String = "Save to My Cameras",
    onDismiss: () -> Unit,
    onConfirm: (name: String, accentHex: Long) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var selectedHex by remember {
        mutableLongStateOf(
            if (PresetSwatches.contains(initialColor)) initialColor else PresetSwatches.first(),
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Camera name") },
                    placeholder = { Text("e.g. Sunday Porch") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PresetSwatches.forEach { hex ->
                        val selected = hex == selectedHex
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .clickable { selectedHex = hex }
                                .then(
                                    if (selected) {
                                        Modifier.padding(2.dp).background(Color.White.copy(alpha = 0.25f), CircleShape)
                                    } else {
                                        Modifier
                                    },
                                ),
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name.trim(), selectedHex) },
                enabled = name.trim().isNotEmpty(),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(8.dp),
            ) {
                Text("Cancel")
            }
        },
    )
}
