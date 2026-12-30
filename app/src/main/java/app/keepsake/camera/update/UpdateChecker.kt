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
    data class UpdateAvailable(
        val release: ReleaseInfo,
        val cachedApk: File? = null,
    ) : UpdateCheckResult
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
data class GitHubRelease(
    @SerialName("tag_name") val tagName: String = "",
    @SerialName("published_at") val publishedAt: String? = null,
    val body: String? = null,
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    val assets: List<GitHubAsset> = emptyList(),
)

@Serializable
data class GitHubAsset(
    val name: String = "",
    @SerialName("browser_download_url") val downloadUrl: String = "",
)

/** Pure version comparison, SHA-256 checksum, and update cache cleanup helpers (unit-tested on JVM). */
object UpdateUtils {
    private val versionRegex = Regex("""^v?(\d+)\.(\d+)\.(\d+)""")
    private val cachedApkRegex = Regex("""^keepsake-(.+)\.apk$""")
    private val releaseJson = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    /** Decodes GitHub's releases array safely even when `body` or `published_at` are `null`. */
    fun decodeReleases(rawJson: String): List<GitHubRelease> =
        releaseJson.decodeFromString<List<GitHubRelease>>(rawJson)

    fun parseVersion(tag: String): Triple<Int, Int, Int>? {
        val match = versionRegex.find(tag.trim()) ?: return null
        val (maj, min, patch) = match.destructured
        return Triple(
            maj.toIntOrNull() ?: return null,
            min.toIntOrNull() ?: return null,
            patch.toIntOrNull() ?: return null,
        )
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

    /**
     * Given multiple candidate release tags (e.g. when the user skipped several updates),
     * returns only the single highest semver tag strictly newer than [currentVersion].
     */
    fun pickLatestNewerTag(candidateTags: List<String>, currentVersion: String): String? {
        return candidateTags
            .filter { isNewerVersion(it, currentVersion) }
            .maxWithOrNull { a, b -> compareSemver(a, b) }
    }

    /**
     * Filters out drafts/prereleases, keeps only versions strictly newer than [currentVersion],
     * and picks the single latest release by highest semver (breaking ties by ISO-8601 `publishedAt`).
     */
    fun pickLatestNewerRelease(releases: List<GitHubRelease>, currentVersion: String): GitHubRelease? {
        return releases
            .filter { !it.draft && !it.prerelease && isNewerVersion(it.tagName, currentVersion) }
            .maxWithOrNull { a, b ->
                val semverCmp = compareSemver(a.tagName, b.tagName)
                if (semverCmp != 0) semverCmp else (a.publishedAt.orEmpty()).compareTo(b.publishedAt.orEmpty())
            }
    }

    private fun compareSemver(a: String, b: String): Int {
        val va = parseVersion(a) ?: return -1
        val vb = parseVersion(b) ?: return 1
        return when {
            va.first != vb.first -> va.first.compareTo(vb.first)
            va.second != vb.second -> va.second.compareTo(vb.second)
            else -> va.third.compareTo(vb.third)
        }
    }

    fun normalizeVersionLabel(tag: String): String = tag.trim().removePrefix("v")

    fun apkFileNameFor(versionName: String): String = "keepsake-${normalizeVersionLabel(versionName)}.apk"

    /**
     * Deletes stale cached update APKs in [updatesDir], keeping only [keepVersion] (if specified).
     * Also removes any APK whose version is <= [currentVersion].
     */
    fun cleanupOldApks(
        updatesDir: File,
        currentVersion: String,
        keepVersion: String? = null,
    ): Int {
        if (!updatesDir.exists()) return 0
        val normalizedKeep = keepVersion?.let(::normalizeVersionLabel)
        var deleted = 0
        updatesDir.listFiles().orEmpty().forEach { file ->
            if (!file.isFile) return@forEach
            val match = cachedApkRegex.matchEntire(file.name) ?: return@forEach
            val ver = match.groupValues[1]
            val shouldKeep = normalizedKeep != null &&
                ver == normalizedKeep &&
                isNewerVersion(ver, currentVersion)
            if (!shouldKeep) {
                if (file.delete()) deleted++
            }
        }
        return deleted
    }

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
        if (!file.exists() || file.length() == 0L) return false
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
    private fun updatesDir(): File = File(context.cacheDir, "updates").apply { mkdirs() }

    /** Removes any already-installed or stale update APKs from cache to avoid wasting storage. */
    suspend fun cleanupStaleDownloads(keepVersion: String? = null) = withContext(Dispatchers.IO) {
        UpdateUtils.cleanupOldApks(updatesDir(), currentVersion, keepVersion)
    }

    /** Returns a cached APK if it exists and matches the latest release checksum, else null. */
    suspend fun findVerifiedCachedApk(release: ReleaseInfo): File? = withContext(Dispatchers.IO) {
        val candidate = File(updatesDir(), UpdateUtils.apkFileNameFor(release.versionName))
        if (!candidate.exists() || candidate.length() == 0L) return@withContext null
        val expectedHash = runCatching {
            UpdateUtils.parseSha256(downloadText(release.sha256Url))
        }.getOrNull() ?: return@withContext null
        if (UpdateUtils.verifySha256(candidate, expectedHash)) {
            candidate
        } else {
            candidate.delete()
            null
        }
    }

    /**
     * Checks GitHub's releases list using the maximum supported page size (`per_page=100&page=1`).
     * GitHub's REST API does not support a `sort` or `published_at` query parameter on `/releases`;
     * it returns releases newest-first by default, and we additionally filter drafts/prereleases
     * and sort client-side by semver + `published_at`.
     *
     * Never masks HTTP 404 (or other HTTP failures) as "Up to date".
     */
    suspend fun checkLatestRelease(): UpdateCheckResult = withContext(Dispatchers.IO) {
        if (repo.isBlank()) return@withContext UpdateCheckResult.Error("Update repository is not set.")
        try {
            val url = URL("https://api.github.com/repos/$repo/releases?per_page=100&page=1")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000
                readTimeout = 8_000
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                setRequestProperty("User-Agent", "Keepsake-Android")
            }
            try {
                val code = conn.responseCode
                if (code == HttpURLConnection.HTTP_FORBIDDEN || code == 429) {
                    val remaining = conn.getHeaderField("X-RateLimit-Remaining")
                    val msg = if (remaining == "0" || code == 429) {
                        "GitHub rate limit reached. Try again later."
                    } else {
                        "Couldn't check for updates (HTTP $code)."
                    }
                    return@withContext UpdateCheckResult.Error(msg)
                }
                if (code !in 200..299) {
                    return@withContext UpdateCheckResult.Error("Couldn't check for updates (HTTP $code).")
                }
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val allReleases = UpdateUtils.decodeReleases(body)
                val release = UpdateUtils.pickLatestNewerRelease(allReleases, currentVersion)
                if (release == null) {
                    UpdateUtils.cleanupOldApks(updatesDir(), currentVersion, keepVersion = null)
                    return@withContext UpdateCheckResult.UpToDate
                }
                val apkAsset = release.assets.firstOrNull { it.name == "keepsake.apk" }
                    ?: return@withContext UpdateCheckResult.Error("Release ${release.tagName} is missing keepsake.apk.")
                val shaAsset = release.assets.firstOrNull { it.name == "keepsake.apk.sha256" }
                    ?: return@withContext UpdateCheckResult.Error("Release ${release.tagName} is missing keepsake.apk.sha256.")

                val info = ReleaseInfo(
                    tagName = release.tagName,
                    versionName = UpdateUtils.normalizeVersionLabel(release.tagName),
                    notes = release.body?.trim().orEmpty().ifEmpty { "Bug fixes and improvements." },
                    apkUrl = apkAsset.downloadUrl,
                    sha256Url = shaAsset.downloadUrl,
                )

                // Clean older APKs, keeping only the latest target version if already downloaded.
                UpdateUtils.cleanupOldApks(updatesDir(), currentVersion, keepVersion = info.versionName)
                val cached = findVerifiedCachedApk(info)
                UpdateCheckResult.UpdateAvailable(release = info, cachedApk = cached)
            } finally {
                conn.disconnect()
            }
        } catch (_: IOException) {
            UpdateCheckResult.Offline
        } catch (e: Exception) {
            UpdateCheckResult.Error(e.message ?: "Couldn't check for updates.")
        }
    }

    /**
     * Reuses an already-downloaded, SHA-256-verified APK when present; otherwise removes older
     * APKs, downloads the new one with progress, verifies SHA-256, and returns it.
     */
    suspend fun downloadAndVerify(
        release: ReleaseInfo,
        onProgress: (Float) -> Unit,
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = updatesDir()
            UpdateUtils.cleanupOldApks(dir, currentVersion, keepVersion = release.versionName)
            val apkFile = File(dir, UpdateUtils.apkFileNameFor(release.versionName))

            val expectedRaw = downloadText(release.sha256Url)
            val expectedHash = UpdateUtils.parseSha256(expectedRaw)
                ?: error("Invalid checksum file")

            if (apkFile.exists() && UpdateUtils.verifySha256(apkFile, expectedHash)) {
                onProgress(1f)
                return@runCatching apkFile
            }
            if (apkFile.exists()) {
                apkFile.delete()
            }

            val partFile = File(dir, "${apkFile.name}.part")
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
                    FileOutputStream(partFile).use { output ->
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
            } catch (e: Exception) {
                partFile.delete()
                throw e
            } finally {
                conn.disconnect()
            }

            if (!UpdateUtils.verifySha256(partFile, expectedHash)) {
                partFile.delete()
                error("Downloaded update failed SHA-256 verification")
            }
            if (apkFile.exists()) apkFile.delete()
            check(partFile.renameTo(apkFile)) { "Could not finalize update file" }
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
