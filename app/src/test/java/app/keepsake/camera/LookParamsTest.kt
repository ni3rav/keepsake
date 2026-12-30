package app.keepsake.camera

import app.keepsake.camera.pipeline.BuiltInCameras
import app.keepsake.camera.pipeline.FrameStyle
import app.keepsake.camera.pipeline.LookParams
import app.keepsake.camera.pipeline.LookTweakState
import app.keepsake.camera.pipeline.resolveEffectiveParams
import org.junit.Assert.assertEquals
import org.junit.Test

class LookParamsTest {
    @Test
    fun zeroIntensityDisablesLookEffects() {
        val eff = resolveEffectiveParams(
            base = BuiltInCameras.GOLDEN_SUMMER.baseParams,
            intensity = 0f,
        )
        assertEquals(0f, eff.exposure, 0.0001f)
        assertEquals(0f, eff.grain, 0.0001f)
        assertEquals(0f, eff.vignette, 0.0001f)
        assertEquals(FrameStyle.NONE, eff.frameStyle)
    }

    @Test
    fun togglingEffectOffZeroesItOut() {
        val base = LookParams(grain = 0.5f, vignette = 0.4f, frameStyle = FrameStyle.INSTANT_WHITE)
        val eff = resolveEffectiveParams(
            base = base,
            intensity = 1f,
            tweaks = LookTweakState(grainEnabled = false, frameEnabled = false),
        )
        assertEquals(0f, eff.grain, 0.0001f)
        assertEquals(0.4f, eff.vignette, 0.0001f)
        assertEquals(FrameStyle.NONE, eff.frameStyle)
    }

    @Test
    fun tweaksClampOutOfRangeValues() {
        val base = LookParams(exposure = 0.8f, contrast = -0.8f)
        val eff = resolveEffectiveParams(
            base = base,
            intensity = 1f,
            tweaks = LookTweakState(exposure = 0.8f, contrast = -0.8f),
        )
        assertEquals(1f, eff.exposure, 0.0001f)
        assertEquals(-1f, eff.contrast, 0.0001f)
    }
}
