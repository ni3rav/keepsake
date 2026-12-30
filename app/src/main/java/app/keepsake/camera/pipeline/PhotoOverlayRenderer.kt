package app.keepsake.camera.pipeline

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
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
            ?: if (darkBg) Color.argb(145, 240, 228, 210) else Color.argb(95, 38, 30, 22)
    }

    private fun applyFrame(source: Bitmap, frame: FrameConfig, context: Context?): Bitmap {
        val w = source.width
        val h = source.height
        val minDim = minOf(w, h).toFloat()
        val rawBg = frame.color.argb.toInt()
        val bgAlpha = (frame.borderOpacity.coerceIn(0.25f, 1f) * 255f).roundToInt()
        val bgColor = Color.argb(bgAlpha, Color.red(rawBg), Color.green(rawBg), Color.blue(rawBg))
        val darkBg = isDarkColor(rawBg)
        val accentColor = resolveAccentColor(frame, darkBg)
        val thickness = frame.thickness.coerceIn(0.02f, 0.16f)
        val pad = (minDim * thickness).roundToInt()
        val lineW = max(1.5f, minDim * (0.0018f + frame.accentLineWidth.coerceIn(0f, 1f) * 0.007f))
        val chinMult = frame.bottomChinRatio.coerceIn(1.0f, 4.5f)
        val hasCaption = !frame.captionText.isNullOrBlank()

        fun prepareCanvas(outW: Int, outH: Int): Pair<Bitmap, Canvas> {
            val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            canvas.drawColor(bgColor)
            drawPaperTexture(canvas, outW, outH, frame.paperTexture, darkBg)
            return out to canvas
        }

        return when (frame.style) {
            FrameStyle.NONE -> source

            // 1. INSTANT: Polaroid-style print with deep bottom chin & recessed photo well shadow.
            FrameStyle.INSTANT -> {
                val sidePad = pad
                val topPad = pad
                val bottomPad = max(
                    (pad * chinMult + minDim * 0.05f).roundToInt(),
                    if (hasCaption) (minDim * 0.13f).roundToInt() else 0,
                )
                val (out, canvas) = prepareCanvas(w + sidePad * 2, h + topPad + bottomPad)
                val well = RectF(sidePad.toFloat(), topPad.toFloat(), (sidePad + w).toFloat(), (topPad + h).toFloat())

                // Subtle bottom outer print highlight edge
                val edgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (darkBg) Color.argb(40, 255, 255, 255) else Color.argb(36, 40, 30, 20)
                    style = Paint.Style.STROKE
                    strokeWidth = max(2f, minDim * 0.003f)
                }
                canvas.drawRect(RectF(1f, 1f, out.width - 1f, out.height - 1f), edgePaint)

                canvas.drawBitmap(source, sidePad.toFloat(), topPad.toFloat(), null)

                // Recessed inner well shadow (top & left edge gives unmistakable Polaroid depth)
                val shadowDepth = max(4f, minDim * 0.012f)
                val topShadow = Paint().apply {
                    shader = LinearGradient(
                        well.left, well.top, well.left, well.top + shadowDepth,
                        Color.argb(95, 0, 0, 0), Color.TRANSPARENT, Shader.TileMode.CLAMP,
                    )
                }
                val leftShadow = Paint().apply {
                    shader = LinearGradient(
                        well.left, well.top, well.left + shadowDepth, well.top,
                        Color.argb(65, 0, 0, 0), Color.TRANSPARENT, Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRect(RectF(well.left, well.top, well.right, well.top + shadowDepth), topShadow)
                canvas.drawRect(RectF(well.left, well.top, well.left + shadowDepth, well.bottom), leftShadow)

                if (frame.innerBorder && frame.accentLineWidth > 0.02f) {
                    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = accentColor
                        style = Paint.Style.STROKE
                        strokeWidth = lineW
                    }
                    canvas.drawRect(well, borderPaint)
                }
                drawCaptionIfPresent(canvas, frame, out.width.toFloat(), well.left, well.right, well.bottom, bottomPad.toFloat(), minDim, darkBg, context)
                out
            }

            // 2. FILM_BORDER: 35mm strip with sprocket perforations, rebate rails & stock markings.
            FrameStyle.FILM_BORDER -> {
                val railSpace = if (frame.sprocketHoles || frame.filmMarkings) {
                    max((minDim * 0.075f).roundToInt(), (pad * 0.9f).roundToInt())
                } else 0
                val sidePad = (pad * 0.55f).roundToInt() + railSpace
                val topPad = max((pad * 0.7f).roundToInt(), (minDim * 0.042f).roundToInt())
                val bottomPad = max(
                    topPad,
                    if (hasCaption) (minDim * 0.11f).roundToInt() else topPad,
                )
                val (out, canvas) = prepareCanvas(w + sidePad * 2, h + topPad + bottomPad)
                val photoRect = RectF(sidePad.toFloat(), topPad.toFloat(), (sidePad + w).toFloat(), (topPad + h).toFloat())

                canvas.drawBitmap(source, sidePad.toFloat(), topPad.toFloat(), null)

                // Subtle rebate divider rails
                val railColor = if (darkBg) Color.argb(60, 255, 240, 210) else Color.argb(55, 40, 30, 20)
                val railPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = railColor
                    style = Paint.Style.STROKE
                    strokeWidth = max(1.5f, minDim * 0.0022f)
                }
                canvas.drawLine(sidePad - minDim * 0.008f, topPad.toFloat(), sidePad - minDim * 0.008f, topPad + h.toFloat(), railPaint)
                canvas.drawLine(sidePad + w + minDim * 0.008f, topPad.toFloat(), sidePad + w + minDim * 0.008f, topPad + h.toFloat(), railPaint)

                if (frame.innerBorder && frame.accentLineWidth > 0.02f) {
                    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = accentColor
                        style = Paint.Style.STROKE
                        strokeWidth = lineW
                    }
                    canvas.drawRect(photoRect, borderPaint)
                }

                // Real 35mm sprocket perforations on both side rails
                if (frame.sprocketHoles) {
                    val holePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = if (darkBg) Color.argb(235, 245, 236, 222) else Color.argb(215, 32, 26, 20)
                    }
                    val holeInnerStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = if (darkBg) Color.argb(80, 0, 0, 0) else Color.argb(80, 255, 255, 255)
                        style = Paint.Style.STROKE
                        strokeWidth = max(1.2f, minDim * 0.002f)
                    }
                    val holeW = (railSpace * 0.50f).coerceAtLeast(minDim * 0.025f)
                    val holeH = holeW * 1.45f
                    val step = holeH * 1.72f
                    val leftX = (sidePad - minDim * 0.008f - holeW) / 2f
                    val rightX = sidePad + w + minDim * 0.008f + (sidePad - minDim * 0.008f - holeW) / 2f
                    var y = topPad + holeH * 0.3f
                    while (y + holeH <= topPad + h - holeH * 0.1f) {
                        val lr = RectF(leftX, y, leftX + holeW, y + holeH)
                        val rr = RectF(rightX, y, rightX + holeW, y + holeH)
                        val rad = holeW * 0.22f
                        canvas.drawRoundRect(lr, rad, rad, holePaint)
                        canvas.drawRoundRect(lr, rad, rad, holeInnerStroke)
                        canvas.drawRoundRect(rr, rad, rad, holePaint)
                        canvas.drawRoundRect(rr, rad, rad, holeInnerStroke)
                        y += step
                    }
                }

                // Authentic film rebate markings (edge text + frame number + arrow)
                if (frame.filmMarkings) {
                    val markPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.argb(215, 232, 168, 76)
                        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                        textSize = (topPad * 0.44f).coerceIn(10f, minDim * 0.028f)
                        letterSpacing = 0.16f
                    }
                    val markBaseline = topPad / 2f - (markPaint.fontMetrics.ascent + markPaint.fontMetrics.descent) / 2f
                    val edgeLabel = frame.filmEdgeText.trim().ifEmpty { "KEEPSAKE 400" }.uppercase(Locale.US)
                    val frameNum = frame.filmFrameNumber.trim().ifEmpty { "12A" }.uppercase(Locale.US)
                    canvas.drawText(edgeLabel, sidePad.toFloat(), markBaseline, markPaint)
                    val numW = markPaint.measureText("\u25B8 $frameNum")
                    canvas.drawText("\u25B8 $frameNum", sidePad + w - numW, markBaseline, markPaint)
                }

                drawCaptionIfPresent(canvas, frame, out.width.toFloat(), photoRect.left, photoRect.right, photoRect.bottom, bottomPad.toFloat(), minDim, darkBg, context)
                out
            }

            // 3. MATTE: Deep gallery museum mat with wide beveled inner chamfer & shadow.
            FrameStyle.MATTE -> {
                val widePad = (pad * 1.45f).roundToInt()
                val bottomPad = max(
                    (widePad * (chinMult * 0.48f).coerceAtLeast(1f)).roundToInt(),
                    if (hasCaption) (widePad * 1.35f).roundToInt() else widePad,
                )
                val (out, canvas) = prepareCanvas(w + widePad * 2, h + widePad + bottomPad)
                val bevelDepth = max(6f, minDim * 0.014f)
                val outerBevel = RectF(
                    widePad - bevelDepth,
                    widePad - bevelDepth,
                    widePad + w + bevelDepth,
                    widePad + h + bevelDepth,
                )
                // Crisp museum mat bevel (brighter top/left face, darker bottom/right face)
                val bevelHighlight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (darkBg) Color.argb(120, 235, 224, 204) else Color.argb(190, 255, 252, 245)
                    style = Paint.Style.FILL
                }
                val bevelShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (darkBg) Color.argb(150, 0, 0, 0) else Color.argb(95, 50, 38, 28)
                    style = Paint.Style.FILL
                }
                canvas.drawRect(outerBevel, bevelHighlight)
                val triPath = Path().apply {
                    moveTo(outerBevel.left, outerBevel.bottom)
                    lineTo(outerBevel.right, outerBevel.bottom)
                    lineTo(outerBevel.right, outerBevel.top)
                    lineTo(widePad + w.toFloat(), widePad.toFloat())
                    lineTo(widePad + w.toFloat(), widePad + h.toFloat())
                    lineTo(widePad.toFloat(), widePad + h.toFloat())
                    close()
                }
                canvas.drawPath(triPath, bevelShadow)

                canvas.drawBitmap(source, widePad.toFloat(), widePad.toFloat(), null)

                if (frame.innerBorder && frame.accentLineWidth > 0.02f) {
                    val accent = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = accentColor
                        style = Paint.Style.STROKE
                        strokeWidth = lineW
                    }
                    canvas.drawRect(outerBevel, accent)
                }

                // Subtle outer gallery frame shadow border
                val outerLine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (darkBg) Color.argb(55, 255, 255, 255) else Color.argb(55, 30, 22, 16)
                    style = Paint.Style.STROKE
                    strokeWidth = max(2f, minDim * 0.004f)
                }
                canvas.drawRect(RectF(outerLine.strokeWidth, outerLine.strokeWidth, out.width - outerLine.strokeWidth, out.height - outerLine.strokeWidth), outerLine)

                drawCaptionIfPresent(canvas, frame, out.width.toFloat(), widePad.toFloat(), (widePad + w).toFloat(), (widePad + h).toFloat(), bottomPad.toFloat(), minDim, darkBg, context)
                out
            }

            // 4. FINE_LINE: Minimal editorial print with bold outer rule + corner registration ticks.
            FrameStyle.FINE_LINE -> {
                val sidePad = (pad * 1.15f).roundToInt()
                val bottomPad = max(
                    (sidePad * (chinMult * 0.45f).coerceAtLeast(1.1f)).roundToInt(),
                    if (hasCaption) (sidePad * 1.6f).roundToInt() else sidePad,
                )
                val (out, canvas) = prepareCanvas(w + sidePad * 2, h + sidePad + bottomPad)
                canvas.drawBitmap(source, sidePad.toFloat(), sidePad.toFloat(), null)

                val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accentColor
                    style = Paint.Style.STROKE
                    strokeWidth = lineW * 1.25f
                }
                val outerMargin = max(6f, sidePad * 0.36f)
                val ruleRect = RectF(outerMargin, outerMargin, out.width - outerMargin, out.height - outerMargin)
                canvas.drawRect(ruleRect, rulePaint)

                // Editorial corner L-ticks around the photo itself
                if (frame.innerBorder) {
                    val tick = max(14f, minDim * 0.042f)
                    val gap = max(4f, sidePad * 0.14f)
                    val l = sidePad - gap
                    val t = sidePad - gap
                    val r = sidePad + w + gap
                    val b = sidePad + h + gap
                    canvas.drawLine(l, t, l + tick, t, rulePaint)
                    canvas.drawLine(l, t, l, t + tick, rulePaint)
                    canvas.drawLine(r, t, r - tick, t, rulePaint)
                    canvas.drawLine(r, t, r, t + tick, rulePaint)
                    canvas.drawLine(l, b, l + tick, b, rulePaint)
                    canvas.drawLine(l, b, l, b - tick, rulePaint)
                    canvas.drawLine(r, b, r - tick, b, rulePaint)
                    canvas.drawLine(r, b, r, b - tick, rulePaint)
                }

                drawCaptionIfPresent(canvas, frame, out.width.toFloat(), sidePad.toFloat(), (sidePad + w).toFloat(), (sidePad + h).toFloat(), bottomPad.toFloat(), minDim, darkBg, context)
                out
            }

            // 5. ROUNDED: Sculpted vintage slide mount with adjustable corner radius & double ring.
            FrameStyle.ROUNDED -> {
                val bottomPad = max(
                    (pad * (chinMult * 0.45f).coerceAtLeast(1f)).roundToInt(),
                    if (hasCaption) (pad * 1.75f).roundToInt() else pad,
                )
                val (out, canvas) = prepareCanvas(w + pad * 2, h + pad + bottomPad)
                val radius = minDim * frame.cornerRadius.coerceIn(0.015f, 0.14f)
                val rect = RectF(pad.toFloat(), pad.toFloat(), (pad + w).toFloat(), (pad + h).toFloat())
                val path = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }

                // Soft offset shadow under rounded photo window
                val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(if (darkBg) 120 else 55, 0, 0, 0)
                }
                val shadowRect = RectF(rect.left + minDim * 0.005f, rect.top + minDim * 0.008f, rect.right + minDim * 0.005f, rect.bottom + minDim * 0.008f)
                canvas.drawRoundRect(shadowRect, radius, radius, shadowPaint)

                canvas.save()
                canvas.clipPath(path)
                canvas.drawBitmap(source, pad.toFloat(), pad.toFloat(), null)
                canvas.restore()

                if (frame.innerBorder && frame.accentLineWidth > 0.02f) {
                    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = accentColor
                        style = Paint.Style.STROKE
                        strokeWidth = lineW * 1.35f
                    }
                    canvas.drawRoundRect(rect, radius, radius, strokePaint)

                    // Second outer halo ring
                    val inset = max(6f, pad * 0.35f)
                    val outerRing = RectF(rect.left - inset, rect.top - inset, rect.right + inset, rect.bottom + inset)
                    strokePaint.strokeWidth = max(1f, lineW * 0.55f)
                    canvas.drawRoundRect(outerRing, radius + inset * 0.8f, radius + inset * 0.8f, strokePaint)
                }

                drawCaptionIfPresent(canvas, frame, out.width.toFloat(), rect.left, rect.right, rect.bottom, bottomPad.toFloat(), minDim, darkBg, context)
                out
            }
        }
    }

    private fun drawPaperTexture(canvas: Canvas, w: Int, h: Int, amount: Float, darkBg: Boolean) {
        val k = amount.coerceIn(0f, 1f)
        if (k < 0.03f) return
        val rng = Random(42)
        val dotCount = (180 + k * 650).roundToInt().coerceAtMost(900)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val minDim = minOf(w, h).toFloat()
        repeat(dotCount) {
            val light = rng.nextBoolean()
            val alpha = ((if (darkBg) 12 else 14) + rng.nextInt(18) * k).roundToInt().coerceIn(4, 48)
            paint.color = if (light) Color.argb(alpha, 255, 250, 240) else Color.argb(alpha, 28, 22, 16)
            val rx = rng.nextFloat() * w
            val ry = rng.nextFloat() * h
            val r = (0.7f + rng.nextFloat() * 1.6f) * (minDim / 900f).coerceAtLeast(0.7f)
            canvas.drawCircle(rx, ry, r, paint)
        }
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
            ?: if (darkBg) Color.argb(232, 244, 234, 218) else Color.argb(220, 48, 36, 26)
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
                .coerceAtMost(bottomSpace * 0.54f)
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
