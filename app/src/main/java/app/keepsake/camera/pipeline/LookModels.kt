package app.keepsake.camera.pipeline

import kotlin.math.max
import kotlin.math.min

enum class FrameStyle(val label: String) {
    NONE("None"),
    INSTANT_WHITE("Instant"),
    FILM_BORDER("Film"),
    DARK_MATTE("Matte"),
}

enum class DateStampPosition(val label: String) {
    BOTTOM_RIGHT("Bottom right"),
    BOTTOM_LEFT("Bottom left"),
    TOP_RIGHT("Top right"),
}

enum class DateStampColor(val label: String, val argb: Long) {
    AMBER("Amber", 0xFFFF8C2BL),
    RED("Red", 0xFFFF4D3AL),
    CREAM("Cream", 0xFFFFF0D4L),
    GREEN("Green", 0xFF7CEB7AL),
}

enum class DateStampStyle {
    QUARTZ_DATE,
    CAMCORDER,
}

data class DateStampConfig(
    val enabled: Boolean = false,
    val customDateText: String? = null,
    val color: DateStampColor = DateStampColor.AMBER,
    val position: DateStampPosition = DateStampPosition.BOTTOM_RIGHT,
    val style: DateStampStyle = DateStampStyle.QUARTZ_DATE,
)

enum class CameraBodyType {
    SLR_WARM,
    RANGEFINDER_CREAM,
    COMPACT_SLIDE,
    INSTANT_BOX,
    DISPOSABLE_FLASH,
    ANTIQUE_BOX,
    NOIR_TLR,
    CAMCORDER_88,
}

/**
 * Single effect definition shared by live preview (Media3Effect), captured photo
 * (offscreen GLSL), and imported photo editor.
 */
data class LookParams(
    val exposure: Float = 0f,           // -1..1 EV-ish offset
    val contrast: Float = 0f,           // -1..1
    val saturation: Float = 0f,         // -1..1
    val temperature: Float = 0f,        // -1 (cool) .. 1 (warm)
    val fade: Float = 0f,               // 0..1 lifted blacks / faded look
    val monochrome: Float = 0f,         // 0..1 grayscale mix
    val sepia: Float = 0f,              // 0..1 sepia tone mix
    val shadowTintR: Float = 0f,        // -0.3..0.3
    val shadowTintG: Float = 0f,
    val shadowTintB: Float = 0f,
    val highlightTintR: Float = 0f,     // -0.3..0.3
    val highlightTintG: Float = 0f,
    val highlightTintB: Float = 0f,
    val grain: Float = 0f,              // 0..1
    val vignette: Float = 0f,           // 0..1
    val bloom: Float = 0f,              // 0..1
    val softBlur: Float = 0f,           // 0..1
    val chromaticAberration: Float = 0f,// 0..1
    val lightLeak: Float = 0f,          // 0..1
    val dust: Float = 0f,               // 0..1
    val scratches: Float = 0f,          // 0..1
    val scanlines: Float = 0f,          // 0..1
    val chromaBleed: Float = 0f,        // 0..1
    val lineJitter: Float = 0f,         // 0..1
    val flashLook: Float = 0f,          // 0..1 center flash falloff
    val frameStyle: FrameStyle = FrameStyle.NONE,
    val defaultDateStamp: Boolean = false,
    val defaultDateStyle: DateStampStyle = DateStampStyle.QUARTZ_DATE,
)

/** Per-effect on/off toggles and tone tweaks adjustable from the Tweak panel. */
data class LookTweakState(
    val exposure: Float = 0f,
    val contrast: Float = 0f,
    val saturation: Float = 0f,
    val temperature: Float = 0f,
    val fade: Float = 0f,
    val colorGradeEnabled: Boolean = true,
    val grainEnabled: Boolean = true,
    val grainStrength: Float = 1f,
    val vignetteEnabled: Boolean = true,
    val vignetteStrength: Float = 1f,
    val bloomEnabled: Boolean = true,
    val bloomStrength: Float = 1f,
    val softBlurEnabled: Boolean = true,
    val softBlurStrength: Float = 1f,
    val chromaticAberrationEnabled: Boolean = true,
    val chromaticAberrationStrength: Float = 1f,
    val lightLeakEnabled: Boolean = true,
    val lightLeakStrength: Float = 1f,
    val dustEnabled: Boolean = true,
    val dustStrength: Float = 1f,
    val scratchesEnabled: Boolean = true,
    val scratchesStrength: Float = 1f,
    val scanlinesEnabled: Boolean = true,
    val scanlinesStrength: Float = 1f,
    val frameEnabled: Boolean = true,
)

/** Flattened, clamped uniform payload sent identically to preview and offscreen shaders. */
data class EffectiveShaderParams(
    val intensity: Float = 1f,
    val exposure: Float = 0f,
    val contrast: Float = 0f,
    val saturation: Float = 0f,
    val temperature: Float = 0f,
    val fade: Float = 0f,
    val monochrome: Float = 0f,
    val sepia: Float = 0f,
    val shadowTintR: Float = 0f,
    val shadowTintG: Float = 0f,
    val shadowTintB: Float = 0f,
    val highlightTintR: Float = 0f,
    val highlightTintG: Float = 0f,
    val highlightTintB: Float = 0f,
    val grain: Float = 0f,
    val vignette: Float = 0f,
    val bloom: Float = 0f,
    val softBlur: Float = 0f,
    val chromaticAberration: Float = 0f,
    val lightLeak: Float = 0f,
    val dust: Float = 0f,
    val scratches: Float = 0f,
    val scanlines: Float = 0f,
    val chromaBleed: Float = 0f,
    val lineJitter: Float = 0f,
    val flashLook: Float = 0f,
    val frameStyle: FrameStyle = FrameStyle.NONE,
)

data class CameraLook(
    val id: String,
    val name: String,
    val tagline: String,
    val accentHex: Long,
    val secondaryHex: Long,
    val baseParams: LookParams,
    val bodyType: CameraBodyType,
    val isCustom: Boolean = false,
    val baseCameraId: String = id,
)

fun resolveEffectiveParams(
    base: LookParams,
    intensity: Float,
    tweaks: LookTweakState = LookTweakState(),
): EffectiveShaderParams {
    val k = intensity.coerceIn(0f, 1f)
    val gradeK = if (tweaks.colorGradeEnabled) k else 0f
    return EffectiveShaderParams(
        intensity = k,
        exposure = clamp(base.exposure * gradeK + tweaks.exposure, -1f, 1f),
        contrast = clamp(base.contrast * gradeK + tweaks.contrast, -1f, 1f),
        saturation = clamp(base.saturation * gradeK + tweaks.saturation, -1f, 1f),
        temperature = clamp(base.temperature * gradeK + tweaks.temperature, -1f, 1f),
        fade = clamp(base.fade * gradeK + tweaks.fade, 0f, 1f),
        monochrome = clamp(base.monochrome * gradeK, 0f, 1f),
        sepia = clamp(base.sepia * gradeK, 0f, 1f),
        shadowTintR = base.shadowTintR * gradeK,
        shadowTintG = base.shadowTintG * gradeK,
        shadowTintB = base.shadowTintB * gradeK,
        highlightTintR = base.highlightTintR * gradeK,
        highlightTintG = base.highlightTintG * gradeK,
        highlightTintB = base.highlightTintB * gradeK,
        grain = if (tweaks.grainEnabled) clamp(base.grain * k * tweaks.grainStrength, 0f, 1f) else 0f,
        vignette = if (tweaks.vignetteEnabled) clamp(base.vignette * k * tweaks.vignetteStrength, 0f, 1f) else 0f,
        bloom = if (tweaks.bloomEnabled) clamp(base.bloom * k * tweaks.bloomStrength, 0f, 1f) else 0f,
        softBlur = if (tweaks.softBlurEnabled) clamp(base.softBlur * k * tweaks.softBlurStrength, 0f, 1f) else 0f,
        chromaticAberration = if (tweaks.chromaticAberrationEnabled) {
            clamp(base.chromaticAberration * k * tweaks.chromaticAberrationStrength, 0f, 1f)
        } else {
            0f
        },
        lightLeak = if (tweaks.lightLeakEnabled) clamp(base.lightLeak * k * tweaks.lightLeakStrength, 0f, 1f) else 0f,
        dust = if (tweaks.dustEnabled) clamp(base.dust * k * tweaks.dustStrength, 0f, 1f) else 0f,
        scratches = if (tweaks.scratchesEnabled) clamp(base.scratches * k * tweaks.scratchesStrength, 0f, 1f) else 0f,
        scanlines = if (tweaks.scanlinesEnabled) clamp(base.scanlines * k * tweaks.scanlinesStrength, 0f, 1f) else 0f,
        chromaBleed = if (tweaks.scanlinesEnabled) clamp(base.chromaBleed * k * tweaks.scanlinesStrength, 0f, 1f) else 0f,
        lineJitter = if (tweaks.scanlinesEnabled) clamp(base.lineJitter * k * tweaks.scanlinesStrength, 0f, 1f) else 0f,
        flashLook = clamp(base.flashLook * k, 0f, 1f),
        frameStyle = if (tweaks.frameEnabled && k > 0.05f) base.frameStyle else FrameStyle.NONE,
    )
}

private fun clamp(v: Float, lo: Float, hi: Float): Float = max(lo, min(hi, v))

object BuiltInCameras {
    val GOLDEN_SUMMER = CameraLook(
        id = "golden_summer",
        name = "Golden Summer",
        tagline = "Warm sun, faded blacks, soft grain",
        accentHex = 0xFFD98A3EL,
        secondaryHex = 0xFF6B4423L,
        bodyType = CameraBodyType.SLR_WARM,
        baseParams = LookParams(
            exposure = 0.06f,
            contrast = 0.08f,
            saturation = 0.14f,
            temperature = 0.34f,
            fade = 0.16f,
            shadowTintR = 0.04f,
            shadowTintG = 0.02f,
            shadowTintB = -0.04f,
            highlightTintR = 0.08f,
            highlightTintG = 0.03f,
            highlightTintB = -0.06f,
            grain = 0.24f,
            vignette = 0.22f,
            bloom = 0.22f,
            lightLeak = 0.18f,
        ),
    )

    val PORTRAIT_70 = CameraLook(
        id = "portrait_70",
        name = "Portrait 70",
        tagline = "Creamy skin tones, gentle contrast",
        accentHex = 0xFFD49E87L,
        secondaryHex = 0xFF8C6253L,
        bodyType = CameraBodyType.RANGEFINDER_CREAM,
        baseParams = LookParams(
            exposure = 0.08f,
            contrast = -0.14f,
            saturation = -0.08f,
            temperature = 0.16f,
            fade = 0.14f,
            shadowTintR = 0.03f,
            shadowTintG = 0.01f,
            shadowTintB = 0.02f,
            highlightTintR = 0.07f,
            highlightTintG = 0.03f,
            highlightTintB = -0.02f,
            grain = 0.16f,
            vignette = 0.16f,
            bloom = 0.28f,
            softBlur = 0.18f,
        ),
    )

    val NOIR = CameraLook(
        id = "noir",
        name = "Noir",
        tagline = "Bold contrast black & white",
        accentHex = 0xFF444448L,
        secondaryHex = 0xFF1E1E22L,
        bodyType = CameraBodyType.NOIR_TLR,
        baseParams = LookParams(
            exposure = -0.04f,
            contrast = 0.44f,
            saturation = -1f,
            monochrome = 1f,
            fade = 0.04f,
            grain = 0.34f,
            vignette = 0.42f,
            bloom = 0.10f,
        ),
    )

    val all: List<CameraLook> = listOf(GOLDEN_SUMMER, PORTRAIT_70, NOIR)

    fun byId(id: String): CameraLook = all.firstOrNull { it.id == id } ?: GOLDEN_SUMMER
}
