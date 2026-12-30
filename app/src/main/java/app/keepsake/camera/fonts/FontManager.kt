package app.keepsake.camera.fonts

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.ui.text.font.FontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

@Serializable
enum class FontSource {
    BUILT_IN,
    IMPORTED,
    GOOGLE,
}

@Serializable
data class FontRef(
    val id: String,
    val displayName: String,
    val source: FontSource = FontSource.BUILT_IN,
    val fileName: String? = null,
) {
    companion object {
        val MONO = FontRef("builtin:mono", "Mono", FontSource.BUILT_IN)
        val SERIF = FontRef("builtin:serif", "Serif", FontSource.BUILT_IN)
        val SERIF_ITALIC = FontRef("builtin:serif_italic", "Serif Italic", FontSource.BUILT_IN)
        val SANS = FontRef("builtin:sans", "Sans", FontSource.BUILT_IN)
        val SANS_CONDENSED = FontRef("builtin:condensed", "Condensed", FontSource.BUILT_IN)
        val SCRIPT = FontRef("builtin:script", "Script", FontSource.BUILT_IN)

        val builtIns: List<FontRef> = listOf(
            MONO,
            SERIF,
            SERIF_ITALIC,
            SANS,
            SANS_CONDENSED,
            SCRIPT,
        )
    }
}

data class GoogleFontEntry(
    val family: String,
    val category: String,
    val popularity: Int,
    val weights: List<String>,
)

/** Pure JVM helpers for Google Fonts catalog parsing, filtering, and CSS extraction. */
object FontCatalogUtils {
    private val ttfUrlRegex = Regex("""url\((https://[^)]+\.(?:ttf|otf))\)""")
    private val faceBlockRegex = Regex("""@font-face\s*\{([^}]*)\}""", RegexOption.DOT_MATCHES_ALL)

    fun stripJsonPrefix(raw: String): String {
        val trimmed = raw.trimStart()
        return if (trimmed.startsWith(")]}'")) {
            trimmed.substringAfter('\n', trimmed.drop(4)).trimStart()
        } else {
            trimmed
        }
    }

    fun parseCatalogJson(raw: String): List<GoogleFontEntry> {
        val clean = stripJsonPrefix(raw)
        val root = Json.parseToJsonElement(clean).jsonObject
        val list = root["familyMetadataList"]?.jsonArray ?: return emptyList()
        return list.mapNotNull { elem ->
            val obj = elem as? JsonObject ?: return@mapNotNull null
            val family = obj["family"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() }
                ?: return@mapNotNull null
            val category = obj["category"]?.jsonPrimitive?.content ?: "Other"
            val popularity = obj["popularity"]?.jsonPrimitive?.content?.toIntOrNull() ?: 9999
            val weights = obj["fonts"]?.jsonObject?.keys?.toList().orEmpty()
            GoogleFontEntry(
                family = family,
                category = category,
                popularity = popularity,
                weights = weights,
            )
        }.sortedBy { it.popularity }
    }

    fun filterFonts(
        entries: List<GoogleFontEntry>,
        query: String,
        category: String? = null,
        limit: Int = 80,
    ): List<GoogleFontEntry> {
        val q = query.trim().lowercase()
        return entries.asSequence()
            .filter { category == null || category == "All" || it.category.equals(category, ignoreCase = true) }
            .filter {
                q.isEmpty() ||
                    it.family.lowercase().contains(q) ||
                    it.category.lowercase().contains(q)
            }
            .take(limit)
            .toList()
    }

    /** Extracts a direct TTF/OTF URL from a Google Fonts CSS2 response, preferring normal 400 or 700. */
    fun extractTtfUrl(css: String): String? {
        val blocks = faceBlockRegex.findAll(css).map { it.groupValues[1] }.toList()
        val preferred = blocks.firstOrNull {
            it.contains("font-style: normal") && it.contains("font-weight: 700")
        } ?: blocks.firstOrNull {
            it.contains("font-style: normal") && it.contains("font-weight: 400")
        } ?: blocks.firstOrNull()
        val fromBlock = preferred?.let { ttfUrlRegex.find(it)?.groupValues?.get(1) }
        return fromBlock ?: ttfUrlRegex.find(css)?.groupValues?.get(1)
    }

    fun sanitizeFileName(name: String): String {
        val base = name.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
        return base.ifEmpty { "custom_font" }
    }
}

sealed interface FontCatalogResult {
    data class Ready(val fonts: List<GoogleFontEntry>, val fromCache: Boolean) : FontCatalogResult
    data object Offline : FontCatalogResult
    data class Error(val message: String) : FontCatalogResult
}

/**
 * Manages built-in, user-imported (.ttf/.otf), and cached Google Fonts persistently across the
 * live Compose preview and offscreen PhotoOverlayRenderer.
 */
object FontManager {
    private const val REGISTRY_FILE = "registry.json"
    private const val CATALOG_CACHE_FILE = "google_fonts_catalog.json"
    private const val METADATA_URL = "https://fonts.google.com/metadata/fonts"
    // Legacy Android User-Agent makes Google Fonts CSS2 return direct .ttf URLs instead of woff2.
    private const val TTF_USER_AGENT = "Mozilla/5.0 (Linux; U; Android 4.1.2; en-us)"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val typefaceCache = ConcurrentHashMap<String, Typeface>()
    private val fontFamilyCache = ConcurrentHashMap<String, FontFamily>()

    private fun fontsDir(context: Context): File = File(context.applicationContext.filesDir, "fonts").apply { mkdirs() }
    private fun registryFile(context: Context): File = File(fontsDir(context), REGISTRY_FILE)
    private fun catalogCacheFile(context: Context): File = File(context.applicationContext.cacheDir, CATALOG_CACHE_FILE)

    fun readCustomFonts(context: Context): List<FontRef> {
        val file = registryFile(context)
        if (!file.exists()) return emptyList()
        val decoded = runCatching {
            json.decodeFromString<List<FontRef>>(file.readText())
        }.getOrDefault(emptyList())
        return decoded.filter { ref ->
            val fname = ref.fileName ?: return@filter false
            File(fontsDir(context), fname).exists()
        }
    }

    private fun writeCustomFonts(context: Context, list: List<FontRef>) {
        registryFile(context).writeText(json.encodeToString(list))
    }

    fun listInstalledFonts(context: Context): List<FontRef> = FontRef.builtIns + readCustomFonts(context)

    fun resolveTypeface(
        context: Context,
        font: FontRef,
        bold: Boolean = false,
        italic: Boolean = false,
    ): Typeface {
        val style = when {
            bold && italic -> Typeface.BOLD_ITALIC
            bold -> Typeface.BOLD
            italic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }
        val cacheKey = "${font.id}|$style"
        typefaceCache[cacheKey]?.let { return it }

        val resolved = when (font.source) {
            FontSource.BUILT_IN -> when (font.id) {
                FontRef.MONO.id -> Typeface.create(Typeface.MONOSPACE, style)
                FontRef.SERIF.id -> Typeface.create(Typeface.SERIF, style)
                FontRef.SERIF_ITALIC.id -> Typeface.create(Typeface.SERIF, if (bold) Typeface.BOLD_ITALIC else Typeface.ITALIC)
                FontRef.SANS.id -> Typeface.create(Typeface.SANS_SERIF, style)
                FontRef.SANS_CONDENSED.id -> Typeface.create("sans-serif-condensed", style)
                FontRef.SCRIPT.id -> Typeface.create("cursive", style)
                else -> Typeface.create(Typeface.MONOSPACE, style)
            }
            FontSource.IMPORTED, FontSource.GOOGLE -> {
                val file = font.fileName?.let { File(fontsDir(context), it) }
                if (file != null && file.exists()) {
                    runCatching {
                        val raw = Typeface.createFromFile(file)
                        if (style == Typeface.NORMAL) raw else Typeface.create(raw, style)
                    }.getOrElse { Typeface.create(Typeface.SANS_SERIF, style) }
                } else {
                    Typeface.create(Typeface.SANS_SERIF, style)
                }
            }
        }
        typefaceCache[cacheKey] = resolved
        return resolved
    }

    fun resolveComposeFontFamily(context: Context, font: FontRef): FontFamily {
        fontFamilyCache[font.id]?.let { return it }
        val family = when (font.source) {
            FontSource.BUILT_IN -> when (font.id) {
                FontRef.MONO.id -> FontFamily.Monospace
                FontRef.SERIF.id, FontRef.SERIF_ITALIC.id -> FontFamily.Serif
                FontRef.SANS.id -> FontFamily.SansSerif
                FontRef.SANS_CONDENSED.id -> FontFamily(resolveTypeface(context, font))
                FontRef.SCRIPT.id -> FontFamily.Cursive
                else -> FontFamily.Monospace
            }
            FontSource.IMPORTED, FontSource.GOOGLE -> FontFamily(resolveTypeface(context, font))
        }
        fontFamilyCache[font.id] = family
        return family
    }

    suspend fun importFontFromUri(context: Context, uri: Uri): Result<FontRef> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val rawName = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            } ?: "Imported Font.ttf"

            val ext = rawName.substringAfterLast('.', "ttf").lowercase().let {
                if (it == "otf" || it == "ttf") it else "ttf"
            }
            val displayName = rawName.substringBeforeLast('.').replace(Regex("[_-]+"), " ").trim()
                .ifEmpty { "Imported Font" }
            val fileName = "imp_${FontCatalogUtils.sanitizeFileName(displayName)}_${System.currentTimeMillis() % 100000}.$ext"
            val dir = fontsDir(context)
            val partFile = File(dir, "$fileName.part")
            val destFile = File(dir, fileName)

            resolver.openInputStream(uri)?.use { input ->
                FileOutputStream(partFile).use { output ->
                    input.copyTo(output)
                }
            } ?: error("Could not read font file")

            try {
                // Verify Android can parse this font before keeping it.
                Typeface.createFromFile(partFile) ?: error("Invalid font file")
            } catch (e: Exception) {
                partFile.delete()
                throw IllegalArgumentException("File isn't a valid .ttf or .otf font", e)
            }

            if (destFile.exists()) destFile.delete()
            check(partFile.renameTo(destFile)) { "Could not save font" }

            val ref = FontRef(
                id = "import:$fileName",
                displayName = displayName,
                source = FontSource.IMPORTED,
                fileName = fileName,
            )
            val updated = readCustomFonts(context) + ref
            writeCustomFonts(context, updated)
            clearCachesFor(ref.id)
            ref
        }
    }

    fun deleteCustomFont(context: Context, font: FontRef): Boolean {
        if (font.source == FontSource.BUILT_IN) return false
        val fname = font.fileName ?: return false
        val file = File(fontsDir(context), fname)
        if (file.exists()) file.delete()
        val updated = readCustomFonts(context).filterNot { it.id == font.id }
        writeCustomFonts(context, updated)
        clearCachesFor(font.id)
        return true
    }

    private fun clearCachesFor(id: String) {
        fontFamilyCache.remove(id)
        typefaceCache.keys.filter { it.startsWith("$id|") }.forEach { typefaceCache.remove(it) }
    }

    suspend fun loadGoogleFontsCatalog(
        context: Context,
        forceRefresh: Boolean = false,
    ): FontCatalogResult = withContext(Dispatchers.IO) {
        val cacheFile = catalogCacheFile(context)
        // Return fresh cache (under 7 days) unless explicitly refreshed.
        val cacheFresh = cacheFile.exists() &&
            System.currentTimeMillis() - cacheFile.lastModified() < 7L * 24L * 60L * 60L * 1000L
        if (!forceRefresh && cacheFresh) {
            val cached = runCatching { FontCatalogUtils.parseCatalogJson(cacheFile.readText()) }.getOrNull()
            if (!cached.isNullOrEmpty()) {
                return@withContext FontCatalogResult.Ready(cached, fromCache = true)
            }
        }

        try {
            val conn = (URL(METADATA_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 12_000
                setRequestProperty("User-Agent", "Keepsake-Android")
            }
            val body = try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    return@withContext fallbackToCacheOrError(cacheFile, "Couldn't load Google Fonts (HTTP $code).")
                }
                conn.inputStream.bufferedReader().use { it.readText() }
            } finally {
                conn.disconnect()
            }
            val parsed = FontCatalogUtils.parseCatalogJson(body)
            if (parsed.isEmpty()) {
                return@withContext fallbackToCacheOrError(cacheFile, "Google Fonts catalog was empty.")
            }
            runCatching { cacheFile.writeText(body) }
            FontCatalogResult.Ready(parsed, fromCache = false)
        } catch (_: IOException) {
            val cached = if (cacheFile.exists()) {
                runCatching { FontCatalogUtils.parseCatalogJson(cacheFile.readText()) }.getOrNull()
            } else null
            if (!cached.isNullOrEmpty()) {
                FontCatalogResult.Ready(cached, fromCache = true)
            } else {
                FontCatalogResult.Offline
            }
        } catch (e: Exception) {
            fallbackToCacheOrError(cacheFile, e.message ?: "Couldn't load Google Fonts.")
        }
    }

    private fun fallbackToCacheOrError(cacheFile: File, message: String): FontCatalogResult {
        val cached = if (cacheFile.exists()) {
            runCatching { FontCatalogUtils.parseCatalogJson(cacheFile.readText()) }.getOrNull()
        } else null
        return if (!cached.isNullOrEmpty()) {
            FontCatalogResult.Ready(cached, fromCache = true)
        } else {
            FontCatalogResult.Error(message)
        }
    }

    suspend fun downloadGoogleFont(
        context: Context,
        entry: GoogleFontEntry,
    ): Result<FontRef> = withContext(Dispatchers.IO) {
        runCatching {
            val existing = readCustomFonts(context).firstOrNull {
                it.source == FontSource.GOOGLE && it.displayName.equals(entry.family, ignoreCase = true)
            }
            if (existing != null) return@runCatching existing

            val encoded = URLEncoder.encode(entry.family, "UTF-8").replace("+", "%20")
            val candidateUrls = listOf(
                "https://fonts.googleapis.com/css2?family=$encoded:wght@400;700&display=swap",
                "https://fonts.googleapis.com/css2?family=$encoded:wght@400&display=swap",
                "https://fonts.googleapis.com/css2?family=$encoded&display=swap",
            )

            var ttfUrl: String? = null
            for (cssUrl in candidateUrls) {
                val css = runCatching { fetchText(cssUrl, TTF_USER_AGENT) }.getOrNull() ?: continue
                ttfUrl = FontCatalogUtils.extractTtfUrl(css)
                if (ttfUrl != null) break
            }
            requireNotNull(ttfUrl) { "Couldn't find a downloadable font file for ${entry.family}." }

            val ext = if (ttfUrl.endsWith(".otf", ignoreCase = true)) "otf" else "ttf"
            val fileName = "gf_${FontCatalogUtils.sanitizeFileName(entry.family)}.$ext"
            val dir = fontsDir(context)
            val partFile = File(dir, "$fileName.part")
            val destFile = File(dir, fileName)

            val conn = (URL(ttfUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 20_000
                setRequestProperty("User-Agent", TTF_USER_AGENT)
            }
            try {
                check(conn.responseCode in 200..299) { "Font download failed (${conn.responseCode})" }
                conn.inputStream.buffered().use { input ->
                    FileOutputStream(partFile).use { output ->
                        input.copyTo(output)
                    }
                }
            } catch (e: Exception) {
                partFile.delete()
                throw e
            } finally {
                conn.disconnect()
            }

            try {
                Typeface.createFromFile(partFile) ?: error("Invalid font file")
            } catch (e: Exception) {
                partFile.delete()
                throw IllegalStateException("Downloaded font couldn't be loaded", e)
            }

            if (destFile.exists()) destFile.delete()
            check(partFile.renameTo(destFile)) { "Could not store downloaded font" }

            val ref = FontRef(
                id = "google:${FontCatalogUtils.sanitizeFileName(entry.family)}",
                displayName = entry.family,
                source = FontSource.GOOGLE,
                fileName = fileName,
            )
            val updated = readCustomFonts(context).filterNot { it.id == ref.id } + ref
            writeCustomFonts(context, updated)
            clearCachesFor(ref.id)
            ref
        }
    }

    private fun fetchText(urlString: String, userAgent: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000
            readTimeout = 10_000
            setRequestProperty("User-Agent", userAgent)
        }
        return try {
            check(conn.responseCode in 200..299) { "HTTP ${conn.responseCode}" }
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
