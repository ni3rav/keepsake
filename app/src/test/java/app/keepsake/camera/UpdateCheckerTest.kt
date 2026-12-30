package app.keepsake.camera

import app.keepsake.camera.update.GitHubRelease
import app.keepsake.camera.update.UpdateUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class UpdateCheckerTest {

    @Test
    fun versionComparisonHandlesSemverAndVPrefix() {
        assertTrue(UpdateUtils.isNewerVersion("v0.2.0", "0.1.0"))
        assertTrue(UpdateUtils.isNewerVersion("v1.10.0", "1.2.9"))
        assertTrue(UpdateUtils.isNewerVersion("1.2.4", "1.2.3"))
        assertFalse(UpdateUtils.isNewerVersion("v1.2.3", "1.2.3"))
        assertFalse(UpdateUtils.isNewerVersion("v1.2.2", "1.2.3"))
        assertFalse(UpdateUtils.isNewerVersion("not-a-version", "1.0.0"))
    }

    @Test
    fun sha256ParsingSupportsStandardFormats() {
        val digest = "a".repeat(64)
        assertEquals(digest, UpdateUtils.parseSha256(digest))
        assertEquals(digest, UpdateUtils.parseSha256("${digest.uppercase()}  keepsake.apk\n"))
        assertNull(UpdateUtils.parseSha256("short"))
        assertNull(UpdateUtils.parseSha256("z".repeat(64)))
    }

    @Test
    fun verifySha256MatchesAndRejectsMismatch() {
        val temp = File.createTempFile("keepsake_test_", ".apk")
        try {
            val content = "keepsake-update-test-bytes".toByteArray()
            temp.writeBytes(content)
            val good = UpdateUtils.sha256Hex(content)
            val bad = "0".repeat(64)
            assertTrue(UpdateUtils.verifySha256(temp, "$good  keepsake.apk"))
            assertFalse(UpdateUtils.verifySha256(temp, bad))
        } finally {
            temp.delete()
        }
    }

    @Test
    fun cleanupOldApksKeepsOnlyLatestNewerVersion() {
        val dir = File.createTempFile("keepsake_updates_", "").apply {
            delete()
            mkdirs()
        }
        try {
            val old1 = File(dir, "keepsake-0.1.0.apk").apply { writeText("old") }
            val old2 = File(dir, "keepsake-0.1.2.apk").apply { writeText("installed") }
            val target = File(dir, "keepsake-0.2.0.apk").apply { writeText("new") }

            val removed = UpdateUtils.cleanupOldApks(dir, currentVersion = "0.1.2", keepVersion = "0.2.0")
            assertEquals(2, removed)
            assertFalse(old1.exists())
            assertFalse(old2.exists())
            assertTrue(target.exists())

            val removedAfterInstall = UpdateUtils.cleanupOldApks(dir, currentVersion = "0.2.0", keepVersion = null)
            assertEquals(1, removedAfterInstall)
            assertFalse(target.exists())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun pickLatestNewerTagReturnsOnlyHighestSemverWhenSkippingMultiple() {
        val tags = listOf("v0.1.0", "v0.1.1", "v0.1.2", "v0.2.0", "v0.3.0", "v0.2.5", "not-semver")
        assertEquals("v0.3.0", UpdateUtils.pickLatestNewerTag(tags, currentVersion = "0.1.0"))
        assertEquals("v0.3.0", UpdateUtils.pickLatestNewerTag(tags, currentVersion = "0.2.5"))
        assertNull(UpdateUtils.pickLatestNewerTag(tags, currentVersion = "0.3.0"))
        assertNull(UpdateUtils.pickLatestNewerTag(tags, currentVersion = "1.0.0"))
    }

    @Test
    fun pickLatestNewerReleaseFiltersDraftsPrereleasesAndUsesPublishedAtTieBreak() {
        val releases = listOf(
            GitHubRelease(tagName = "v0.4.0", publishedAt = "2026-12-30T19:00:00Z", prerelease = true),
            GitHubRelease(tagName = "v0.5.0", publishedAt = "2026-12-30T20:00:00Z", draft = true),
            GitHubRelease(tagName = "v0.2.0", publishedAt = "2026-12-30T17:00:00Z"),
            GitHubRelease(tagName = "v0.3.0", publishedAt = "2026-12-30T18:00:00Z", body = "first"),
            GitHubRelease(tagName = "v0.3.0", publishedAt = "2026-12-30T18:30:00Z", body = "newer"),
        )
        val picked = UpdateUtils.pickLatestNewerRelease(releases, currentVersion = "0.1.0")
        assertEquals("v0.3.0", picked?.tagName)
        assertEquals("newer", picked?.body)
        assertNull(UpdateUtils.pickLatestNewerRelease(releases, currentVersion = "0.3.0"))
    }

    @Test
    fun decodeReleasesHandlesNullBodyAndPublishedAt() {
        val raw = """
            [
              {"tag_name":"v0.1.1","published_at":null,"body":null,"draft":false,"prerelease":false,"assets":[]},
              {"tag_name":"v0.3.3","published_at":"2026-12-30T19:00:00Z","body":"- Fix","draft":false,"prerelease":false,"unknown_field":123,"assets":[]}
            ]
        """.trimIndent()
        val parsed = UpdateUtils.decodeReleases(raw)
        assertEquals(2, parsed.size)
        assertNull(parsed[0].body)
        assertNull(parsed[0].publishedAt)
        assertEquals("v0.3.3", UpdateUtils.pickLatestNewerRelease(parsed, "0.1.0")?.tagName)
    }
}
