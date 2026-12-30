package app.keepsake.camera.pipeline

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Renders resolution-independent editable frames, captions, and vintage date stamps on top of a
 * shader-processed photo bitmap so exported images match the live viewfinder overlay.
 */
object PhotoOverlayRenderer {

    fun formatDateStamp(
        takenAtMs: Long,
        style: DateStampStyle,
        customDateText: String? = null,
    ): String {
        if (!customDateText.isNullOrBlank()) return customDateText.trim()
        val pattern = when (style) {
            DateStampStyle.QUARTZ_DATE -> "''yy  MM  dd"
            DateStampStyle.CAMCORDER -> "MMM dd yyyy  HH:mm"
        }
        return SimpleDateFormat(pattern, Locale.US).format(Date(takenAtMs)).uppercase(Locale.US)
    }

    fun applyOverlays(
        source: Bitmap,
        frame: FrameConfig,
        dateStamp: DateStampConfig,
        takenAtMs: Long,
    ): Bitmap {
        val withStamp = if (dateStamp.enabled) {
            drawDateStamp(source, dateStamp, takenAtMs)
        } else {
            source
        }
        return if (frame.style != FrameStyle.NONE) {
            applyFrame(withStamp, frame).also {
                if (withStamp !== source && withStamp !== it) withStamp.recycle()
            }
        } else {
            withStamp
        }
    }

    private fun drawDateStamp(
        source: Bitmap,
        config: DateStampConfig,
        takenAtMs: Long,
    ): Bitmap {
        val mutable = source.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(mutable)
        val text = formatDateStamp(takenAtMs, config.style, config.customDateText)
        val minDim = max(1, minOf(mutable.width, mutable.height)).toFloat()
        val textSize = when (config.style) {
            DateStampStyle.QUARTZ_DATE -> minDim * 0.042f
            DateStampStyle.CAMCORDER -> minDim * 0.036f
        }
        val margin = minDim * 0.045f

        val baseColor = config.color.argb.toInt()
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.textSize = textSize
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            color = Color.argb(145, Color.red(baseColor), Color.green(baseColor), Color.blue(baseColor))
            letterSpacing = if (config.style == DateStampStyle.QUARTZ_DATE) 0.14f else 0.06f
            setShadowLayer(textSize * 0.36f, 0f, 0f, baseColor)
        }
        val textPaint = Paint(glowPaint).apply {
            color = baseColor
            setShadowLayer(textSize * 0.12f, 0f, 0f, Color.argb(180, 0, 0, 0))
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
            canvas.drawText(playText, margin, playY, glowPaint)
            canvas.drawText(playText, margin, playY, textPaint)
        }

        canvas.drawText(text, x, y, glowPaint)
        canvas.drawText(text, x, y, textPaint)
        return mutable
    }

    private fun isDarkColor(argb: Int): Boolean {
        val lum = 0.299 * Color.red(argb) + 0.587 * Color.green(argb) + 0.114 * Color.blue(argb)
        return lum < 128.0
    }

    private fun applyFrame(source: Bitmap, frame: FrameConfig): Bitmap {
        val w = source.width
        val h = source.height
        val minDim = minOf(w, h).toFloat()
        val bgColor = frame.color.argb.toInt()
        val darkBg = isDarkColor(bgColor)
        val hairlineColor = if (darkBg) Color.argb(95, 240, 228, 210) else Color.argb(46, 30, 24, 18)
        val thickness = frame.thickness.coerceIn(0.02f, 0.14f)
        val pad = (minDim * thickness).roundToInt()

        return when (frame.style) {
            FrameStyle.NONE -> source

            FrameStyle.INSTANT -> {
                val sidePad = pad
                val topPad = pad
                val bottomPad = (minDim * (thickness * 2.8f + 0.08f)).roundToInt()
                val out = Bitmap.createBitmap(w + sidePad * 2, h + topPad + bottomPad, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(out)
                canvas.drawColor(bgColor)
                canvas.drawBitmap(source, sidePad.toFloat(), topPad.toFloat(), null)
                if (frame.innerBorder) {
                    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = hairlineColor
                        style = Paint.Style.STROKE
                        strokeWidth = max(2f, minDim * 0.003f)
                    }
                    canvas.drawRect(
                        RectF(sidePad.toFloat(), topPad.toFloat(), (sidePad + w).toFloat(), (topPad + h).toFloat()),
                        borderPaint,
                    )
                }
                drawCaptionIfPresent(canvas, frame.captionText, out.width.toFloat(), topPad + h.toFloat(), bottomPad.toFloat(), minDim, darkBg)
                out
            }

            FrameStyle.FILM_BORDER -> {
                val sprocketSpace = if (frame.sprocketHoles) (minDim * 0.055f).roundToInt() else 0
                val sidePad = pad + sprocketSpace
                val topPad = pad
                val bottomPad = if (!frame.captionText.isNullOrBlank()) (pad * 1.9f).roundToInt() else pad
                val out = Bitmap.createBitmap(w + sidePad * 2, h + topPad + bottomPad, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(out)
                canvas.drawColor(bgColor)
                canvas.drawBitmap(source, sidePad.toFloat(), topPad.toFloat(), null)

                if (frame.innerBorder) {
                    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = hairlineColor
                        style = Paint.Style.STROKE
                        strokeWidth = max(2f, minDim * 0.0028f)
                    }
                    canvas.drawRect(
                        RectF(sidePad.toFloat(), topPad.toFloat(), (sidePad + w).toFloat(), (topPad + h).toFloat()),
                        borderPaint,
                    )
                }
                if (frame.sprocketHoles) {
                    val holePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = if (darkBg) Color.argb(190, 238, 228, 210) else Color.argb(170, 34, 28, 22)
                    }
                    val holeW = minDim * 0.028f
                    val holeH = minDim * 0.042f
                    val step = holeH * 1.75f
                    val leftX = (sidePad - holeW) / 2f
                    val rightX = sidePad + w + (sidePad - holeW) / 2f
                    var y = topPad + holeH * 0.35f
                    while (y + holeH < topPad + h) {
                        canvas.drawRoundRect(RectF(leftX, y, leftX + holeW, y + holeH), holeW * 0.25f, holeW * 0.25f, holePaint)
                        canvas.drawRoundRect(RectF(rightX, y, rightX + holeW, y + holeH), holeW * 0.25f, holeW * 0.25f, holePaint)
                        y += step
                    }
                }
                drawCaptionIfPresent(canvas, frame.captionText, out.width.toFloat(), topPad + h.toFloat(), bottomPad.toFloat(), minDim, darkBg)
                out
            }

            FrameStyle.MATTE -> {
                val bottomPad = if (!frame.captionText.isNullOrBlank()) (pad * 1.7f).roundToInt() else pad
                val out = Bitmap.createBitmap(w + pad * 2, h + pad + bottomPad, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(out)
                canvas.drawColor(bgColor)
                canvas.drawBitmap(source, pad.toFloat(), pad.toFloat(), null)
                if (frame.innerBorder) {
                    val bevelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = hairlineColor
                        style = Paint.Style.STROKE
                        strokeWidth = max(2f, minDim * 0.004f)
                    }
                    val inset = max(3f, minDim * 0.005f)
                    canvas.drawRect(
                        RectF(pad - inset, pad - inset, pad + w + inset, pad + h + inset),
                        bevelPaint,
                    )
                }
                drawCaptionIfPresent(canvas, frame.captionText, out.width.toFloat(), pad + h.toFloat(), bottomPad.toFloat(), minDim, darkBg)
                out
            }

            FrameStyle.FINE_LINE -> {
                val bottomPad = if (!frame.captionText.isNullOrBlank()) (pad * 2.0f).roundToInt() else pad
                val out = Bitmap.createBitmap(w + pad * 2, h + pad + bottomPad, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(out)
                canvas.drawColor(bgColor)
                canvas.drawBitmap(source, pad.toFloat(), pad.toFloat(), null)
                val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = hairlineColor
                    style = Paint.Style.STROKE
                    strokeWidth = max(2f, minDim * 0.0025f)
                }
                val outerMargin = max(4f, pad * 0.45f)
                canvas.drawRect(
                    RectF(outerMargin, outerMargin, out.width - outerMargin, out.height - outerMargin),
                    linePaint,
                )
                drawCaptionIfPresent(canvas, frame.captionText, out.width.toFloat(), pad + h.toFloat(), bottomPad.toFloat(), minDim, darkBg)
                out
            }

            FrameStyle.ROUNDED -> {
                val bottomPad = if (!frame.captionText.isNullOrBlank()) (pad * 1.9f).roundToInt() else pad
                val out = Bitmap.createBitmap(w + pad * 2, h + pad + bottomPad, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(out)
                canvas.drawColor(bgColor)
                val radius = minDim * 0.045f
                val rect = RectF(pad.toFloat(), pad.toFloat(), (pad + w).toFloat(), (pad + h).toFloat())
                val path = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }
                canvas.save()
                canvas.clipPath(path)
                canvas.drawBitmap(source, pad.toFloat(), pad.toFloat(), null)
                canvas.restore()
                if (frame.innerBorder) {
                    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = hairlineColor
                        style = Paint.Style.STROKE
                        strokeWidth = max(2f, minDim * 0.003f)
                    }
                    canvas.drawRoundRect(rect, radius, radius, strokePaint)
                }
                drawCaptionIfPresent(canvas, frame.captionText, out.width.toFloat(), pad + h.toFloat(), bottomPad.toFloat(), minDim, darkBg)
                out
            }
        }
    }

    private fun drawCaptionIfPresent(
        canvas: Canvas,
        caption: String?,
        totalWidth: Float,
        photoBottomY: Float,
        bottomSpace: Float,
        minDim: Float,
        darkBg: Boolean,
    ) {
        val text = caption?.trim().takeUnless { it.isNullOrEmpty() } ?: return
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (darkBg) Color.argb(225, 244, 234, 218) else Color.argb(215, 48, 36, 26)
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
            textSize = (minDim * 0.042f).coerceAtMost(bottomSpace * 0.50f)
            textAlign = Paint.Align.CENTER
        }
        val fm = paint.fontMetrics
        val baseline = photoBottomY + bottomSpace / 2f - (fm.ascent + fm.descent) / 2f
        canvas.drawText(text, totalWidth / 2f, baseline, paint)
    }
}
