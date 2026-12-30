package app.keepsake.camera

import app.keepsake.camera.data.PresetCodec
import app.keepsake.camera.pipeline.CustomPreset
import app.keepsake.camera.pipeline.DateStampColor
import app.keepsake.camera.pipeline.DateStampConfig
import app.keepsake.camera.pipeline.DateStampPosition
import app.keepsake.camera.pipeline.FrameColor
import app.keepsake.camera.pipeline.FrameConfig
import app.keepsake.camera.pipeline.FrameStyle
import app.keepsake.camera.pipeline.LookTweakState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PresetStoreTest {

    @Test
    fun roundTripSerializeCustomPresets() {
        val sample = CustomPreset(
            id = "custom_1",
            name = "Sunday Tea",
            baseCameraId = "golden_summer",
            accentHex = 0xFFD98A3EL,
            intensity = 0.78f,
            tweaks = LookTweakState(
                exposure = 0.15f,
                grainOverride = 0.55f,
                frameOverride = FrameConfig(
                    style = FrameStyle.INSTANT,
                    color = FrameColor.IVORY,
                    thickness = 0.07f,
                    paperTexture = 0.65f,
                ),
            ),
            dateStamp = DateStampConfig(
                enabled = true,
                customDateText = "'99  05  02",
                color = DateStampColor.CREAM,
                position = DateStampPosition.BOTTOM_LEFT,
            ),
            createdAtMs = 123456789L,
        )
        val encoded = PresetCodec.encodePresets(listOf(sample))
        val decoded = PresetCodec.decodePresets(encoded)
        assertEquals(listOf(sample), decoded)
    }

    @Test
    fun upsertRenameAndDeletePreset() {
        val first = CustomPreset(id = "p1", name = "Warm", baseCameraId = "portrait_70", accentHex = 0xFFD49E87L)
        val list1 = PresetCodec.upsert(emptyList(), first)
        assertEquals(1, list1.size)

        val list2 = PresetCodec.rename(list1, "p1", "  Porch Light  ")
        assertEquals("Porch Light", list2.first().name)

        val list3 = PresetCodec.delete(list2, "p1")
        assertTrue(list3.isEmpty())
    }

    @Test
    fun decodeHandlesBlankOrCorruptJson() {
        assertTrue(PresetCodec.decodePresets(null).isEmpty())
        assertTrue(PresetCodec.decodePresets("").isEmpty())
        assertTrue(PresetCodec.decodePresets("{bad json").isEmpty())
    }

    @Test
    fun decodeMapsLegacyFrameStylesToInstant() {
        val legacyJson = """[{"id":"p_old","name":"Old Film","baseCameraId":"silver_1920","accentHex":4288577366,"tweaks":{"frameOverride":{"style":"FILM_BORDER","captionText":"Ignored"}}}]"""
        val decoded = PresetCodec.decodePresets(legacyJson)
        assertEquals(1, decoded.size)
        assertEquals(FrameStyle.INSTANT, decoded.first().tweaks.frameOverride?.style)
    }
}
