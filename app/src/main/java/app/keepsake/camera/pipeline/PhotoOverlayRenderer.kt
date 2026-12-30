package app.keepsake.camera.pipeline

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import app.keepsake.camera.fonts.FontManager
import app.keepsake.camera.fonts.FontRef
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Renders resolution-independent editable frames, film markings, paper texture, captions, and
 * customizable vintage date stamps using built-in, imported, or Google Fonts.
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
        return if (frame.style != FrameStyle.NONE) {
            applyFrame(withStamp, frame, context).also {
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

    private fun resolveAccentColor(frame: FrameConfig, darkBg: Boolean): Int {
        return frame.accentLineColor.argb?.toInt()
            ?: if (darkBg) Color.argb(185, 240, 228, 210) else Color.argb(150, 38, 30, 22)
    }

    private fun makeAccentPaint(color: Int, strokeWidth: Float, style: AccentLineStyle): Paint {
        return Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth
            if (style == AccentLineStyle.DASHED) {
                pathEffect = DashPathEffect(floatArrayOf(strokeWidth * 4.2f, strokeWidth * 2.8f), 0f)
            }
        }
    }

    private fun drawStyledRoundRect(
        canvas: Canvas,
        rect: RectF,
        radius: Float,
        color: Int,
        strokeWidth: Float,
        lineStyle: AccentLineStyle,
        doubleGap: Float,
    ) {
        val paint = makeAccentPaint(color, strokeWidth, lineStyle)
        canvas.drawRoundRect(rect, radius, radius, paint)
        if (lineStyle == AccentLineStyle.DOUBLE) {
            val outer = RectF(
                rect.left - doubleGap,
                rect.top - doubleGap,
                rect.right + doubleGap,
                rect.bottom + doubleGap,
            )
            paint.strokeWidth = max(1f, strokeWidth * 0.55f)
            canvas.drawRoundRect(outer, radius + doubleGap * 0.6f, radius + doubleGap * 0.6f, paint)
        }
    }

    private fun drawInnerWellShadow(
        canvas: Canvas,
        photoRect: RectF,
        innerRadius: Float,
        shadowDepth: Float,
        strength: Float,
    ) {
        val k = strength.coerceIn(0f, 1f)
        if (k < 0.02f || shadowDepth <= 0.5f) return
        val topAlpha = (140f * k).roundToInt().coerceIn(0, 200)
        val sideAlpha = (95f * k).roundToInt().coerceIn(0, 150)

        val clipPath = Path().apply { addRoundRect(photoRect, innerRadius, innerRadius, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(clipPath)

        val topPaint = Paint().apply {
            shader = LinearGradient(
                photoRect.left, photoRect.top, photoRect.left, photoRect.top + shadowDepth,
                Color.argb(topAlpha, 0, 0, 0), Color.TRANSPARENT, Shader.TileMode.CLAMP,
            )
        }
        val leftPaint = Paint().apply {
            shader = LinearGradient(
                photoRect.left, photoRect.top, photoRect.left + shadowDepth, photoRect.top,
                Color.argb(sideAlpha, 0, 0, 0), Color.TRANSPARENT, Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(RectF(photoRect.left, photoRect.top, photoRect.right, photoRect.top + shadowDepth), topPaint)
        canvas.drawRect(RectF(photoRect.left, photoRect.top, photoRect.left + shadowDepth, photoRect.bottom), leftPaint)
        canvas.restore()
    }

    private fun applyFrame(source: Bitmap, frame: FrameConfig, context: Context?): Bitmap {
        val w = source.width.toFloat()
        val h = source.height.toFloat()
        val minDim = minOf(w, h)
        val geo = FrameLayoutMath.compute(w, h, frame)
        val outW = geo.totalWidth.roundToInt().coerceAtLeast(1)
        val outH = geo.totalHeight.roundToInt().coerceAtLeast(1)

        // Blend semi-transparent frames over warm dark table color (matches live preview 1:1).
        val rawBg = frame.color.argb.toInt()
        val bgColor = FrameLayoutMath.compositeOverBackdrop(rawBg, frame.borderOpacity)
        val darkBg = isDarkColor(bgColor)
        val accentColor = resolveAccentColor(frame, darkBg)
        val strokeW = geo.strokeWidth
        val doubleGap = max(strokeW * 2.1f, minDim * 0.008f)

        val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val outerRect = RectF(0f, 0f, outW.toFloat(), outH.toFloat())
        canvas.drawColor(FrameLayoutMath.TABLE_BACKDROP_ARGB)

        val frameBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor }
        canvas.drawRoundRect(outerRect, geo.outerRadius, geo.outerRadius, frameBgPaint)
        drawPaperTexture(canvas, outW, outH, frame.paperTexture, darkBg, geo.outerRadius)

        val photoRect = RectF(geo.photoLeft, geo.photoTop, geo.photoRight, geo.photoBottom)
        val photoClip = Path().apply {
            addRoundRect(photoRect, geo.innerRadius, geo.innerRadius, Path.Direction.CW)
        }

        // Style-specific background chrome BEHIND photo window.
        when (frame.style) {
            FrameStyle.INSTANT -> {
                val edgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (darkBg) Color.argb(46, 255, 255, 255) else Color.argb(42, 40, 30, 20)
                    style = Paint.Style.STROKE
                    strokeWidth = max(2f, minDim * 0.003f)
                }
                canvas.drawRoundRect(RectF(1f, 1f, outW - 1f, outH - 1f), geo.outerRadius, geo.outerRadius, edgePaint)
            }

            FrameStyle.MATTE -> {
                val bevel = geo.bevelDepth
                val outerBevel = RectF(
                    photoRect.left - bevel,
                    photoRect.top - bevel,
                    photoRect.right + bevel,
                    photoRect.bottom + bevel,
                )
                val bevelRad = geo.innerRadius + bevel * 0.45f
                val bevelHighlight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (darkBg) Color.argb(135, 235, 224, 204) else Color.argb(215, 255, 252, 245)
                }
                val bevelShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (darkBg) Color.argb(165, 0, 0, 0) else Color.argb(115, 48, 36, 26)
                }
                canvas.drawRoundRect(outerBevel, bevelRad, bevelRad, bevelHighlight)
                val triPath = Path().apply {
                    moveTo(outerBevel.left, outerBevel.bottom)
                    lineTo(outerBevel.right, outerBevel.bottom)
                    lineTo(outerBevel.right, outerBevel.top)
                    lineTo(photoRect.right, photoRect.top)
                    lineTo(photoRect.right, photoRect.bottom)
                    lineTo(photoRect.left, photoRect.bottom)
                    close()
                }
                canvas.drawPath(triPath, bevelShadow)
                if (frame.innerBorder && frame.accentLineWidth > 0.02f) {
                    drawStyledRoundRect(canvas, outerBevel, bevelRad, accentColor, strokeW, frame.accentLineStyle, doubleGap)
                }
                val outerRim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (darkBg) Color.argb(55, 255, 255, 255) else Color.argb(55, 30, 22, 16)
                    style = Paint.Style.STROKE
                    strokeWidth = max(2f, minDim * 0.0035f)
                }
                canvas.drawRoundRect(RectF(1f, 1f, outW - 1f, outH - 1f), geo.outerRadius, geo.outerRadius, outerRim)
            }

            FrameStyle.ROUNDED -> {
                if (frame.innerShadow > 0.02f) {
                    val dropPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.argb(((if (darkBg) 135 else 68) * frame.innerShadow.coerceIn(0f, 1f)).roundToInt(), 0, 0, 0)
                    }
                    val dropOff = max(2f, minDim * 0.009f)
                    val dropRect = RectF(
                        photoRect.left + dropOff * 0.6f,
                        photoRect.top + dropOff,
                        photoRect.right + dropOff * 0.6f,
                        photoRect.bottom + dropOff,
                    )
                    canvas.drawRoundRect(dropRect, geo.innerRadius, geo.innerRadius, dropPaint)
                }
            }

            FrameStyle.FILM_BORDER -> {
                val railColor = if (darkBg) Color.argb(72, 255, 240, 210) else Color.argb(65, 40, 30, 20)
                val railPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = railColor
                    style = Paint.Style.STROKE
                    strokeWidth = max(1.5f, minDim * 0.0024f)
                }
                canvas.drawLine(photoRect.left - geo.railOffset, photoRect.top, photoRect.left - geo.railOffset, photoRect.bottom, railPaint)
                canvas.drawLine(photoRect.right + geo.railOffset, photoRect.top, photoRect.right + geo.railOffset, photoRect.bottom, railPaint)

                if (frame.sprocketHoles) {
                    val holePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = if (darkBg) Color.argb(235, 245, 236, 222) else Color.argb(215, 26, 20, 16)
                    }
                    val holeStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = if (darkBg) Color.argb(90, 0, 0, 0) else Color.argb(80, 255, 255, 255)
                        style = Paint.Style.STROKE
                        strokeWidth = max(1f, minDim * 0.002f)
                    }
                    val railW = max(1f, photoRect.left - geo.railOffset)
                    val leftX = (railW - geo.holeWidth) / 2f
                    val rightX = photoRect.right + geo.railOffset + (railW - geo.holeWidth) / 2f
                    var y = photoRect.top + geo.holeHeight * 0.28f
                    val holeRad = geo.holeWidth * 0.22f
                    while (y + geo.holeHeight <= photoRect.bottom - geo.holeHeight * 0.08f) {
                        val lr = RectF(leftX, y, leftX + geo.holeWidth, y + geo.holeHeight)
                        val rr = RectF(rightX, y, rightX + geo.holeWidth, y + geo.holeHeight)
                        canvas.drawRoundRect(lr, holeRad, holeRad, holePaint)
                        canvas.drawRoundRect(lr, holeRad, holeRad, holeStroke)
                        canvas.drawRoundRect(rr, holeRad, holeRad, holePaint)
                        canvas.drawRoundRect(rr, holeRad, holeRad, holeStroke)
                        y += geo.holeStep
                    }
                }
            }

            FrameStyle.FINE_LINE, FrameStyle.NONE -> Unit
        }

        // Draw photo cleanly clipped to innerRadius (works across EVERY frame style!).
        canvas.save()
        canvas.clipPath(photoClip)
        canvas.drawBitmap(source, geo.photoLeft, geo.photoTop, null)
        canvas.restore()

        // Inner recessed well shadow (works across every style, dialed by innerShadow!).
        drawInnerWellShadow(canvas, photoRect, geo.innerRadius, geo.shadowDepth, frame.innerShadow)

        // Style-specific foreground accent overlays.
        when (frame.style) {
            FrameStyle.INSTANT, FrameStyle.FILM_BORDER -> {
                if (frame.innerBorder && frame.accentLineWidth > 0.02f) {
                    drawStyledRoundRect(canvas, photoRect, geo.innerRadius, accentColor, strokeW, frame.accentLineStyle, doubleGap)
                }
            }

            FrameStyle.FINE_LINE -> {
                if (frame.accentLineWidth > 0.02f) {
                    val m = geo.outerRuleMargin
                    val ruleRect = RectF(m, m, outW - m, outH - m)
                    drawStyledRoundRect(canvas, ruleRect, geo.outerRadius * 0.6f, accentColor, strokeW * 1.15f, frame.accentLineStyle, doubleGap)
                }
                if (frame.innerBorder) {
                    val tickPaint = makeAccentPaint(accentColor, max(1.2f, strokeW * 1.15f), AccentLineStyle.SOLID)
                    val tick = max(12f, minDim * 0.044f)
                    val gap = max(4f, minOf(geo.sidePad, geo.topPad) * 0.14f)
                    val l = photoRect.left - gap
                    val t = photoRect.top - gap
                    val r = photoRect.right + gap
                    val b = photoRect.bottom + gap
                    canvas.drawLine(l, t, l + tick, t, tickPaint)
                    canvas.drawLine(l, t, l, t + tick, tickPaint)
                    canvas.drawLine(r, t, r - tick, t, tickPaint)
                    canvas.drawLine(r, t, r, t + tick, tickPaint)
                    canvas.drawLine(l, b, l + tick, b, tickPaint)
                    canvas.drawLine(l, b, l, b - tick, tickPaint)
                    canvas.drawLine(r, b, r - tick, b, tickPaint)
                    canvas.drawLine(r, b, r, b - tick, tickPaint)
                }
            }

            FrameStyle.ROUNDED -> {
                if (frame.innerBorder && frame.accentLineWidth > 0.02f) {
                    drawStyledRoundRect(canvas, photoRect, geo.innerRadius, accentColor, strokeW * 1.25f, frame.accentLineStyle, doubleGap)
                }
            }

            FrameStyle.MATTE, FrameStyle.NONE -> Unit
        }

        // Contrast-aware film rebate text & frame number in top border strip.
        if (frame.style == FrameStyle.FILM_BORDER && frame.filmMarkings) {
            val markColor = if (darkBg) Color.argb(228, 232, 168, 76) else Color.argb(220, 62, 42, 24)
            val markPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = markColor
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                textSize = (geo.topPad * 0.42f).coerceIn(10f, minDim * 0.028f)
                letterSpacing = 0.14f
            }
            val baseline = geo.topPad / 2f - (markPaint.fontMetrics.ascent + markPaint.fontMetrics.descent) / 2f
            val edgeLabel = frame.filmEdgeText.trim().ifEmpty { "KEEPSAKE 400" }.uppercase(Locale.US)
            val frameNum = frame.filmFrameNumber.trim().ifEmpty { "12A" }.uppercase(Locale.US)
            canvas.drawText(edgeLabel, geo.photoLeft, baseline, markPaint)
            val numStr = "\u25B8 $frameNum"
            canvas.drawText(numStr, geo.photoRight - markPaint.measureText(numStr), baseline, markPaint)
        }

        drawCaptionIfPresent(
            canvas = canvas,
            frame = frame,
            totalWidth = outW.toFloat(),
            photoLeft = photoRect.left,
            photoRight = photoRect.right,
            photoBottomY = photoRect.bottom,
            bottomSpace = geo.bottomPad,
            minDim = minDim,
            darkBg = darkBg,
            context = context,
        )
        return out
    }

    /** Tactile archival cotton-rag texture with layered speckles and subtle paper fibers. */
    private fun drawPaperTexture(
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
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val clip = Path().apply { addRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), outerRadius, outerRadius, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(clip)

        // Organic grain stipples
        val dotCount = (280 + k * 900).roundToInt().coerceAtMost(1200)
        repeat(dotCount) {
            val light = rng.nextBoolean()
            val alpha = ((if (darkBg) 14 else 16) + rng.nextInt(36) * k).roundToInt().coerceIn(6, 72)
            paint.color = if (light) Color.argb(alpha, 255, 250, 240) else Color.argb(alpha, 24, 18, 12)
            paint.style = Paint.Style.FILL
            val rx = rng.nextFloat() * w
            val ry = rng.nextFloat() * h
            val r = (0.8f + rng.nextFloat() * 1.9f) * (minDim / 780f).coerceAtLeast(0.75f)
            canvas.drawCircle(rx, ry, r, paint)
        }

        // Delicate cotton fibers
        val fiberCount = (24 + k * 70).roundToInt()
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = max(1f, minDim * 0.0014f)
        repeat(fiberCount) {
            val light = rng.nextBoolean()
            val alpha = (10 + 34 * k).roundToInt().coerceIn(6, 52)
            paint.color = if (light) Color.argb(alpha, 255, 248, 232) else Color.argb(alpha, 42, 32, 22)
            val x1 = rng.nextFloat() * w
            val y1 = rng.nextFloat() * h
            val len = (0.015f + rng.nextFloat() * 0.032f) * minDim
            val angle = rng.nextFloat() * Math.PI.toFloat()
            val x2 = x1 + kotlin.math.cos(angle) * len
            val y2 = y1 + kotlin.math.sin(angle) * len
            canvas.drawLine(x1, y1, x2, y2, paint)
        }
        canvas.restore()
    }

    private fun drawCaptionIfPresent(
        canvas: Canvas,
        frame: FrameConfig,
        totalWidth: Float,
        photoLeft: Float,
        photoRight: Float,
        photoBottomY: Float,
        bottomSpace: Float,
        minDim: Float,
        darkBg: Boolean,
        context: Context?,
    ) {
        val text = frame.captionText?.trim().takeUnless { it.isNullOrEmpty() } ?: return
        val captionArgb = frame.captionColor.argb?.toInt()
            ?: if (darkBg) Color.argb(236, 244, 234, 218) else Color.argb(226, 42, 31, 22)
        val tf = resolveTypeface(
            context = context,
            font = frame.captionFont,
            bold = false,
            italic = frame.captionFont.id == FontRef.SERIF_ITALIC.id,
        )
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = captionArgb
            typeface = tf
            textSize = (minDim * 0.044f * frame.captionSize.coerceIn(0.6f, 1.8f))
                .coerceAtMost(bottomSpace * 0.56f)
            textAlign = when (frame.captionAlign) {
                TextAlignOption.LEFT -> Paint.Align.LEFT
                TextAlignOption.CENTER -> Paint.Align.CENTER
                TextAlignOption.RIGHT -> Paint.Align.RIGHT
            }
        }
        val x = when (frame.captionAlign) {
            TextAlignOption.LEFT -> photoLeft
            TextAlignOption.CENTER -> totalWidth / 2f
            TextAlignOption.RIGHT -> photoRight
        }
        val fm = paint.fontMetrics
        val baseline = photoBottomY + bottomSpace / 2f - (fm.ascent + fm.descent) / 2f
        canvas.drawText(text, x, baseline, paint)
    }
}
