package app.keepsake.camera

import app.keepsake.camera.data.PhotoRepository
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

class PhotoRepositoryTest {
    @Test
    fun buildFileNameUsesKeepsakePrefixAndJpgExtension() {
        val prev = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
            val name = PhotoRepository.buildFileName(0L)
            assertTrue(name.startsWith("Keepsake_19700101_000000_000"))
            assertTrue(name.endsWith(".jpg"))
        } finally {
            TimeZone.setDefault(prev)
        }
    }
}
