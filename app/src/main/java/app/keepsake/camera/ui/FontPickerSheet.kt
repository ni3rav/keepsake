package app.keepsake.camera.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.keepsake.camera.fonts.FontCatalogResult
import app.keepsake.camera.fonts.FontCatalogUtils
import app.keepsake.camera.fonts.FontManager
import app.keepsake.camera.fonts.FontRef
import app.keepsake.camera.fonts.FontSource
import app.keepsake.camera.fonts.GoogleFontEntry
import kotlinx.coroutines.launch

private val GoogleFontCategories = listOf("All", "Sans Serif", "Serif", "Monospace", "Handwriting", "Display")

/**
 * Dedicated drawer for picking fonts for Date Stamps or Frame Captions:
 * - "My fonts": built-in + imported local (.ttf/.otf) + previously downloaded Google Fonts.
 * - "Google Fonts": live search with category filters, offline fallback, and local caching.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FontPickerSheet(
    title: String,
    selectedFont: FontRef,
    accentColor: Color,
    previewSample: String,
    onSelect: (FontRef) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var activeTab by remember { mutableIntStateOf(0) } // 0 = My fonts, 1 = Google Fonts
    var installedFonts by remember { mutableStateOf(FontManager.listInstalledFonts(context)) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    // Google Fonts state
    var catalog by remember { mutableStateOf<List<GoogleFontEntry>>(emptyList()) }
    var catalogLoading by remember { mutableStateOf(false) }
    var catalogOffline by remember { mutableStateOf(false) }
    var catalogFromCache by remember { mutableStateOf(false) }
    var catalogError by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var downloadingFamily by remember { mutableStateOf<String?>(null) }

    val fontPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                FontManager.importFontFromUri(context, uri)
                    .onSuccess { ref ->
                        installedFonts = FontManager.listInstalledFonts(context)
                        statusMessage = "Imported ${ref.displayName}"
                        onSelect(ref)
                    }
                    .onFailure { err ->
                        statusMessage = err.message ?: "Could not import font"
                    }
            }
        }
    }

    fun loadCatalog(forceRefresh: Boolean) {
        scope.launch {
            catalogLoading = true
            catalogError = null
            catalogOffline = false
            when (val res = FontManager.loadGoogleFontsCatalog(context, forceRefresh = forceRefresh)) {
                is FontCatalogResult.Ready -> {
                    catalog = res.fonts
                    catalogFromCache = res.fromCache
                }
                FontCatalogResult.Offline -> {
                    catalogOffline = true
                }
                is FontCatalogResult.Error -> {
                    catalogError = res.message
                }
            }
            catalogLoading = false
        }
    }

    LaunchedEffect(activeTab) {
        if (activeTab == 1 && catalog.isEmpty() && !catalogLoading) {
            loadCatalog(forceRefresh = false)
        }
    }

    val filteredGoogleFonts = remember(catalog, searchQuery, selectedCategory) {
        FontCatalogUtils.filterFonts(catalog, searchQuery, selectedCategory, limit = 80)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF211A15),
        contentColor = Color(0xFFF5EBDD),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFF5EBDD),
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0x22FFFFFF))
                        .padding(2.dp),
                ) {
                    listOf("My fonts", "Google Fonts").forEachIndexed { idx, label ->
                        val selected = activeTab == idx
                        Text(
                            text = label,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            color = if (selected) Color(0xFF1A1512) else Color(0xFFD6C7B2),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) accentColor else Color.Transparent)
                                .clickable {
                                    activeTab = idx
                                    statusMessage = null
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
            }

            statusMessage?.let { msg ->
                Text(
                    text = msg,
                    color = accentColor,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (activeTab == 0) {
                OutlinedButton(
                    onClick = {
                        fontPickerLauncher.launch(
                            arrayOf("font/ttf", "font/otf", "application/x-font-ttf", "application/x-font-opentype", "*/*"),
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Import font (.ttf or .otf)")
                }

                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(installedFonts, key = { it.id }) { font ->
                        val isSelected = font.id == selectedFont.id
                        val family = remember(font.id) { FontManager.resolveComposeFontFamily(context, font) }
                        val sourceLabel = when (font.source) {
                            FontSource.BUILT_IN -> "Built-in"
                            FontSource.IMPORTED -> "Imported"
                            FontSource.GOOGLE -> "Google Fonts"
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isSelected) accentColor.copy(alpha = 0.2f) else Color(0xFF2B221B))
                                .border(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) accentColor else Color(0x22F5EBDD),
                                    shape = RoundedCornerShape(14.dp),
                                )
                                .clickable {
                                    onSelect(font)
                                    onDismiss()
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = previewSample,
                                    fontFamily = family,
                                    fontStyle = if (font.id == FontRef.SERIF_ITALIC.id) FontStyle.Italic else FontStyle.Normal,
                                    fontSize = 18.sp,
                                    color = Color(0xFFFFF8EC),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${font.displayName} \u00B7 $sourceLabel",
                                    fontSize = 11.sp,
                                    color = Color(0xFFCBBBA5),
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (font.source != FontSource.BUILT_IN) {
                                    IconButton(
                                        onClick = {
                                            FontManager.deleteCustomFont(context, font)
                                            installedFonts = FontManager.listInstalledFonts(context)
                                            if (isSelected) onSelect(FontRef.MONO)
                                        },
                                    ) {
                                        Icon(
                                            Icons.Rounded.Delete,
                                            contentDescription = "Remove font",
                                            tint = Color(0xFFCBBBA5),
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier.size(26.dp).background(accentColor, CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = "Selected",
                                            tint = Color(0xFF1A1512),
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search Google Fonts...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { loadCatalog(forceRefresh = true) }, enabled = !catalogLoading) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh catalog")
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    GoogleFontCategories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat, fontSize = 11.sp) },
                        )
                    }
                }

                when {
                    catalogLoading -> Box(
                        modifier = Modifier.fillMaxWidth().height(180.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            CircularProgressIndicator(color = accentColor)
                            Text("Loading Google Fonts...", style = MaterialTheme.typography.bodySmall, color = Color(0xFFCBBBA5))
                        }
                    }

                    catalogOffline && catalog.isEmpty() -> Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Rounded.CloudOff, contentDescription = null, tint = Color(0xFFCBBBA5), modifier = Modifier.size(34.dp))
                        Text("You're offline", fontWeight = FontWeight.SemiBold, color = Color(0xFFF5EBDD))
                        Text(
                            "Connect to browse and download Google Fonts, or switch to My fonts to import a local .ttf/.otf file.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFCBBBA5),
                        )
                        Button(
                            onClick = { loadCatalog(forceRefresh = true) },
                            colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                        ) {
                            Text("Retry", color = Color(0xFF1A1512))
                        }
                    }

                    catalogError != null && catalog.isEmpty() -> Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(catalogError.orEmpty(), color = Color(0xFFE05E4E), style = MaterialTheme.typography.bodySmall)
                        Button(onClick = { loadCatalog(forceRefresh = true) }) { Text("Try again") }
                    }

                    else -> {
                        if (catalogFromCache) {
                            Text(
                                text = "Showing cached catalog \u00B7 tap refresh when online to update.",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFA69580),
                            )
                        }
                        LazyColumn(
                            modifier = Modifier.weight(1f, fill = false).fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            items(filteredGoogleFonts, key = { it.family }) { entry ->
                                val alreadyInstalled = installedFonts.firstOrNull {
                                    it.source == FontSource.GOOGLE && it.displayName.equals(entry.family, ignoreCase = true)
                                }
                                val isDownloading = downloadingFamily == entry.family
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFF2B221B))
                                        .clickable(enabled = !isDownloading) {
                                            if (alreadyInstalled != null) {
                                                onSelect(alreadyInstalled)
                                                onDismiss()
                                            } else {
                                                downloadingFamily = entry.family
                                                statusMessage = null
                                                scope.launch {
                                                    FontManager.downloadGoogleFont(context, entry)
                                                        .onSuccess { ref ->
                                                            installedFonts = FontManager.listInstalledFonts(context)
                                                            downloadingFamily = null
                                                            onSelect(ref)
                                                            onDismiss()
                                                        }
                                                        .onFailure { err ->
                                                            downloadingFamily = null
                                                            statusMessage = if (err is java.io.IOException) {
                                                                "You're offline — couldn't download ${entry.family}."
                                                            } else {
                                                                err.message ?: "Couldn't download ${entry.family}"
                                                            }
                                                        }
                                                }
                                            }
                                        }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = entry.family,
                                            fontWeight = FontWeight.Medium,
                                            color = Color(0xFFFFF8EC),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = entry.category,
                                            fontSize = 11.sp,
                                            color = Color(0xFFCBBBA5),
                                        )
                                    }
                                    when {
                                        isDownloading -> CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.dp,
                                            color = accentColor,
                                        )
                                        alreadyInstalled != null -> Icon(
                                            Icons.Rounded.FontDownload,
                                            contentDescription = "Installed",
                                            tint = accentColor,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        else -> Icon(
                                            Icons.Rounded.CloudDownload,
                                            contentDescription = "Download",
                                            tint = Color(0xFFD6C7B2),
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
