package app.keepsake.camera.pipeline

import kotlinx.serialization.Serializable
import kotlin.math.max
import kotlin.math.min

@Serializable
enum class FrameStyle(val label: String) {
    NONE("None"),
    INSTANT_WHITE("Instant"),
    FILM_BORDER("Film"),
    DARK_MATTE("Matte"),
}

@Serializable
enum class DateStampPosition(val label: String) {
    BOTTOM_RIGHT("Bottom right"),
    BOTTOM_LEFT("Bottom left"),
    TOP_RIGHT("Top right"),
}

@Serializable
enum class DateStampColor(val label: String, val argb: Long) {
    AMBER("Amber", 0xFFFF8C2BL),
    RED("Red", 0xFFFF4D3AL),
    CREAM("Cream", 0xFFFFF0D4L),
    GREEN("Green", 0xFF7CEB7AL),
}

@Serializable
enum class DateStampStyle {
    QUARTZ_DATE,
    CAMCORDER,
}

@Serializable
data class DateStampConfig(
    val enabled: Boolean = false,
    val customDateText: String? = null,
    val color: DateStampColor = DateStampColor.AMBER,
    val position: DateStampPosition = DateStampPosition.BOTTOM_RIGHT,
    val style: DateStampStyle = DateStampStyle.QUARTZ_DATE,
)

@Serializable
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
@Serializable
data class LookParams(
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
    val defaultDateStamp: Boolean = false,
    val defaultDateStyle: DateStampStyle = DateStampStyle.QUARTZ_DATE,
)

/** Per-effect on/off toggles and tone tweaks adjustable from the Tweak panel. */
@Serializable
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
    val frameStyleOverride: FrameStyle? = null,
    val sepiaVariant: Boolean = false,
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
    val defaultIntensity: Float = 1f,
    val defaultTweaks: LookTweakState = LookTweakState(),
    val defaultDateStamp: DateStampConfig = DateStampConfig(
        enabled = baseParams.defaultDateStamp,
        style = baseParams.defaultDateStyle,
    ),
)

@Serializable
data class CustomPreset(
    val id: String,
    val name: String,
    val baseCameraId: String,
    val accentHex: Long,
    val intensity: Float = 1f,
    val tweaks: LookTweakState = LookTweakState(),
    val dateStamp: DateStampConfig = DateStampConfig(),
    val createdAtMs: Long = 0L,
) {
    fun toCameraLook(): CameraLook {
        val base = BuiltInCameras.byId(baseCameraId)
        return CameraLook(
            id = id,
            name = name,
            tagline = "Custom · ${base.name}",
            accentHex = accentHex,
            secondaryHex = base.secondaryHex,
            baseParams = base.baseParams,
            bodyType = base.bodyType,
            isCustom = true,
            baseCameraId = base.id,
            defaultIntensity = intensity,
            defaultTweaks = tweaks,
            defaultDateStamp = dateStamp,
        )
    }
}

fun resolveEffectiveParams(
    base: LookParams,
    intensity: Float,
    tweaks: LookTweakState = LookTweakState(),
): EffectiveShaderParams {
    val k = intensity.coerceIn(0f, 1f)
    val gradeK = if (tweaks.colorGradeEnabled) k else 0f
    val chosenFrame = tweaks.frameStyleOverride ?: base.frameStyle
    val sepiaAmount = when {
        tweaks.sepiaVariant -> clamp(0.85f * k, 0f, 1f)
        else -> clamp(base.sepia * gradeK, 0f, 1f)
    }
    val monoAmount = if (tweaks.sepiaVariant && base.sepia > 0f) 0f else clamp(base.monochrome * gradeK, 0f, 1f)
    return EffectiveShaderParams(
        intensity = k,
        exposure = clamp(base.exposure * gradeK + tweaks.exposure, -1f, 1f),
        contrast = clamp(base.contrast * gradeK + tweaks.contrast, -1f, 1f),
        saturation = clamp(base.saturation * gradeK + tweaks.saturation, -1f, 1f),
        temperature = clamp(base.temperature * gradeK + tweaks.temperature, -1f, 1f),
        fade = clamp(base.fade * gradeK + tweaks.fade, 0f, 1f),
        monochrome = monoAmount,
        sepia = sepiaAmount,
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
        frameStyle = if (tweaks.frameEnabled && k > 0.05f) chosenFrame else FrameStyle.NONE,
    )
}

private fun clamp(v: Float, lo: Float, hi: Float): Float = max(lo, min(hi, v))

object BuiltInCameras {
    val GOLDEN_SUMMER = CameraLook(
        id = "golden_summer",
        name = "Golden Summer",
        tagline = "Warm, faded blacks, soft grain",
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
        tagline = "Creamy skin tones, low contrast",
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

    val CHROME_SLIDE = CameraLook(
        id = "chrome_slide",
        name = "Chrome Slide",
        tagline = "Punchy color, deep shadows",
        accentHex = 0xFFC74636L,
        secondaryHex = 0xFF2E3B4EL,
        bodyType = CameraBodyType.COMPACT_SLIDE,
        baseParams = LookParams(
            exposure = -0.02f,
            contrast = 0.34f,
            saturation = 0.42f,
            temperature = -0.08f,
            fade = 0.02f,
            shadowTintR = -0.02f,
            shadowTintG = 0.01f,
            shadowTintB = 0.05f,
            highlightTintR = 0.04f,
            highlightTintG = 0.02f,
            highlightTintB = -0.02f,
            grain = 0.18f,
            vignette = 0.30f,
            bloom = 0.14f,
            chromaticAberration = 0.12f,
        ),
    )

    val INSTANT = CameraLook(
        id = "instant",
        name = "Instant",
        tagline = "Washed tones, cyan shadows, white frame",
        accentHex = 0xFF6DA6A8L,
        secondaryHex = 0xFFEDE6D9L,
        bodyType = CameraBodyType.INSTANT_BOX,
        baseParams = LookParams(
            exposure = 0.10f,
            contrast = -0.10f,
            saturation = -0.16f,
            temperature = -0.10f,
            fade = 0.28f,
            shadowTintR = -0.06f,
            shadowTintG = 0.05f,
            shadowTintB = 0.07f,
            highlightTintR = 0.05f,
            highlightTintG = 0.04f,
            highlightTintB = -0.02f,
            grain = 0.22f,
            vignette = 0.28f,
            bloom = 0.30f,
            softBlur = 0.16f,
            lightLeak = 0.12f,
            frameStyle = FrameStyle.INSTANT_WHITE,
        ),
    )

    val DISPOSABLE = CameraLook(
        id = "disposable",
        name = "Disposable",
        tagline = "Flash pop, heavy vignette, date stamp",
        accentHex = 0xFFE3B23CL,
        secondaryHex = 0xFF316650L,
        bodyType = CameraBodyType.DISPOSABLE_FLASH,
        baseParams = LookParams(
            exposure = 0.02f,
            contrast = 0.22f,
            saturation = 0.18f,
            temperature = 0.08f,
            fade = 0.12f,
            shadowTintR = -0.02f,
            shadowTintG = 0.04f,
            shadowTintB = 0.01f,
            grain = 0.38f,
            vignette = 0.56f,
            chromaticAberration = 0.28f,
            lightLeak = 0.26f,
            dust = 0.25f,
            flashLook = 0.72f,
            defaultDateStamp = true,
            defaultDateStyle = DateStampStyle.QUARTZ_DATE,
        ),
    )

    val SILVER_1920 = CameraLook(
        id = "silver_1920",
        name = "Silver 1920",
        tagline = "Antique sepia, dust & scratches",
        accentHex = 0xFF9E7F56L,
        secondaryHex = 0xFF473726L,
        bodyType = CameraBodyType.ANTIQUE_BOX,
        baseParams = LookParams(
            exposure = -0.02f,
            contrast = 0.22f,
            saturation = -0.95f,
            sepia = 0.85f,
            fade = 0.18f,
            grain = 0.44f,
            vignette = 0.52f,
            softBlur = 0.20f,
            dust = 0.68f,
            scratches = 0.72f,
            frameStyle = FrameStyle.FILM_BORDER,
        ),
    )

    val NOIR = CameraLook(
        id = "noir",
        name = "Noir",
        tagline = "High contrast black and white",
        accentHex = 0xFF4D4D54L,
        secondaryHex = 0xFF1E1E22L,
        bodyType = CameraBodyType.NOIR_TLR,
        baseParams = LookParams(
            exposure = -0.04f,
            contrast = 0.48f,
            saturation = -1f,
            monochrome = 1f,
            fade = 0.04f,
            grain = 0.34f,
            vignette = 0.44f,
            bloom = 0.12f,
        ),
    )

    val TAPE_88 = CameraLook(
        id = "tape_88",
        name = "Tape 88",
        tagline = "Scanlines, chroma bleed, jitter, timestamp",
        accentHex = 0xFF567EA8L,
        secondaryHex = 0xFF2B2E36L,
        bodyType = CameraBodyType.CAMCORDER_88,
        baseParams = LookParams(
            exposure = 0.03f,
            contrast = 0.12f,
            saturation = 0.10f,
            temperature = -0.05f,
            fade = 0.20f,
            shadowTintR = -0.02f,
            shadowTintG = 0.02f,
            shadowTintB = 0.05f,
            grain = 0.32f,
            vignette = 0.34f,
            chromaticAberration = 0.35f,
            scanlines = 0.78f,
            chromaBleed = 0.85f,
            lineJitter = 0.62f,
            defaultDateStamp = true,
            defaultDateStyle = DateStampStyle.CAMCORDER,
        ),
    )

    val all: List<CameraLook> = listOf(
        GOLDEN_SUMMER,
        PORTRAIT_70,
        CHROME_SLIDE,
        INSTANT,
        DISPOSABLE,
        SILVER_1920,
        NOIR,
        TAPE_88,
    )

    fun byId(id: String): CameraLook = all.firstOrNull { it.id == id } ?: GOLDEN_SUMMER
}
