package app.keepsake.camera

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
}
