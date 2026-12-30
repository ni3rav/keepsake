package app.keepsake.camera.pipeline

import kotlin.math.max
import kotlin.math.min

/**
 * Computed proportional geometry for the Instant print frame around a photo of size
 * [photoWidth] x [photoHeight]. Shared identically by live viewfinder Compose preview and
 * offscreen JPEG export so previews never distort the photo's aspect ratio.
 */
data class FrameGeometry(
    val photoWidth: Float,
    val photoHeight: Float,
    val sidePad: Float,
    val topPad: Float,
    val bottomPad: Float,
    val totalWidth: Float,
    val totalHeight: Float,
    val outerRadius: Float,
    val shadowDepth: Float,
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
                outerRadius = 0f,
                shadowDepth = 0f,
            )
        }

        val minDim = min(pw, ph)
        val thickness = frame.thickness.coerceIn(0.02f, 0.16f)
        val pad = minDim * thickness
        val chinMult = frame.bottomChinRatio.coerceIn(1.5f, 4.5f)
        val bottomPad = pad * chinMult + minDim * 0.03f
        val shadowDepth = minDim * (0.006f + frame.innerShadow.coerceIn(0f, 1f) * 0.032f)
        val outerRadius = minDim * 0.012f

        return FrameGeometry(
            photoWidth = pw,
            photoHeight = ph,
            sidePad = pad,
            topPad = pad,
            bottomPad = bottomPad,
            totalWidth = pw + pad * 2f,
            totalHeight = ph + pad + bottomPad,
            outerRadius = outerRadius,
            shadowDepth = shadowDepth,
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

    /** Blends [foregroundArgb] with [opacity] on top of [backdropArgb] into an opaque ARGB color. */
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
