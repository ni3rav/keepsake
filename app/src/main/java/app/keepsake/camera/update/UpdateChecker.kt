package app.keepsake.camera.update

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val release: ReleaseInfo) : UpdateCheckResult
    data object UpToDate : UpdateCheckResult
    data object Offline : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

data class ReleaseInfo(
    val tagName: String,
    val versionName: String,
    val notes: String,
    val apkUrl: String,
    val sha256Url: String,
)

@Serializable
private data class GitHubRelease(
    @SerialName("tag_name") val tagName: String = "",
    val body: String = "",
    val assets: List<GitHubAsset> = emptyList(),
)

@Serializable
private data class GitHubAsset(
    val name: String = "",
    @SerialName("browser_download_url") val downloadUrl: String = "",
)

/** Pure version comparison and SHA-256 checksum helpers (unit-tested on JVM). */
object UpdateUtils {
    private val versionRegex = Regex("""^v?(\d+)\.(\d+)\.(\d+)""")

    fun parseVersion(tag: String): Triple<Int, Int, Int>? {
        val match = versionRegex.find(tag.trim()) ?: return null
        val (maj, min, patch) = match.destructured
        return Triple(maj.toIntOrNull() ?: return null, min.toIntOrNull() ?: return null, patch.toIntOrNull() ?: return null)
    }

    /** Returns true if [candidateTag] represents a strictly newer version than [currentVersion]. */
    fun isNewerVersion(candidateTag: String, currentVersion: String): Boolean {
        val cand = parseVersion(candidateTag) ?: return false
        val curr = parseVersion(currentVersion) ?: return false
        return when {
            cand.first != curr.first -> cand.first > curr.first
            cand.second != curr.second -> cand.second > curr.second
            else -> cand.third > curr.third
        }
    }

    fun normalizeVersionLabel(tag: String): String = tag.trim().removePrefix("v")

    /** Parses `<sha256>  keepsake.apk` or a bare 64-char hex digest. */
    fun parseSha256(raw: String): String? {
        val token = raw.trim().split(Regex("\\s+")).firstOrNull()?.lowercase() ?: return null
        return if (token.length == 64 && token.all { it in '0'..'9' || it in 'a'..'f' }) token else null
    }

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun verifySha256(file: File, expectedHex: String): Boolean {
        val expected = parseSha256(expectedHex) ?: return false
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered().use { input ->
            val buf = ByteArray(16 * 1024)
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                md.update(buf, 0, read)
            }
        }
        val actual = md.digest().joinToString("") { "%02x".format(it) }
        return actual.equals(expected, ignoreCase = true)
    }
}

class UpdateChecker(
    private val context: Context,
    private val repo: String,
    private val currentVersion: String,
) {
    private val json = Json { ignoreUnknownKeys = true }

    /** Checks the latest GitHub release and clearly separates up-to-date from offline/error. */
    suspend fun checkLatestRelease(): UpdateCheckResult = withContext(Dispatchers.IO) {
        if (repo.isBlank()) return@withContext UpdateCheckResult.Error("Update repository is not set.")
        try {
            val url = URL("https://api.github.com/repos/$repo/releases/latest")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Keepsake-Android")
            }
            try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    return@withContext UpdateCheckResult.Error("Couldn't check for updates (HTTP $code).")
                }
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val release = json.decodeFromString<GitHubRelease>(body)
                if (!UpdateUtils.isNewerVersion(release.tagName, currentVersion)) {
                    return@withContext UpdateCheckResult.UpToDate
                }
                val apkAsset = release.assets.firstOrNull { it.name == "keepsake.apk" }
                    ?: return@withContext UpdateCheckResult.Error("Release is missing keepsake.apk.")
                val shaAsset = release.assets.firstOrNull { it.name == "keepsake.apk.sha256" }
                    ?: return@withContext UpdateCheckResult.Error("Release is missing keepsake.apk.sha256.")
                UpdateCheckResult.UpdateAvailable(
                    ReleaseInfo(
                        tagName = release.tagName,
                        versionName = UpdateUtils.normalizeVersionLabel(release.tagName),
                        notes = release.body.trim().ifEmpty { "Bug fixes and improvements." },
                        apkUrl = apkAsset.downloadUrl,
                        sha256Url = shaAsset.downloadUrl,
                    ),
                )
            } finally {
                conn.disconnect()
            }
        } catch (_: IOException) {
            UpdateCheckResult.Offline
        } catch (e: Exception) {
            UpdateCheckResult.Error(e.message ?: "Couldn't check for updates.")
        }
    }

    /** Downloads the APK, verifies its SHA-256 digest, and returns the local APK file. */
    suspend fun downloadAndVerify(
        release: ReleaseInfo,
        onProgress: (Float) -> Unit,
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val apkFile = File(updatesDir, "keepsake-${release.versionName}.apk")

            val expectedRaw = downloadText(release.sha256Url)
            val expectedHash = UpdateUtils.parseSha256(expectedRaw)
                ?: error("Invalid checksum file")

            val conn = (URL(release.apkUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 30_000
                instanceFollowRedirects = true
            }
            try {
                check(conn.responseCode in 200..299) { "Download failed (${conn.responseCode})" }
                val total = conn.contentLengthLong
                var downloaded = 0L
                conn.inputStream.buffered().use { input ->
                    FileOutputStream(apkFile).use { output ->
                        val buf = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buf)
                            if (read <= 0) break
                            output.write(buf, 0, read)
                            downloaded += read
                            if (total > 0) {
                                onProgress((downloaded.toFloat() / total).coerceIn(0f, 1f))
                            }
                        }
                    }
                }
            } finally {
                conn.disconnect()
            }

            if (!UpdateUtils.verifySha256(apkFile, expectedHash)) {
                apkFile.delete()
                error("Downloaded update failed SHA-256 verification")
            }
            onProgress(1f)
            apkFile
        }
    }

    fun launchInstaller(apkFile: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile,
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    private fun downloadText(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            connectTimeout = 8_000
            readTimeout = 8_000
            instanceFollowRedirects = true
        }
        return try {
            check(conn.responseCode in 200..299) { "Checksum download failed (${conn.responseCode})" }
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
