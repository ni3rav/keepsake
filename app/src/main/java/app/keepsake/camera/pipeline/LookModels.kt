package app.keepsake.camera.pipeline

import app.keepsake.camera.fonts.FontRef
import kotlinx.serialization.Serializable
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Capture aspect ratios shown identically in the live viewfinder and exported JPEG.
 * - 4:3 and 3:2 orient with the photo/sensor (3:4 / 2:3 in portrait).
 * - 16:9 is widescreen cinema landscape; 4:5 and 9:16 are vertical portrait; 1:1 is square.
 */
@Serializable
enum class AspectRatioOption(val label: String) {
    RATIO_4_3("4:3"),
    RATIO_3_2("3:2"),
    RATIO_16_9("16:9"),
    RATIO_1_1("1:1"),
    RATIO_4_5("4:5"),
    RATIO_9_16("9:16"),
    ;

    fun targetWidthOverHeight(isPortrait: Boolean): Float = when (this) {
        RATIO_4_3 -> if (isPortrait) 3f / 4f else 4f / 3f
        RATIO_3_2 -> if (isPortrait) 2f / 3f else 3f / 2f
        RATIO_16_9 -> 16f / 9f
        RATIO_1_1 -> 1f
        RATIO_4_5 -> 4f / 5f
        RATIO_9_16 -> 9f / 16f
    }
}

data class CropRect(val left: Int, val top: Int, val width: Int, val height: Int)

/** Pure JVM center-crop calculator so preview framing and JPEG output match identically. */
object CropUtils {
    fun computeCenterCrop(srcWidth: Int, srcHeight: Int, targetAspect: Float): CropRect {
        if (srcWidth <= 0 || srcHeight <= 0 || targetAspect <= 0f) {
            return CropRect(0, 0, max(1, srcWidth), max(1, srcHeight))
        }
        val srcAspect = srcWidth.toFloat() / srcHeight.toFloat()
        return if (srcAspect > targetAspect) {
            // Source is wider than target -> crop left & right.
            val cropW = (srcHeight * targetAspect).roundToInt().coerceIn(1, srcWidth)
            val left = (srcWidth - cropW) / 2
            CropRect(left, 0, cropW, srcHeight)
        } else {
            // Source is taller than target -> crop top & bottom.
            val cropH = (srcWidth / targetAspect).roundToInt().coerceIn(1, srcHeight)
            val top = (srcHeight - cropH) / 2
            CropRect(0, top, srcWidth, cropH)
        }
    }
}

@Serializable
enum class FrameStyle(val label: String) {
    NONE("None"),
    INSTANT("Instant"),
    FILM_BORDER("Film"),
    MATTE("Matte"),
    FINE_LINE("Line"),
    ROUNDED("Rounded"),
}

@Serializable
enum class FrameColor(val label: String, val argb: Long) {
    WHITE("White", 0xFFF8F5EEL),
    IVORY("Ivory", 0xFFEFE4D0L),
    KRAFT("Kraft", 0xFFC5A680L),
    SAGE("Sage", 0xFFD2D8CAL),
    DUST_ROSE("Rose", 0xFFEAD7D1L),
    OBSIDIAN("Black", 0xFF171513L),
    ESPRESSO("Espresso", 0xFF33261EL),
    SLATE("Slate", 0xFF28313BL),
    BURGUNDY("Wine", 0xFF4A2528L),
}

@Serializable
enum class AccentLineStyle(val label: String) {
    SOLID("Solid"),
    DOUBLE("Double"),
    DASHED("Dashed"),
}

@Serializable
enum class FrameAccentColor(val label: String, val argb: Long?) {
    AUTO("Auto", null),
    GOLD("Gold", 0xFFD9B26EL),
    WHITE("White", 0xFFF5EBDDL),
    BLACK("Black", 0xFF1F1915L),
    RUST("Rust", 0xFFC75B39L),
    SAGE("Sage", 0xFF7B9E83L),
}

@Serializable
enum class CaptionColor(val label: String, val argb: Long?) {
    AUTO("Auto", null),
    INK("Ink", 0xFF2B2118L),
    CREAM("Cream", 0xFFF4EADAL),
    AMBER("Amber", 0xFFD98A3EL),
    RUST("Rust", 0xFFB84C35L),
    SLATE("Slate", 0xFF475563L),
}

@Serializable
enum class TextAlignOption(val label: String) {
    LEFT("Left"),
    CENTER("Center"),
    RIGHT("Right"),
}

@Serializable
data class FrameConfig(
    val style: FrameStyle = FrameStyle.NONE,
    val color: FrameColor = FrameColor.WHITE,
    val thickness: Float = 0.06f,         // 0.02..0.18 relative to short edge
    val bottomChinRatio: Float = 2.6f,    // 1.0..4.5 multiplier for weighted bottom chin
    val cornerRadius: Float = 0.0f,       // 0.0..0.14 relative to short edge (works on ALL styles)
    val borderOpacity: Float = 1f,        // 0.25..1.0 blended cleanly over warm dark backdrop
    val accentLineWidth: Float = 0.45f,   // 0.0..1.0 normalized hairline/rule weight
    val accentLineStyle: AccentLineStyle = AccentLineStyle.SOLID,
    val accentLineColor: FrameAccentColor = FrameAccentColor.AUTO,
    val innerBorder: Boolean = true,
    val innerShadow: Float = 0.45f,       // 0.0..1.0 recessed well depth shadow
    val sprocketHoles: Boolean = true,
    val filmMarkings: Boolean = true,
    val filmEdgeText: String = "KEEPSAKE 400",
    val filmFrameNumber: String = "12A",
    val paperTexture: Float = 0.25f,      // 0.0..1.0 tactile cotton rag grain & fibers
    val captionText: String? = null,
    val captionFont: FontRef = FontRef.SERIF_ITALIC,
    val captionSize: Float = 1.0f,        // 0.6..1.8 multiplier
    val captionColor: CaptionColor = CaptionColor.AUTO,
    val captionAlign: TextAlignOption = TextAlignOption.CENTER,
)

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
    WHITE("White", 0xFFFFFFFFL),
    GOLD("Gold", 0xFFEBC16BL),
}

@Serializable
enum class DateStampStyle {
    QUARTZ_DATE,
    CAMCORDER,
}

@Serializable
enum class DateStampFormat(val label: String, val pattern: String) {
    QUARTZ_SHORT("'26 12 30", "''yy  MM  dd"),
    DOT_FULL("2026.12.30", "yyyy.MM.dd"),
    SLASH_DAY("30/12/26", "dd/MM/yy"),
    MONTH_DAY("DEC 30 '26", "MMM dd ''yy"),
    CAMCORDER_FULL("DEC 30 2026 23:30", "MMM dd yyyy  HH:mm"),
}

@Serializable
data class DateStampConfig(
    val enabled: Boolean = false,
    val customDateText: String? = null,
    val color: DateStampColor = DateStampColor.AMBER,
    val position: DateStampPosition = DateStampPosition.BOTTOM_RIGHT,
    val style: DateStampStyle = DateStampStyle.QUARTZ_DATE,
    val format: DateStampFormat = DateStampFormat.QUARTZ_SHORT,
    val font: FontRef = FontRef.MONO,
    val sizeScale: Float = 1.0f,          // 0.6..1.8
    val glow: Float = 0.7f,               // 0.0..1.0
    val opacity: Float = 1.0f,            // 0.3..1.0
    val letterSpacing: Float = 0.12f,     // 0.0..0.3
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
    RANGEFINDER_NIGHT,
    COMPACT_SAGE,
}

/**
 * Single effect definition shared by live preview (Media3Effect), captured photo
 * (offscreen GLSL), and imported photo editor.
 */
@Serializable
data class LookParams(
    val exposure: Float = 0f,           // -1..1
    val contrast: Float = 0f,           // -1..1
    val highlights: Float = 0f,         // -1..1
    val shadows: Float = 0f,            // -1..1
    val saturation: Float = 0f,         // -1..1
    val vibrance: Float = 0f,           // -1..1
    val temperature: Float = 0f,        // -1 (cool) .. 1 (warm)
    val tint: Float = 0f,               // -1 (green) .. 1 (magenta)
    val sharpness: Float = 0f,          // 0..1
    val fade: Float = 0f,               // 0..1 lifted blacks
    val monochrome: Float = 0f,         // 0..1 grayscale mix
    val sepia: Float = 0f,              // 0..1 sepia mix
    val shadowTintR: Float = 0f,
    val shadowTintG: Float = 0f,
    val shadowTintB: Float = 0f,
    val highlightTintR: Float = 0f,
    val highlightTintG: Float = 0f,
    val highlightTintB: Float = 0f,
    val grain: Float = 0f,              // 0..1
    val grainSize: Float = 0.45f,       // 0..1 (fine..chunky)
    val vignette: Float = 0f,           // 0..1
    val bloom: Float = 0f,              // 0..1
    val softBlur: Float = 0f,           // 0..1
    val chromaticAberration: Float = 0f,// 0..1
    val lightLeak: Float = 0f,          // 0..1
    val lightLeakSeed: Float = 1.7f,
    val dust: Float = 0f,               // 0..1
    val scratches: Float = 0f,          // 0..1
    val scanlines: Float = 0f,          // 0..1
    val chromaBleed: Float = 0f,        // 0..1
    val lineJitter: Float = 0f,         // 0..1
    val flashLook: Float = 0f,          // 0..1
    val frame: FrameConfig = FrameConfig(),
    val defaultDateStamp: Boolean = false,
    val defaultDateStyle: DateStampStyle = DateStampStyle.QUARTZ_DATE,
)

/**
 * Editable adjustments applied on top of a camera's base look.
 * Effect overrides are nullable direct values (0..1): when null, the camera's base value
 * (scaled by intensity) is used; when non-null, ANY effect can be dialed strongly on ANY camera!
 */
@Serializable
data class LookTweakState(
    val exposure: Float = 0f,
    val contrast: Float = 0f,
    val highlights: Float = 0f,
    val shadows: Float = 0f,
    val saturation: Float = 0f,
    val vibrance: Float = 0f,
    val temperature: Float = 0f,
    val tint: Float = 0f,
    val sharpness: Float = 0f,
    val fade: Float = 0f,
    val colorGradeEnabled: Boolean = true,
    val grainOverride: Float? = null,
    val grainSizeOverride: Float? = null,
    val vignetteOverride: Float? = null,
    val bloomOverride: Float? = null,
    val softBlurOverride: Float? = null,
    val chromaticAberrationOverride: Float? = null,
    val lightLeakOverride: Float? = null,
    val dustOverride: Float? = null,
    val scratchesOverride: Float? = null,
    val scanlinesOverride: Float? = null,
    val chromaBleedOverride: Float? = null,
    val lineJitterOverride: Float? = null,
    val flashLookOverride: Float? = null,
    val frameOverride: FrameConfig? = null,
    val sepiaVariant: Boolean = false,
)

/** Flattened, clamped uniform payload sent identically to preview and offscreen shaders. */
data class EffectiveShaderParams(
    val intensity: Float = 1f,
    val exposure: Float = 0f,
    val contrast: Float = 0f,
    val highlights: Float = 0f,
    val shadows: Float = 0f,
    val saturation: Float = 0f,
    val vibrance: Float = 0f,
    val temperature: Float = 0f,
    val tint: Float = 0f,
    val sharpness: Float = 0f,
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
    val grainSize: Float = 0.45f,
    val vignette: Float = 0f,
    val bloom: Float = 0f,
    val softBlur: Float = 0f,
    val chromaticAberration: Float = 0f,
    val lightLeak: Float = 0f,
    val lightLeakSeed: Float = 1.7f,
    val dust: Float = 0f,
    val scratches: Float = 0f,
    val scanlines: Float = 0f,
    val chromaBleed: Float = 0f,
    val lineJitter: Float = 0f,
    val flashLook: Float = 0f,
    val frame: FrameConfig = FrameConfig(),
) {
    val frameStyle: FrameStyle get() = frame.style
}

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
        format = if (baseParams.defaultDateStyle == DateStampStyle.CAMCORDER) {
            DateStampFormat.CAMCORDER_FULL
        } else {
            DateStampFormat.QUARTZ_SHORT
        },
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
    val chosenFrame = tweaks.frameOverride ?: base.frame
    val sepiaAmount = when {
        tweaks.sepiaVariant -> clamp(0.90f * k, 0f, 1f)
        else -> clamp(base.sepia * gradeK, 0f, 1f)
    }
    val monoAmount = if (tweaks.sepiaVariant && base.sepia > 0f) 0f else clamp(base.monochrome * gradeK, 0f, 1f)
    return EffectiveShaderParams(
        intensity = k,
        exposure = clamp(base.exposure * gradeK + tweaks.exposure, -1f, 1f),
        contrast = clamp(base.contrast * gradeK + tweaks.contrast, -1f, 1f),
        highlights = clamp(base.highlights * gradeK + tweaks.highlights, -1f, 1f),
        shadows = clamp(base.shadows * gradeK + tweaks.shadows, -1f, 1f),
        saturation = clamp(base.saturation * gradeK + tweaks.saturation, -1f, 1f),
        vibrance = clamp(base.vibrance * gradeK + tweaks.vibrance, -1f, 1f),
        temperature = clamp(base.temperature * gradeK + tweaks.temperature, -1f, 1f),
        tint = clamp(base.tint * gradeK + tweaks.tint, -1f, 1f),
        sharpness = clamp(base.sharpness * k + tweaks.sharpness, 0f, 1f),
        fade = clamp(base.fade * gradeK + tweaks.fade, 0f, 1f),
        monochrome = monoAmount,
        sepia = sepiaAmount,
        shadowTintR = base.shadowTintR * gradeK,
        shadowTintG = base.shadowTintG * gradeK,
        shadowTintB = base.shadowTintB * gradeK,
        highlightTintR = base.highlightTintR * gradeK,
        highlightTintG = base.highlightTintG * gradeK,
        highlightTintB = base.highlightTintB * gradeK,
        grain = clamp(tweaks.grainOverride ?: (base.grain * k), 0f, 1f),
        grainSize = clamp(tweaks.grainSizeOverride ?: base.grainSize, 0f, 1f),
        vignette = clamp(tweaks.vignetteOverride ?: (base.vignette * k), 0f, 1f),
        bloom = clamp(tweaks.bloomOverride ?: (base.bloom * k), 0f, 1f),
        softBlur = clamp(tweaks.softBlurOverride ?: (base.softBlur * k), 0f, 1f),
        chromaticAberration = clamp(tweaks.chromaticAberrationOverride ?: (base.chromaticAberration * k), 0f, 1f),
        lightLeak = clamp(tweaks.lightLeakOverride ?: (base.lightLeak * k), 0f, 1f),
        lightLeakSeed = base.lightLeakSeed,
        dust = clamp(tweaks.dustOverride ?: (base.dust * k), 0f, 1f),
        scratches = clamp(tweaks.scratchesOverride ?: (base.scratches * k), 0f, 1f),
        scanlines = clamp(tweaks.scanlinesOverride ?: (base.scanlines * k), 0f, 1f),
        chromaBleed = clamp(tweaks.chromaBleedOverride ?: (base.chromaBleed * k), 0f, 1f),
        lineJitter = clamp(tweaks.lineJitterOverride ?: (base.lineJitter * k), 0f, 1f),
        flashLook = clamp(tweaks.flashLookOverride ?: (base.flashLook * k), 0f, 1f),
        frame = if (k > 0.05f || tweaks.frameOverride != null) chosenFrame else FrameConfig(),
    )
}

private fun clamp(v: Float, lo: Float, hi: Float): Float = max(lo, min(hi, v))

object BuiltInCameras {
    val GOLDEN_SUMMER = CameraLook(
        id = "golden_summer",
        name = "Golden Summer",
        tagline = "Honey highlights, warm fade, dreamy sun leak",
        accentHex = 0xFFD98A3EL,
        secondaryHex = 0xFF6B4423L,
        bodyType = CameraBodyType.SLR_WARM,
        baseParams = LookParams(
            exposure = 0.08f,
            contrast = 0.14f,
            highlights = -0.18f,
            shadows = 0.22f,
            saturation = 0.20f,
            vibrance = 0.24f,
            temperature = 0.42f,
            tint = 0.06f,
            fade = 0.22f,
            shadowTintR = 0.05f,
            shadowTintG = 0.04f,
            shadowTintB = -0.05f,
            highlightTintR = 0.14f,
            highlightTintG = 0.06f,
            highlightTintB = -0.09f,
            grain = 0.34f,
            grainSize = 0.48f,
            vignette = 0.28f,
            bloom = 0.38f,
            lightLeak = 0.32f,
            lightLeakSeed = 1.2f,
        ),
    )

    val PORTRAIT_70 = CameraLook(
        id = "portrait_70",
        name = "Portrait 70",
        tagline = "Peachy cream skin, airy soft-focus glow",
        accentHex = 0xFFD49E87L,
        secondaryHex = 0xFF8C6253L,
        bodyType = CameraBodyType.RANGEFINDER_CREAM,
        baseParams = LookParams(
            exposure = 0.12f,
            contrast = -0.22f,
            highlights = -0.24f,
            shadows = 0.28f,
            saturation = -0.12f,
            vibrance = 0.16f,
            temperature = 0.22f,
            tint = 0.14f,
            fade = 0.18f,
            shadowTintR = 0.05f,
            shadowTintG = 0.02f,
            shadowTintB = 0.03f,
            highlightTintR = 0.10f,
            highlightTintG = 0.05f,
            highlightTintB = -0.01f,
            grain = 0.20f,
            grainSize = 0.28f,
            vignette = 0.18f,
            bloom = 0.42f,
            softBlur = 0.26f,
        ),
    )

    val CHROME_SLIDE = CameraLook(
        id = "chrome_slide",
        name = "Chrome Slide",
        tagline = "Rich slide colors, crisp S-curve, deep blacks",
        accentHex = 0xFFC74636L,
        secondaryHex = 0xFF2E3B4EL,
        bodyType = CameraBodyType.COMPACT_SLIDE,
        baseParams = LookParams(
            exposure = -0.04f,
            contrast = 0.48f,
            highlights = 0.12f,
            shadows = -0.26f,
            saturation = 0.46f,
            vibrance = 0.34f,
            temperature = -0.12f,
            tint = -0.04f,
            sharpness = 0.36f,
            fade = 0.0f,
            shadowTintR = -0.03f,
            shadowTintG = 0.01f,
            shadowTintB = 0.08f,
            highlightTintR = 0.06f,
            highlightTintG = 0.03f,
            highlightTintB = -0.02f,
            grain = 0.22f,
            grainSize = 0.22f,
            vignette = 0.38f,
            bloom = 0.16f,
            chromaticAberration = 0.18f,
        ),
    )

    val INSTANT = CameraLook(
        id = "instant",
        name = "Instant",
        tagline = "Pastel wash, cyan shadows, classic print frame",
        accentHex = 0xFF6DA6A8L,
        secondaryHex = 0xFFEDE6D9L,
        bodyType = CameraBodyType.INSTANT_BOX,
        baseParams = LookParams(
            exposure = 0.14f,
            contrast = -0.16f,
            highlights = -0.14f,
            shadows = 0.26f,
            saturation = -0.20f,
            vibrance = 0.10f,
            temperature = -0.14f,
            tint = -0.08f,
            fade = 0.36f,
            shadowTintR = -0.10f,
            shadowTintG = 0.07f,
            shadowTintB = 0.10f,
            highlightTintR = 0.08f,
            highlightTintG = 0.06f,
            highlightTintB = -0.04f,
            grain = 0.28f,
            grainSize = 0.42f,
            vignette = 0.34f,
            bloom = 0.40f,
            softBlur = 0.22f,
            lightLeak = 0.16f,
            lightLeakSeed = 3.4f,
            frame = FrameConfig(
                style = FrameStyle.INSTANT,
                color = FrameColor.WHITE,
                thickness = 0.055f,
                bottomChinRatio = 2.8f,
                innerBorder = true,
                paperTexture = 0.25f,
            ),
        ),
    )

    val DISPOSABLE = CameraLook(
        id = "disposable",
        name = "Disposable",
        tagline = "Harsh flash pop, green cast, gritty edges",
        accentHex = 0xFFE3B23CL,
        secondaryHex = 0xFF316650L,
        bodyType = CameraBodyType.DISPOSABLE_FLASH,
        baseParams = LookParams(
            exposure = 0.04f,
            contrast = 0.30f,
            highlights = 0.18f,
            shadows = -0.10f,
            saturation = 0.22f,
            temperature = 0.06f,
            tint = -0.22f,
            sharpness = 0.18f,
            fade = 0.16f,
            shadowTintR = -0.05f,
            shadowTintG = 0.08f,
            shadowTintB = 0.02f,
            grain = 0.56f,
            grainSize = 0.62f,
            vignette = 0.66f,
            chromaticAberration = 0.42f,
            lightLeak = 0.34f,
            lightLeakSeed = 5.1f,
            dust = 0.36f,
            flashLook = 0.85f,
            defaultDateStamp = true,
            defaultDateStyle = DateStampStyle.QUARTZ_DATE,
        ),
    )

    val SILVER_1920 = CameraLook(
        id = "silver_1920",
        name = "Silver 1920",
        tagline = "Heirloom sepia, heavy grain, dust & scratches",
        accentHex = 0xFF9E7F56L,
        secondaryHex = 0xFF473726L,
        bodyType = CameraBodyType.ANTIQUE_BOX,
        baseParams = LookParams(
            exposure = -0.02f,
            contrast = 0.34f,
            highlights = -0.10f,
            shadows = -0.14f,
            saturation = -1f,
            sepia = 0.92f,
            fade = 0.24f,
            grain = 0.62f,
            grainSize = 0.68f,
            vignette = 0.68f,
            softBlur = 0.24f,
            dust = 0.72f,
            scratches = 0.78f,
            frame = FrameConfig(
                style = FrameStyle.FILM_BORDER,
                color = FrameColor.OBSIDIAN,
                thickness = 0.06f,
                innerBorder = true,
                sprocketHoles = true,
                filmMarkings = true,
                filmEdgeText = "SILVER 1920",
                filmFrameNumber = "08A",
                paperTexture = 0.4f,
            ),
        ),
    )

    val NOIR = CameraLook(
        id = "noir",
        name = "Noir",
        tagline = "High-contrast silver gelatin monochrome",
        accentHex = 0xFF6B6B74L,
        secondaryHex = 0xFF1E1E22L,
        bodyType = CameraBodyType.NOIR_TLR,
        baseParams = LookParams(
            exposure = -0.06f,
            contrast = 0.66f,
            highlights = 0.20f,
            shadows = -0.34f,
            saturation = -1f,
            monochrome = 1f,
            sharpness = 0.34f,
            fade = 0.05f,
            grain = 0.48f,
            grainSize = 0.54f,
            vignette = 0.56f,
            bloom = 0.16f,
        ),
    )

    val TAPE_88 = CameraLook(
        id = "tape_88",
        name = "Tape 88",
        tagline = "VHS scanlines, chroma bleed, line jitter",
        accentHex = 0xFF567EA8L,
        secondaryHex = 0xFF2B2E36L,
        bodyType = CameraBodyType.CAMCORDER_88,
        baseParams = LookParams(
            exposure = 0.05f,
            contrast = 0.14f,
            shadows = 0.16f,
            saturation = 0.16f,
            temperature = -0.08f,
            tint = 0.06f,
            fade = 0.26f,
            shadowTintR = -0.04f,
            shadowTintG = 0.03f,
            shadowTintB = 0.08f,
            grain = 0.44f,
            grainSize = 0.58f,
            vignette = 0.40f,
            chromaticAberration = 0.44f,
            scanlines = 0.82f,
            chromaBleed = 0.86f,
            lineJitter = 0.66f,
            defaultDateStamp = true,
            defaultDateStyle = DateStampStyle.CAMCORDER,
        ),
    )

    val MIDNIGHT_NEON = CameraLook(
        id = "midnight_neon",
        name = "Midnight Neon",
        tagline = "Cyan shadows, amber-rose night halation",
        accentHex = 0xFF3FB8C4L,
        secondaryHex = 0xFF1F2736L,
        bodyType = CameraBodyType.RANGEFINDER_NIGHT,
        baseParams = LookParams(
            exposure = -0.06f,
            contrast = 0.42f,
            highlights = -0.10f,
            shadows = -0.18f,
            saturation = 0.30f,
            vibrance = 0.36f,
            temperature = -0.34f,
            tint = 0.18f,
            sharpness = 0.24f,
            fade = 0.10f,
            shadowTintR = -0.10f,
            shadowTintG = 0.06f,
            shadowTintB = 0.14f,
            highlightTintR = 0.15f,
            highlightTintG = -0.02f,
            highlightTintB = 0.08f,
            grain = 0.42f,
            grainSize = 0.46f,
            vignette = 0.52f,
            bloom = 0.68f,
            chromaticAberration = 0.26f,
        ),
    )

    val SAGE_MORNING = CameraLook(
        id = "sage_morning",
        name = "Sage Morning",
        tagline = "Airy eucalyptus greens, calm editorial matte",
        accentHex = 0xFF7B9E83L,
        secondaryHex = 0xFF3B4D40L,
        bodyType = CameraBodyType.COMPACT_SAGE,
        baseParams = LookParams(
            exposure = 0.10f,
            contrast = -0.10f,
            highlights = -0.26f,
            shadows = 0.24f,
            saturation = -0.14f,
            vibrance = 0.18f,
            temperature = -0.06f,
            tint = -0.16f,
            sharpness = 0.16f,
            fade = 0.22f,
            shadowTintR = -0.04f,
            shadowTintG = 0.05f,
            shadowTintB = 0.03f,
            highlightTintR = 0.04f,
            highlightTintG = 0.06f,
            highlightTintB = 0.02f,
            grain = 0.18f,
            grainSize = 0.25f,
            vignette = 0.16f,
            bloom = 0.22f,
            frame = FrameConfig(
                style = FrameStyle.FINE_LINE,
                color = FrameColor.IVORY,
                thickness = 0.05f,
                accentLineWidth = 0.5f,
                innerBorder = true,
                paperTexture = 0.3f,
            ),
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
        MIDNIGHT_NEON,
        SAGE_MORNING,
    )

    fun byId(id: String): CameraLook = all.firstOrNull { it.id == id } ?: GOLDEN_SUMMER
}
