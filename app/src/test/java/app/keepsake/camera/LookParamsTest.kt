package app.keepsake.camera

import app.keepsake.camera.pipeline.BuiltInCameras
import app.keepsake.camera.pipeline.FrameStyle
import app.keepsake.camera.pipeline.LookParams
import app.keepsake.camera.pipeline.LookTweakState
import app.keepsake.camera.pipeline.resolveEffectiveParams
import app.keepsake.camera.ui.TuneParam
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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

    @Test
    fun tuneParamReadWriteAndZeroDisablesEffect() {
        val (i1, t1) = TuneParam.EXPOSURE.write(0.35f, 1f, LookTweakState())
        assertEquals(1f, i1, 0.0001f)
        assertEquals(0.35f, TuneParam.EXPOSURE.read(i1, t1), 0.0001f)
        assertEquals("+35", TuneParam.EXPOSURE.formatValue(0.35f))
        assertTrue(TuneParam.EXPOSURE.isModified(i1, t1))

        val (_, t2) = TuneParam.GRAIN.write(0f, i1, t1)
        assertFalse(t2.grainEnabled)
        assertEquals(0f, TuneParam.GRAIN.read(i1, t2), 0.0001f)
    }
}
