package app.keepsake.camera.pipeline

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import app.keepsake.camera.fonts.FontManager
import app.keepsake.camera.fonts.FontRef
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Renders resolution-independent Instant print frames (with rich archival cotton-rag paper
 * texture, subtle aging edge vignette, and recessed well shadow) and customizable date stamps.
 * Shares exact proportional geometry with live viewfinder preview via [FrameLayoutMath].
 */
object PhotoOverlayRenderer {

    fun formatDateStamp(
        takenAtMs: Long,
        style: DateStampStyle,
        customDateText: String? = null,
        format: DateStampFormat = DateStampFormat.QUARTZ_SHORT,
    ): String {
        if (!customDateText.isNullOrBlank()) return customDateText.trim()
        val effectivePattern = if (style == DateStampStyle.CAMCORDER && format == DateStampFormat.QUARTZ_SHORT) {
            DateStampFormat.CAMCORDER_FULL.pattern
        } else {
            format.pattern
        }
        return SimpleDateFormat(effectivePattern, Locale.US).format(Date(takenAtMs)).uppercase(Locale.US)
    }

    fun applyOverlays(
        source: Bitmap,
        frame: FrameConfig,
        dateStamp: DateStampConfig,
        takenAtMs: Long,
        context: Context? = null,
    ): Bitmap {
        val withStamp = if (dateStamp.enabled) {
            drawDateStamp(source, dateStamp, takenAtMs, context)
        } else {
            source
        }
        return if (frame.style == FrameStyle.INSTANT) {
            applyInstantFrame(withStamp, frame).also {
                if (withStamp !== source && withStamp !== it) withStamp.recycle()
            }
        } else {
            withStamp
        }
    }

    private fun resolveTypeface(context: Context?, font: FontRef, bold: Boolean, italic: Boolean): Typeface {
        return if (context != null) {
            FontManager.resolveTypeface(context, font, bold = bold, italic = italic)
        } else {
            val style = when {
                bold && italic -> Typeface.BOLD_ITALIC
                bold -> Typeface.BOLD
                italic -> Typeface.ITALIC
                else -> Typeface.NORMAL
            }
            when (font.id) {
                FontRef.SERIF.id, FontRef.SERIF_ITALIC.id -> Typeface.create(Typeface.SERIF, style)
                FontRef.SANS.id -> Typeface.create(Typeface.SANS_SERIF, style)
                FontRef.SCRIPT.id -> Typeface.create("cursive", style)
                else -> Typeface.create(Typeface.MONOSPACE, style)
            }
        }
    }

    private fun drawDateStamp(
        source: Bitmap,
        config: DateStampConfig,
        takenAtMs: Long,
        context: Context?,
    ): Bitmap {
        val mutable = source.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(mutable)
        val text = formatDateStamp(takenAtMs, config.style, config.customDateText, config.format)
        val minDim = max(1, minOf(mutable.width, mutable.height)).toFloat()
        val baseSize = when (config.style) {
            DateStampStyle.QUARTZ_DATE -> minDim * 0.044f
            DateStampStyle.CAMCORDER -> minDim * 0.038f
        }
        val textSize = baseSize * config.sizeScale.coerceIn(0.6f, 1.8f)
        val margin = minDim * 0.045f

        val rawColor = config.color.argb.toInt()
        val alphaInt = (config.opacity.coerceIn(0.3f, 1f) * 255f).roundToInt()
        val baseColor = Color.argb(alphaInt, Color.red(rawColor), Color.green(rawColor), Color.blue(rawColor))
        val glowStrength = config.glow.coerceIn(0f, 1f)
        val glowAlpha = (glowStrength * 0.65f * alphaInt).roundToInt()
        val tf = resolveTypeface(
            context = context,
            font = config.font,
            bold = true,
            italic = config.font.id == FontRef.SERIF_ITALIC.id,
        )

        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.textSize = textSize
            typeface = tf
            color = Color.argb(glowAlpha, Color.red(rawColor), Color.green(rawColor), Color.blue(rawColor))
            letterSpacing = config.letterSpacing.coerceIn(0f, 0.3f)
            if (glowStrength > 0.02f) {
                setShadowLayer(textSize * (0.14f + glowStrength * 0.34f), 0f, 0f, baseColor)
            }
        }
        val textPaint = Paint(glowPaint).apply {
            color = baseColor
            setShadowLayer(textSize * 0.12f, 0f, 0f, Color.argb((alphaInt * 0.72f).roundToInt(), 0, 0, 0))
        }

        val textWidth = textPaint.measureText(text)
        val fm = textPaint.fontMetrics
        val x = when (config.position) {
            DateStampPosition.BOTTOM_RIGHT, DateStampPosition.TOP_RIGHT ->
                mutable.width - margin - textWidth
            DateStampPosition.BOTTOM_LEFT -> margin
        }
        val y = when (config.position) {
            DateStampPosition.BOTTOM_RIGHT, DateStampPosition.BOTTOM_LEFT ->
                mutable.height - margin - fm.descent
            DateStampPosition.TOP_RIGHT -> margin - fm.ascent
        }

        if (config.style == DateStampStyle.CAMCORDER) {
            val playText = "PLAY \u25B6"
            val playY = margin - fm.ascent
            if (glowStrength > 0.02f) canvas.drawText(playText, margin, playY, glowPaint)
            canvas.drawText(playText, margin, playY, textPaint)
        }

        if (glowStrength > 0.02f) canvas.drawText(text, x, y, glowPaint)
        canvas.drawText(text, x, y, textPaint)
        return mutable
    }

    private fun isDarkColor(argb: Int): Boolean {
        val lum = 0.299 * Color.red(argb) + 0.587 * Color.green(argb) + 0.114 * Color.blue(argb)
        return lum < 128.0
    }

    private fun applyInstantFrame(source: Bitmap, frame: FrameConfig): Bitmap {
        val w = source.width.toFloat()
        val h = source.height.toFloat()
        val minDim = minOf(w, h)
        val geo = FrameLayoutMath.compute(w, h, frame)
        val outW = geo.totalWidth.roundToInt().coerceAtLeast(1)
        val outH = geo.totalHeight.roundToInt().coerceAtLeast(1)

        val bgColor = FrameLayoutMath.compositeOverBackdrop(frame.color.argb.toInt(), frame.borderOpacity)
        val darkBg = isDarkColor(bgColor)

        val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val outerRect = RectF(0f, 0f, outW.toFloat(), outH.toFloat())
        canvas.drawColor(FrameLayoutMath.TABLE_BACKDROP_ARGB)

        val frameBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor }
        canvas.drawRoundRect(outerRect, geo.outerRadius, geo.outerRadius, frameBgPaint)

        // Rich archival Instant paper texture (radial edge tint + fine/coarse grain + cotton fibers).
        drawInstantPaperTexture(canvas, outW, outH, frame.paperTexture, darkBg, geo.outerRadius)

        // Subtle outer physical print rim.
        val edgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (darkBg) Color.argb(46, 255, 255, 255) else Color.argb(40, 42, 30, 18)
            style = Paint.Style.STROKE
            strokeWidth = max(2f, minDim * 0.0028f)
        }
        canvas.drawRoundRect(RectF(1f, 1f, outW - 1f, outH - 1f), geo.outerRadius, geo.outerRadius, edgePaint)

        // Photo window.
        val photoRect = RectF(geo.photoLeft, geo.photoTop, geo.photoRight, geo.photoBottom)
        canvas.drawBitmap(source, geo.photoLeft, geo.photoTop, null)

        // Recessed Polaroid well shadow (top + left inner gradients + subtle lower-edge lip).
        val kS = frame.innerShadow.coerceIn(0f, 1f)
        if (kS > 0.02f && geo.shadowDepth > 0.5f) {
            val topAlpha = (145f * kS).roundToInt().coerceIn(0, 210)
            val sideAlpha = (100f * kS).roundToInt().coerceIn(0, 160)
            val topShadow = Paint().apply {
                shader = LinearGradient(
                    photoRect.left, photoRect.top, photoRect.left, photoRect.top + geo.shadowDepth,
                    Color.argb(topAlpha, 0, 0, 0), Color.TRANSPARENT, Shader.TileMode.CLAMP,
                )
            }
            val leftShadow = Paint().apply {
                shader = LinearGradient(
                    photoRect.left, photoRect.top, photoRect.left + geo.shadowDepth, photoRect.top,
                    Color.argb(sideAlpha, 0, 0, 0), Color.TRANSPARENT, Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(RectF(photoRect.left, photoRect.top, photoRect.right, photoRect.top + geo.shadowDepth), topShadow)
            canvas.drawRect(RectF(photoRect.left, photoRect.top, photoRect.left + geo.shadowDepth, photoRect.bottom), leftShadow)
        }

        // Crisp hairline bevel around photo cutout.
        val innerLipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (darkBg) Color.argb(58, 255, 248, 235) else Color.argb(52, 34, 24, 16)
            style = Paint.Style.STROKE
            strokeWidth = max(1.2f, minDim * 0.002f)
        }
        canvas.drawRect(photoRect, innerLipPaint)
        return out
    }

    /** Tactile archival cotton-rag texture with soft paper aging vignette, multi-scale grain, and fibers. */
    private fun drawInstantPaperTexture(
        canvas: Canvas,
        w: Int,
        h: Int,
        amount: Float,
        darkBg: Boolean,
        outerRadius: Float,
    ) {
        val k = amount.coerceIn(0f, 1f)
        if (k < 0.03f) return
        val rng = Random(42)
        val minDim = minOf(w, h).toFloat()
        val maxDim = maxOf(w, h).toFloat()
        val clip = Path().apply {
            addRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), outerRadius, outerRadius, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clip)

        // 1. Subtle radial warm/aged edge wash so paper never reads as flat solid color.
        val edgeTint = if (darkBg) {
            Color.argb((42 * k).roundToInt().coerceIn(0, 60), 0, 0, 0)
        } else {
            Color.argb((38 * k).roundToInt().coerceIn(0, 56), 92, 68, 40)
        }
        val vignettePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w / 2f, h / 2f, maxDim * 0.72f,
                intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, edgeTint),
                floatArrayOf(0f, 0.58f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), vignettePaint)

        // 2. Soft mottled paper tooth patches (gives unmistakable organic stock texture).
        val patchPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val patchCount = (28 + k * 54).roundToInt()
        repeat(patchCount) {
            val light = rng.nextBoolean()
            val alpha = (6 + 18 * k).roundToInt().coerceIn(4, 28)
            patchPaint.color = if (light) {
                Color.argb(alpha, 255, 250, 240)
            } else {
                Color.argb(alpha, 48, 36, 22)
            }
            val cx = rng.nextFloat() * w
            val cy = rng.nextFloat() * h
            val r = (0.04f + rng.nextFloat() * 0.09f) * minDim
            canvas.drawCircle(cx, cy, r, patchPaint)
        }

        // 3. Layered fine + medium grain stipples.
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val dotCount = (420 + k * 1400).roundToInt().coerceAtMost(1850)
        repeat(dotCount) {
            val light = rng.nextBoolean()
            val alpha = ((if (darkBg) 18 else 20) + rng.nextInt(44) * k).roundToInt().coerceIn(8, 86)
            paint.color = if (light) Color.argb(alpha, 255, 250, 240) else Color.argb(alpha, 26, 20, 14)
            val rx = rng.nextFloat() * w
            val ry = rng.nextFloat() * h
            val r = (0.7f + rng.nextFloat() * 2.1f) * (minDim / 760f).coerceAtLeast(0.75f)
            canvas.drawCircle(rx, ry, r, paint)
        }

        // 4. Delicate cotton fibers across the border stock.
        val fiberCount = (36 + k * 96).roundToInt()
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = max(1f, minDim * 0.0016f)
        repeat(fiberCount) {
            val light = rng.nextBoolean()
            val alpha = (14 + 42 * k).roundToInt().coerceIn(8, 64)
            paint.color = if (light) Color.argb(alpha, 255, 248, 232) else Color.argb(alpha, 44, 32, 20)
            val x1 = rng.nextFloat() * w
            val y1 = rng.nextFloat() * h
            val len = (0.016f + rng.nextFloat() * 0.036f) * minDim
            val angle = rng.nextFloat() * Math.PI.toFloat()
            canvas.drawLine(x1, y1, x1 + cos(angle) * len, y1 + sin(angle) * len, paint)
        }
        canvas.restore()
    }
}
