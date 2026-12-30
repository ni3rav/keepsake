package app.keepsake.camera.pipeline

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Renders resolution-independent frames and vintage date stamps on top of a shader-processed
 * photo bitmap so exported images match the live viewfinder overlay.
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
        frameStyle: FrameStyle,
        dateStamp: DateStampConfig,
        takenAtMs: Long,
    ): Bitmap {
        val withStamp = if (dateStamp.enabled) {
            drawDateStamp(source, dateStamp, takenAtMs)
        } else {
            source
        }
        return if (frameStyle != FrameStyle.NONE) {
            applyFrame(withStamp, frameStyle).also {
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
            color = Color.argb(140, Color.red(baseColor), Color.green(baseColor), Color.blue(baseColor))
            letterSpacing = if (config.style == DateStampStyle.QUARTZ_DATE) 0.14f else 0.06f
            setShadowLayer(textSize * 0.35f, 0f, 0f, baseColor)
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

    private fun applyFrame(source: Bitmap, style: FrameStyle): Bitmap {
        val w = source.width
        val h = source.height
        val minDim = minOf(w, h).toFloat()

        return when (style) {
            FrameStyle.NONE -> source
            FrameStyle.INSTANT_WHITE -> {
                val sidePad = (minDim * 0.055f).roundToInt()
                val topPad = (minDim * 0.055f).roundToInt()
                val bottomPad = (minDim * 0.20f).roundToInt()
                val out = Bitmap.createBitmap(
                    w + sidePad * 2,
                    h + topPad + bottomPad,
                    Bitmap.Config.ARGB_8888,
                )
                val canvas = Canvas(out)
                canvas.drawColor(Color.rgb(248, 245, 238))
                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(28, 30, 24, 18)
                    this.style = Paint.Style.STROKE
                    strokeWidth = max(2f, minDim * 0.003f)
                }
                canvas.drawBitmap(source, sidePad.toFloat(), topPad.toFloat(), null)
                canvas.drawRect(
                    RectF(
                        sidePad.toFloat(),
                        topPad.toFloat(),
                        (sidePad + w).toFloat(),
                        (topPad + h).toFloat(),
                    ),
                    borderPaint,
                )
                out
            }

            FrameStyle.FILM_BORDER -> {
                val pad = (minDim * 0.045f).roundToInt()
                val out = Bitmap.createBitmap(w + pad * 2, h + pad * 2, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(out)
                canvas.drawColor(Color.rgb(20, 18, 16))
                val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(90, 235, 224, 204)
                    this.style = Paint.Style.STROKE
                    strokeWidth = max(2f, minDim * 0.0025f)
                }
                canvas.drawBitmap(source, pad.toFloat(), pad.toFloat(), null)
                canvas.drawRect(
                    RectF(pad.toFloat(), pad.toFloat(), (pad + w).toFloat(), (pad + h).toFloat()),
                    innerPaint,
                )
                out
            }

            FrameStyle.DARK_MATTE -> {
                val pad = (minDim * 0.065f).roundToInt()
                val out = Bitmap.createBitmap(w + pad * 2, h + pad * 2, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(out)
                canvas.drawColor(Color.rgb(28, 25, 22))
                canvas.drawBitmap(source, pad.toFloat(), pad.toFloat(), null)
                out
            }
        }
    }
}
