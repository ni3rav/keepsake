package app.keepsake.camera

import app.keepsake.camera.pipeline.AspectRatioOption
import app.keepsake.camera.pipeline.BuiltInCameras
import app.keepsake.camera.pipeline.CropUtils
import app.keepsake.camera.pipeline.FrameConfig
import app.keepsake.camera.pipeline.FrameLayoutMath
import app.keepsake.camera.pipeline.FrameStyle
import app.keepsake.camera.pipeline.LookParams
import app.keepsake.camera.pipeline.LookTweakState
import app.keepsake.camera.pipeline.resolveEffectiveParams
import app.keepsake.camera.ui.TuneParam
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LookParamsTest {
    @Test
    fun zeroIntensityDisablesBaseLookEffects() {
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
    fun directOverrideWorksEvenWhenBaseEffectIsZero() {
        val base = LookParams(grain = 0f, dust = 0f, frame = FrameConfig(style = FrameStyle.INSTANT))
        val eff = resolveEffectiveParams(
            base = base,
            intensity = 1f,
            tweaks = LookTweakState(
                grainOverride = 0.72f,
                dustOverride = 0.45f,
                frameOverride = FrameConfig(style = FrameStyle.NONE),
            ),
        )
        assertEquals(0.72f, eff.grain, 0.0001f)
        assertEquals(0.45f, eff.dust, 0.0001f)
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
    fun tuneParamReadWriteAndTiersWorkCleanly() {
        val base = BuiltInCameras.PORTRAIT_70.baseParams
        val (i1, t1) = TuneParam.EXPOSURE.write(0.35f, 1f, LookTweakState())
        assertEquals(1f, i1, 0.0001f)
        assertEquals(0.35f, TuneParam.EXPOSURE.read(base, i1, t1), 0.0001f)
        assertEquals("+35", TuneParam.EXPOSURE.formatValue(0.35f))
        assertTrue(TuneParam.EXPOSURE.isModified(base, i1, t1))

        val (_, t2) = TuneParam.DUST.write(0.6f, i1, t1)
        assertEquals(0.6f, TuneParam.DUST.read(base, i1, t2), 0.0001f)
        assertTrue(TuneParam.basic.isNotEmpty())
        assertTrue(TuneParam.advanced.isNotEmpty())
    }

    @Test
    fun cropUtilsCentersAllAspectRatiosAccurately() {
        val sq = CropUtils.computeCenterCrop(3000, 4000, AspectRatioOption.RATIO_1_1.targetWidthOverHeight(true))
        assertEquals(3000, sq.width)
        assertEquals(3000, sq.height)
        assertEquals(500, sq.top)
        assertEquals(0, sq.left)

        val wide = CropUtils.computeCenterCrop(3000, 4000, AspectRatioOption.RATIO_16_9.targetWidthOverHeight(true))
        assertEquals(3000, wide.width)
        assertEquals(1688, wide.height)

        val story = CropUtils.computeCenterCrop(3000, 4000, AspectRatioOption.RATIO_9_16.targetWidthOverHeight(true))
        assertEquals(4000, story.height)
        assertEquals(2250, story.width)
        assertEquals(375, story.left)
    }

    @Test
    fun frameLayoutMathPreservesPhotoAspectAndAppliesControlsAcrossAllStyles() {
        val targetAspect = 3f / 4f
        FrameStyle.entries.filter { it != FrameStyle.NONE }.forEach { style ->
            val smallChin = FrameConfig(style = style, thickness = 0.08f, bottomChinRatio = 1.0f, cornerRadius = 0.06f)
            val largeChin = smallChin.copy(bottomChinRatio = 3.8f)

            val geoSmall = FrameLayoutMath.fitInBounds(900f, 1200f, targetAspect, smallChin)
            val geoLarge = FrameLayoutMath.fitInBounds(900f, 1200f, targetAspect, largeChin)

            // Photo window strictly keeps exact aspect ratio regardless of frame style or chin
            assertEquals(targetAspect, geoSmall.photoWidth / geoSmall.photoHeight, 0.001f)
            assertEquals(targetAspect, geoLarge.photoWidth / geoLarge.photoHeight, 0.001f)

            // Outer frame always stays within available viewfinder bounds
            assertTrue(geoSmall.totalWidth <= 900.5f && geoSmall.totalHeight <= 1200.5f)
            assertTrue(geoLarge.totalWidth <= 900.5f && geoLarge.totalHeight <= 1200.5f)

            // Corner radius works on EVERY frame style, not only ROUNDED
            assertTrue(geoSmall.innerRadius > 0f)

            // Bottom chin ratio visibly expands bottom padding on EVERY style
            val rawSmall = FrameLayoutMath.compute(1000f, 1000f, smallChin)
            val rawLarge = FrameLayoutMath.compute(1000f, 1000f, largeChin)
            assertTrue("Chin should increase bottomPad for $style", rawLarge.bottomPad > rawSmall.bottomPad)
        }

        // Blending semi-transparent white over dark backdrop always produces opaque ARGB
        val blended = FrameLayoutMath.compositeOverBackdrop(0xFFFFFFFF.toInt(), 0.5f)
        assertEquals(0xFF, (blended ushr 24) and 0xFF)
        assertTrue(((blended ushr 16) and 0xFF) in 120..160)
    }
}
