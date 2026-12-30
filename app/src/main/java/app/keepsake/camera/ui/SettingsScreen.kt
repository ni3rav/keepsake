package app.keepsake.camera.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.keepsake.camera.data.AppSettings
import app.keepsake.camera.pipeline.DateStampColor
import app.keepsake.camera.pipeline.DateStampPosition

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    versionName: String,
    versionCode: Int,
    updateStatusText: String?,
    isCheckingUpdates: Boolean,
    onUpdateSettings: (AppSettings) -> Unit,
    onCheckForUpdates: () -> Unit,
    onShowWelcome: () -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        containerColor = Color(0xFF211A15),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF211A15),
                    titleContentColor = Color(0xFFF6EBDD),
                    navigationIconContentColor = Color(0xFFF6EBDD),
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                title = { Text("Settings", fontFamily = FontFamily.Serif) },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SettingsHeader("Date Stamp")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Stamp photos by default", color = Color(0xFFF6EBDD))
                Switch(
                    checked = settings.globalDateStamp.enabled,
                    onCheckedChange = {
                        onUpdateSettings(
                            settings.copy(globalDateStamp = settings.globalDateStamp.copy(enabled = it)),
                        )
                    },
                )
            }
            OutlinedTextField(
                value = settings.globalDateStamp.customDateText.orEmpty(),
                onValueChange = {
                    onUpdateSettings(
                        settings.copy(
                            globalDateStamp = settings.globalDateStamp.copy(
                                customDateText = it.ifBlank { null },
                            ),
                        ),
                    )
                },
                label = { Text("Custom date text (optional)") },
                placeholder = { Text("Leave blank for today's date") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DateStampColor.entries.forEach { c ->
                    FilterChip(
                        selected = settings.globalDateStamp.color == c,
                        onClick = {
                            onUpdateSettings(
                                settings.copy(globalDateStamp = settings.globalDateStamp.copy(color = c)),
                            )
                        },
                        label = { Text(c.label) },
                    )
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DateStampPosition.entries.forEach { p ->
                    FilterChip(
                        selected = settings.globalDateStamp.position == p,
                        onClick = {
                            onUpdateSettings(
                                settings.copy(globalDateStamp = settings.globalDateStamp.copy(position = p)),
                            )
                        },
                        label = { Text(p.label) },
                    )
                }
            }

            HorizontalDivider(color = Color(0x33F6EBDD))
            SettingsHeader("Camera")
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Save quality", color = Color(0xFFF6EBDD))
                    Text("${settings.saveQuality}%", color = Color(0xFFCBBBA5))
                }
                KeepsakeSlider(
                    value = settings.saveQuality.toFloat(),
                    onValueChange = { onUpdateSettings(settings.copy(saveQuality = it.toInt())) },
                    valueRange = 70f..100f,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Shutter sound", color = Color(0xFFF6EBDD))
                Switch(
                    checked = settings.shutterSound,
                    onCheckedChange = { onUpdateSettings(settings.copy(shutterSound = it)) },
                )
            }

            HorizontalDivider(color = Color(0x33F6EBDD))
            SettingsHeader("About & Updates")
            Text(
                text = "Keepsake v$versionName (build $versionCode)",
                color = Color(0xFFF6EBDD),
            )
            Text(
                text = "Fully on-device. Network is only used when checking for app updates.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFCBBBA5),
            )
            if (updateStatusText != null) {
                Text(
                    text = updateStatusText,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFE6C08A),
                )
            }
            Button(
                onClick = onCheckForUpdates,
                enabled = !isCheckingUpdates,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (isCheckingUpdates) "Checking..." else "Check for updates")
            }
            OutlinedButton(
                onClick = onShowWelcome,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Read welcome note")
            }
        }
    }
}

@Composable
private fun SettingsHeader(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = Color(0xFFD9B27E),
    )
}
