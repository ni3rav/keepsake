package app.keepsake.camera.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.keepsake.camera.pipeline.DateStampColor
import app.keepsake.camera.pipeline.DateStampConfig
import app.keepsake.camera.pipeline.DateStampPosition
import app.keepsake.camera.pipeline.FrameStyle
import app.keepsake.camera.pipeline.LookTweakState
import kotlin.math.roundToInt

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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TweakPanelContent(
    accentHex: Long,
    intensity: Float,
    tweaks: LookTweakState,
    dateStamp: DateStampConfig,
    baseFrameStyle: FrameStyle,
    onIntensityChange: (Float) -> Unit,
    onTweaksChange: (LookTweakState) -> Unit,
    onDateStampChange: (DateStampConfig) -> Unit,
    onReset: () -> Unit,
    onSavePreset: ((name: String, accentHex: Long) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val accentColor = Color(accentHex)
    var showSaveDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Tweak Look",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFFF5EBDD),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onReset) {
                    Text("Reset", color = Color(0xFFD6C7B2))
                }
                if (onSavePreset != null) {
                    Button(
                        onClick = { showSaveDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                    ) {
                        Text("Save preset")
                    }
                }
            }
        }

        LabeledSlider("Strength", intensity, 0f..1f, accentColor, "${(intensity * 100).roundToInt()}%") {
            onIntensityChange(it)
        }

        HorizontalDivider(color = Color(0x33F5EBDD))
        SectionHeader("Tone & Color")

        LabeledSlider("Exposure", tweaks.exposure, -0.8f..0.8f, accentColor, signedPct(tweaks.exposure)) {
            onTweaksChange(tweaks.copy(exposure = it))
        }
        LabeledSlider("Contrast", tweaks.contrast, -0.6f..0.6f, accentColor, signedPct(tweaks.contrast)) {
            onTweaksChange(tweaks.copy(contrast = it))
        }
        LabeledSlider("Saturation", tweaks.saturation, -1f..0.8f, accentColor, signedPct(tweaks.saturation)) {
            onTweaksChange(tweaks.copy(saturation = it))
        }
        LabeledSlider("Temperature", tweaks.temperature, -0.8f..0.8f, accentColor, signedPct(tweaks.temperature)) {
            onTweaksChange(tweaks.copy(temperature = it))
        }
        LabeledSlider("Fade", tweaks.fade, 0f..0.6f, accentColor, "${(tweaks.fade * 100).roundToInt()}%") {
            onTweaksChange(tweaks.copy(fade = it))
        }

        HorizontalDivider(color = Color(0x33F5EBDD))
        SectionHeader("Effects")

        EffectToggleRow("Color grade", tweaks.colorGradeEnabled) {
            onTweaksChange(tweaks.copy(colorGradeEnabled = it))
        }
        EffectToggleSliderRow(
            label = "Grain",
            enabled = tweaks.grainEnabled,
            strength = tweaks.grainStrength,
            accentColor = accentColor,
            onToggle = { onTweaksChange(tweaks.copy(grainEnabled = it)) },
            onStrengthChange = { onTweaksChange(tweaks.copy(grainStrength = it)) },
        )
        EffectToggleSliderRow(
            label = "Vignette",
            enabled = tweaks.vignetteEnabled,
            strength = tweaks.vignetteStrength,
            accentColor = accentColor,
            onToggle = { onTweaksChange(tweaks.copy(vignetteEnabled = it)) },
            onStrengthChange = { onTweaksChange(tweaks.copy(vignetteStrength = it)) },
        )
        EffectToggleSliderRow(
            label = "Bloom",
            enabled = tweaks.bloomEnabled,
            strength = tweaks.bloomStrength,
            accentColor = accentColor,
            onToggle = { onTweaksChange(tweaks.copy(bloomEnabled = it)) },
            onStrengthChange = { onTweaksChange(tweaks.copy(bloomStrength = it)) },
        )
        EffectToggleSliderRow(
            label = "Soft blur",
            enabled = tweaks.softBlurEnabled,
            strength = tweaks.softBlurStrength,
            accentColor = accentColor,
            onToggle = { onTweaksChange(tweaks.copy(softBlurEnabled = it)) },
            onStrengthChange = { onTweaksChange(tweaks.copy(softBlurStrength = it)) },
        )
        EffectToggleSliderRow(
            label = "Chromatic shift",
            enabled = tweaks.chromaticAberrationEnabled,
            strength = tweaks.chromaticAberrationStrength,
            accentColor = accentColor,
            onToggle = { onTweaksChange(tweaks.copy(chromaticAberrationEnabled = it)) },
            onStrengthChange = { onTweaksChange(tweaks.copy(chromaticAberrationStrength = it)) },
        )
        EffectToggleSliderRow(
            label = "Light leaks",
            enabled = tweaks.lightLeakEnabled,
            strength = tweaks.lightLeakStrength,
            accentColor = accentColor,
            onToggle = { onTweaksChange(tweaks.copy(lightLeakEnabled = it)) },
            onStrengthChange = { onTweaksChange(tweaks.copy(lightLeakStrength = it)) },
        )
        EffectToggleSliderRow(
            label = "Dust",
            enabled = tweaks.dustEnabled,
            strength = tweaks.dustStrength,
            accentColor = accentColor,
            onToggle = { onTweaksChange(tweaks.copy(dustEnabled = it)) },
            onStrengthChange = { onTweaksChange(tweaks.copy(dustStrength = it)) },
        )
        EffectToggleSliderRow(
            label = "Scratches",
            enabled = tweaks.scratchesEnabled,
            strength = tweaks.scratchesStrength,
            accentColor = accentColor,
            onToggle = { onTweaksChange(tweaks.copy(scratchesEnabled = it)) },
            onStrengthChange = { onTweaksChange(tweaks.copy(scratchesStrength = it)) },
        )
        EffectToggleSliderRow(
            label = "Scanlines & jitter",
            enabled = tweaks.scanlinesEnabled,
            strength = tweaks.scanlinesStrength,
            accentColor = accentColor,
            onToggle = { onTweaksChange(tweaks.copy(scanlinesEnabled = it)) },
            onStrengthChange = { onTweaksChange(tweaks.copy(scanlinesStrength = it)) },
        )

        HorizontalDivider(color = Color(0x33F5EBDD))
        SectionHeader("Frame & Border")
        val selectedFrame = tweaks.frameStyleOverride ?: baseFrameStyle
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FrameStyle.entries.forEach { style ->
                FilterChip(
                    selected = tweaks.frameEnabled && selectedFrame == style,
                    onClick = {
                        onTweaksChange(
                            tweaks.copy(
                                frameEnabled = style != FrameStyle.NONE,
                                frameStyleOverride = style,
                            ),
                        )
                    },
                    label = { Text(style.label) },
                )
            }
        }

        HorizontalDivider(color = Color(0x33F5EBDD))
        SectionHeader("Date Stamp")
        EffectToggleRow("Show date stamp", dateStamp.enabled) {
            onDateStampChange(dateStamp.copy(enabled = it))
        }
        if (dateStamp.enabled) {
            OutlinedTextField(
                value = dateStamp.customDateText.orEmpty(),
                onValueChange = { onDateStampChange(dateStamp.copy(customDateText = it.ifBlank { null })) },
                label = { Text("Custom date (optional)") },
                placeholder = { Text("e.g. '98  07  14") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DateStampColor.entries.forEach { c ->
                    FilterChip(
                        selected = dateStamp.color == c,
                        onClick = { onDateStampChange(dateStamp.copy(color = c)) },
                        label = { Text(c.label) },
                    )
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DateStampPosition.entries.forEach { p ->
                    FilterChip(
                        selected = dateStamp.position == p,
                        onClick = { onDateStampChange(dateStamp.copy(position = p)) },
                        label = { Text(p.label) },
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }

    if (showSaveDialog && onSavePreset != null) {
        SavePresetDialog(
            initialColor = accentHex,
            onDismiss = { showSaveDialog = false },
            onConfirm = { name, colorHex ->
                onSavePreset(name, colorHex)
                showSaveDialog = false
            },
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = Color(0xFFD6C7B2),
        fontWeight = FontWeight.SemiBold,
    )
}

@Composable
private fun LabeledSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    accentColor: Color,
    valueLabel: String,
    onValueChange: (Float) -> Unit,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, color = Color(0xFFF5EBDD), style = MaterialTheme.typography.bodyMedium)
            Text(valueLabel, color = Color(0xFFD6C7B2), style = MaterialTheme.typography.bodySmall)
        }
        KeepsakeSlider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            accentColor = accentColor,
        )
    }
}

@Composable
private fun EffectToggleRow(
    label: String,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = Color(0xFFF5EBDD), style = MaterialTheme.typography.bodyMedium)
        Switch(checked = enabled, onCheckedChange = onToggle)
    }
}

@Composable
private fun EffectToggleSliderRow(
    label: String,
    enabled: Boolean,
    strength: Float,
    accentColor: Color,
    onToggle: (Boolean) -> Unit,
    onStrengthChange: (Float) -> Unit,
) {
    Column {
        EffectToggleRow(label = label, enabled = enabled, onToggle = onToggle)
        if (enabled) {
            KeepsakeSlider(
                value = strength,
                onValueChange = onStrengthChange,
                valueRange = 0f..1.5f,
                accentColor = accentColor,
            )
        }
    }
}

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

private fun signedPct(v: Float): String {
    val pct = (v * 100).roundToInt()
    return if (pct > 0) "+$pct%" else "$pct%"
}
