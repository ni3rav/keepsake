package app.keepsake.camera

import org.junit.Assert.assertEquals
import org.junit.Test

class AppSmokeTest {
    @Test
    fun appName() {
        assertEquals("Keepsake", Keepsake.NAME)
    }
}
