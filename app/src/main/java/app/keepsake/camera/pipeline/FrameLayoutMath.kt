package app.keepsake.camera.pipeline

import kotlin.math.max
import kotlin.math.min

/**
 * Computed proportional geometry for any frame style around a photo of size [photoWidth] x [photoHeight].
 * Shared identically by live viewfinder Compose preview and offscreen JPEG export so previews never
 * distort the photo's aspect ratio or disagree with saved output.
 */
data class FrameGeometry(
    val photoWidth: Float,
    val photoHeight: Float,
    val sidePad: Float,
    val topPad: Float,
    val bottomPad: Float,
    val totalWidth: Float,
    val totalHeight: Float,
    val innerRadius: Float,
    val outerRadius: Float,
    val strokeWidth: Float,
    val bevelDepth: Float,
    val shadowDepth: Float,
    val railOffset: Float,
    val holeWidth: Float,
    val holeHeight: Float,
    val holeStep: Float,
    val outerRuleMargin: Float,
) {
    val photoLeft: Float get() = sidePad
    val photoTop: Float get() = topPad
    val photoRight: Float get() = sidePad + photoWidth
    val photoBottom: Float get() = topPad + photoHeight
}

/** Pure JVM geometry calculator used by both viewfinder and exported JPEG renderers. */
object FrameLayoutMath {

    /**
     * Warm dark tabletop backdrop color used behind semi-transparent frames in both live preview
     * and JPEG export so lowering Border Opacity looks identical everywhere.
     */
    const val TABLE_BACKDROP_ARGB: Int = 0xFF1A1512.toInt()

    fun compute(photoWidth: Float, photoHeight: Float, frame: FrameConfig): FrameGeometry {
        val pw = max(1f, photoWidth)
        val ph = max(1f, photoHeight)
        if (frame.style == FrameStyle.NONE) {
            return FrameGeometry(
                photoWidth = pw,
                photoHeight = ph,
                sidePad = 0f,
                topPad = 0f,
                bottomPad = 0f,
                totalWidth = pw,
                totalHeight = ph,
                innerRadius = 0f,
                outerRadius = 0f,
                strokeWidth = 0f,
                bevelDepth = 0f,
                shadowDepth = 0f,
                railOffset = 0f,
                holeWidth = 0f,
                holeHeight = 0f,
                holeStep = 0f,
                outerRuleMargin = 0f,
            )
        }

        val minDim = min(pw, ph)
        val thickness = frame.thickness.coerceIn(0.02f, 0.18f)
        val pad = minDim * thickness
        val chinMult = frame.bottomChinRatio.coerceIn(1.0f, 4.5f)
        val hasCaption = !frame.captionText.isNullOrBlank()
        val captionMinBottom = if (hasCaption) max(minDim * 0.125f, minDim * 0.08f * frame.captionSize.coerceIn(0.6f, 1.8f)) else 0f

        val rawInnerRad = minDim * frame.cornerRadius.coerceIn(0f, 0.14f)
        val innerRadius = if (frame.style == FrameStyle.ROUNDED && rawInnerRad < minDim * 0.005f) {
            minDim * 0.055f
        } else {
            rawInnerRad
        }

        val strokeWidth = max(1f, minDim * (0.0018f + frame.accentLineWidth.coerceIn(0f, 1f) * 0.0095f))
        val bevelDepth = max(2f, minDim * (0.012f + thickness * 0.08f))
        val shadowDepth = minDim * (0.004f + frame.innerShadow.coerceIn(0f, 1f) * 0.028f)

        val sidePad: Float
        val topPad: Float
        val bottomPad: Float
        val railOffset: Float
        val holeWidth: Float
        val holeHeight: Float
        val holeStep: Float
        val outerRuleMargin: Float
        val outerRadius: Float

        when (frame.style) {
            FrameStyle.NONE -> {
                sidePad = 0f; topPad = 0f; bottomPad = 0f
                railOffset = 0f; holeWidth = 0f; holeHeight = 0f; holeStep = 0f
                outerRuleMargin = 0f; outerRadius = 0f
            }

            FrameStyle.INSTANT -> {
                sidePad = pad
                topPad = pad
                bottomPad = max(pad * chinMult + minDim * 0.03f, captionMinBottom)
                railOffset = 0f; holeWidth = 0f; holeHeight = 0f; holeStep = 0f
                outerRuleMargin = 0f
                outerRadius = minDim * 0.012f
            }

            FrameStyle.FILM_BORDER -> {
                val railSpace = if (frame.sprocketHoles) max(minDim * 0.082f, pad * 0.92f) else 0f
                sidePad = pad * 0.52f + railSpace
                topPad = max(pad * 0.68f, if (frame.filmMarkings) minDim * 0.052f else minDim * 0.026f)
                val extraChin = if (chinMult > 1.25f) pad * (chinMult - 1.25f) * 0.55f else 0f
                bottomPad = max(topPad + extraChin, captionMinBottom)
                railOffset = minDim * 0.01f
                holeWidth = (railSpace * 0.48f).coerceAtLeast(minDim * 0.024f)
                holeHeight = holeWidth * 1.48f
                holeStep = holeHeight * 1.72f
                outerRuleMargin = 0f
                outerRadius = minDim * 0.008f
            }

            FrameStyle.MATTE -> {
                val wide = pad * 1.38f
                sidePad = wide
                topPad = wide
                bottomPad = max(wide * (1f + (chinMult - 1f) * 0.42f), captionMinBottom)
                railOffset = 0f; holeWidth = 0f; holeHeight = 0f; holeStep = 0f
                outerRuleMargin = 0f
                outerRadius = minDim * 0.006f
            }

            FrameStyle.FINE_LINE -> {
                val base = pad * 1.15f
                sidePad = base
                topPad = base
                bottomPad = max(base * (1f + (chinMult - 1f) * 0.42f), captionMinBottom)
                railOffset = 0f; holeWidth = 0f; holeHeight = 0f; holeStep = 0f
                outerRuleMargin = max(3f, min(sidePad, topPad) * 0.34f)
                outerRadius = minDim * 0.006f
            }

            FrameStyle.ROUNDED -> {
                sidePad = pad
                topPad = pad
                bottomPad = max(pad * (1f + (chinMult - 1f) * 0.42f), captionMinBottom)
                railOffset = 0f; holeWidth = 0f; holeHeight = 0f; holeStep = 0f
                outerRuleMargin = 0f
                outerRadius = (innerRadius + pad * 0.48f).coerceAtMost(minDim * 0.16f)
            }
        }

        return FrameGeometry(
            photoWidth = pw,
            photoHeight = ph,
            sidePad = sidePad,
            topPad = topPad,
            bottomPad = bottomPad,
            totalWidth = pw + sidePad * 2f,
            totalHeight = ph + topPad + bottomPad,
            innerRadius = innerRadius,
            outerRadius = outerRadius,
            strokeWidth = strokeWidth,
            bevelDepth = bevelDepth,
            shadowDepth = shadowDepth,
            railOffset = railOffset,
            holeWidth = holeWidth,
            holeHeight = holeHeight,
            holeStep = holeStep,
            outerRuleMargin = outerRuleMargin,
        )
    }

    /**
     * Given a container of size [maxWidth] x [maxHeight] and desired [photoAspect] (width / height),
     * solves the largest [FrameGeometry] whose outer frame fits cleanly inside the container while
     * keeping the inner photo strictly at [photoAspect].
     */
    fun fitInBounds(
        maxWidth: Float,
        maxHeight: Float,
        photoAspect: Float,
        frame: FrameConfig,
    ): FrameGeometry {
        val safeW = max(1f, maxWidth)
        val safeH = max(1f, maxHeight)
        val aspect = photoAspect.coerceIn(0.25f, 4f)
        val unitGeo = compute(photoWidth = aspect, photoHeight = 1f, frame = frame)
        val scale = min(safeW / unitGeo.totalWidth, safeH / unitGeo.totalHeight)
        return compute(photoWidth = aspect * scale, photoHeight = 1f * scale, frame = frame)
    }

    /** Blends [foregroundArgb] with its own alpha on top of [backdropArgb] into an opaque ARGB color. */
    fun compositeOverBackdrop(
        foregroundArgb: Int,
        opacity: Float,
        backdropArgb: Int = TABLE_BACKDROP_ARGB,
    ): Int {
        val a = opacity.coerceIn(0f, 1f)
        val inv = 1f - a
        val fgR = (foregroundArgb shr 16) and 0xFF
        val fgG = (foregroundArgb shr 8) and 0xFF
        val fgB = foregroundArgb and 0xFF
        val bgR = (backdropArgb shr 16) and 0xFF
        val bgG = (backdropArgb shr 8) and 0xFF
        val bgB = backdropArgb and 0xFF
        val r = (fgR * a + bgR * inv).toInt().coerceIn(0, 255)
        val g = (fgG * a + bgG * inv).toInt().coerceIn(0, 255)
        val b = (fgB * a + bgB * inv).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }
}
