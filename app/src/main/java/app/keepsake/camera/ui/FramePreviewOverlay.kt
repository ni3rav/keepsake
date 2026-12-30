package app.keepsake.camera.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.keepsake.camera.fonts.FontManager
import app.keepsake.camera.fonts.FontRef
import app.keepsake.camera.pipeline.FrameConfig
import app.keepsake.camera.pipeline.FrameStyle
import app.keepsake.camera.pipeline.TextAlignOption
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Renders the live viewfinder frame identically to [app.keepsake.camera.pipeline.PhotoOverlayRenderer]:
 * Polaroid chin & recessed well shadow, 35mm sprocket holes & edge markings, museum matte bevel,
 * editorial outer rule & corner registration ticks, rounded double-ring mount, paper texture,
 * and custom-font captions.
 */
@Composable
fun FramedViewfinderContainer(
    frame: FrameConfig,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val context = LocalContext.current
    if (frame.style == FrameStyle.NONE) {
        Box(modifier = modifier.clip(RoundedCornerShape(14.dp)), content = content)
        return
    }

    val rawColor = Color(frame.color.argb)
    val bgColor = rawColor.copy(alpha = frame.borderOpacity.coerceIn(0.25f, 1f))
    val darkBg = rawColor.luminance() < 0.45f
    val accentColor = frame.accentLineColor.argb?.let { Color(it) }
        ?: if (darkBg) Color(0x95F0E4D2) else Color(0x66261E16)
    val lineStrokeDp = (0.8f + frame.accentLineWidth.coerceIn(0f, 1f) * 2.4f).dp
    val hasCaption = !frame.captionText.isNullOrBlank()

    // Scale padding so preview feels proportional to exported photo
    val basePad = (frame.thickness.coerceIn(0.02f, 0.16f) * 195f).dp
    val sidePad = when (frame.style) {
        FrameStyle.FILM_BORDER -> (basePad * 0.5f) + if (frame.sprocketHoles || frame.filmMarkings) 24.dp else 4.dp
        FrameStyle.MATTE -> basePad * 1.25f
        FrameStyle.FINE_LINE -> basePad * 1.05f
        else -> basePad
    }
    val topPad = when (frame.style) {
        FrameStyle.FILM_BORDER -> maxOf(basePad * 0.65f, 20.dp)
        FrameStyle.MATTE -> basePad * 1.25f
        FrameStyle.FINE_LINE -> basePad * 1.05f
        else -> basePad
    }
    val bottomPad = when (frame.style) {
        FrameStyle.INSTANT -> maxOf(
            basePad * frame.bottomChinRatio.coerceIn(1f, 4.5f) + 14.dp,
            if (hasCaption) 40.dp else 0.dp,
        )
        FrameStyle.FILM_BORDER -> maxOf(topPad, if (hasCaption) 34.dp else topPad)
        FrameStyle.MATTE -> maxOf(basePad * 1.25f, if (hasCaption) 38.dp else basePad * 1.25f)
        FrameStyle.FINE_LINE -> maxOf(basePad * 1.05f, if (hasCaption) 38.dp else basePad * 1.05f)
        FrameStyle.ROUNDED -> maxOf(basePad, if (hasCaption) 38.dp else basePad)
        FrameStyle.NONE -> 0.dp
    }
    val innerRadius = if (frame.style == FrameStyle.ROUNDED) {
        (frame.cornerRadius.coerceIn(0.015f, 0.14f) * 260f).dp
    } else {
        0.dp
    }

    val speckleDots = remember(frame.paperTexture, darkBg) {
        val k = frame.paperTexture.coerceIn(0f, 1f)
        if (k < 0.03f) emptyList() else {
            val rng = Random(42)
            List((60 + k * 140).roundToInt()) {
                Triple(rng.nextFloat(), rng.nextFloat(), rng.nextBoolean())
            }
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor),
    ) {
        // Paper texture & style-specific chrome BEHIND & AROUND the photo window
        Canvas(modifier = Modifier.fillMaxSize()) {
            val sPx = sidePad.toPx()
            val tPx = topPad.toPx()
            val bPx = bottomPad.toPx()
            val photoLeft = sPx
            val photoTop = tPx
            val photoRight = (size.width - sPx).coerceAtLeast(photoLeft + 1f)
            val photoBottom = (size.height - bPx).coerceAtLeast(photoTop + 1f)
            val photoW = photoRight - photoLeft
            val photoH = photoBottom - photoTop
            val strokePx = lineStrokeDp.toPx()

            // Subtle matte paper grain
            if (speckleDots.isNotEmpty()) {
                val k = frame.paperTexture.coerceIn(0f, 1f)
                speckleDots.forEach { (fx, fy, light) ->
                    val c = if (light) Color.White.copy(alpha = 0.05f + 0.06f * k) else Color.Black.copy(alpha = 0.04f + 0.06f * k)
                    drawCircle(c, radius = 1.2f, center = Offset(fx * size.width, fy * size.height))
                }
            }

            when (frame.style) {
                FrameStyle.INSTANT -> {
                    // Subtle outer print rim
                    drawRect(
                        color = if (darkBg) Color(0x30FFFFFF) else Color(0x28281E14),
                        topLeft = Offset.Zero,
                        size = size,
                        style = Stroke(width = 2f),
                    )
                }

                FrameStyle.FILM_BORDER -> {
                    // Rebate divider rails
                    val railColor = if (darkBg) Color(0x45FFF0D2) else Color(0x40281E14)
                    drawLine(railColor, Offset(photoLeft - 3.dp.toPx(), photoTop), Offset(photoLeft - 3.dp.toPx(), photoBottom), strokeWidth = 1.2f)
                    drawLine(railColor, Offset(photoRight + 3.dp.toPx(), photoTop), Offset(photoRight + 3.dp.toPx(), photoBottom), strokeWidth = 1.2f)

                    // Sprocket perforations
                    if (frame.sprocketHoles) {
                        val holeColor = if (darkBg) Color(0xEBF5ECDE) else Color(0xD8201A14)
                        val holeW = (sPx * 0.44f).coerceIn(7.dp.toPx(), 15.dp.toPx())
                        val holeH = holeW * 1.45f
                        val step = holeH * 1.7f
                        val leftX = (photoLeft - 3.dp.toPx() - holeW) / 2f
                        val rightX = photoRight + 3.dp.toPx() + (photoLeft - 3.dp.toPx() - holeW) / 2f
                        var y = photoTop + holeH * 0.25f
                        while (y + holeH <= photoBottom - holeH * 0.1f) {
                            drawRoundRect(holeColor, Offset(leftX, y), Size(holeW, holeH), CornerRadius(holeW * 0.22f))
                            drawRoundRect(holeColor, Offset(rightX, y), Size(holeW, holeH), CornerRadius(holeW * 0.22f))
                            y += step
                        }
                    }
                }

                FrameStyle.MATTE -> {
                    val bevel = 5.dp.toPx()
                    val bx = photoLeft - bevel
                    val by = photoTop - bevel
                    val bw = photoW + bevel * 2f
                    val bh = photoH + bevel * 2f
                    drawRect(
                        color = if (darkBg) Color(0x70EBE0CC) else Color(0xC8FFFCF5),
                        topLeft = Offset(bx, by),
                        size = Size(bw, bh),
                    )
                    val shadowTri = Path().apply {
                        moveTo(bx, by + bh)
                        lineTo(bx + bw, by + bh)
                        lineTo(bx + bw, by)
                        lineTo(photoRight, photoTop)
                        lineTo(photoRight, photoBottom)
                        lineTo(photoLeft, photoBottom)
                        close()
                    }
                    drawPath(shadowTri, color = if (darkBg) Color(0xA0000000) else Color(0x6632261C))
                    if (frame.innerBorder && frame.accentLineWidth > 0.02f) {
                        drawRect(accentColor, Offset(bx, by), Size(bw, bh), style = Stroke(width = strokePx))
                    }
                    drawRect(
                        color = if (darkBg) Color(0x40FFFFFF) else Color(0x381E1610),
                        topLeft = Offset(1f, 1f),
                        size = Size(size.width - 2f, size.height - 2f),
                        style = Stroke(width = 2f),
                    )
                }

                FrameStyle.FINE_LINE -> {
                    val m = (sPx * 0.36f).coerceAtLeast(4.dp.toPx())
                    drawRect(
                        color = accentColor,
                        topLeft = Offset(m, m),
                        size = Size(size.width - m * 2f, size.height - m * 2f),
                        style = Stroke(width = strokePx * 1.15f),
                    )
                    if (frame.innerBorder) {
                        val tick = 12.dp.toPx()
                        val gap = 4.dp.toPx()
                        val l = photoLeft - gap
                        val t = photoTop - gap
                        val r = photoRight + gap
                        val b = photoBottom + gap
                        drawLine(accentColor, Offset(l, t), Offset(l + tick, t), strokeWidth = strokePx * 1.15f)
                        drawLine(accentColor, Offset(l, t), Offset(l, t + tick), strokeWidth = strokePx * 1.15f)
                        drawLine(accentColor, Offset(r, t), Offset(r - tick, t), strokeWidth = strokePx * 1.15f)
                        drawLine(accentColor, Offset(r, t), Offset(r, t + tick), strokeWidth = strokePx * 1.15f)
                        drawLine(accentColor, Offset(l, b), Offset(l + tick, b), strokeWidth = strokePx * 1.15f)
                        drawLine(accentColor, Offset(l, b), Offset(l, b - tick), strokeWidth = strokePx * 1.15f)
                        drawLine(accentColor, Offset(r, b), Offset(r - tick, b), strokeWidth = strokePx * 1.15f)
                        drawLine(accentColor, Offset(r, b), Offset(r, b - tick), strokeWidth = strokePx * 1.15f)
                    }
                }

                FrameStyle.ROUNDED -> {
                    val rad = innerRadius.toPx()
                    drawRoundRect(
                        color = Color.Black.copy(alpha = if (darkBg) 0.45f else 0.22f),
                        topLeft = Offset(photoLeft + 2.dp.toPx(), photoTop + 3.dp.toPx()),
                        size = Size(photoW, photoH),
                        cornerRadius = CornerRadius(rad),
                    )
                    if (frame.innerBorder && frame.accentLineWidth > 0.02f) {
                        drawRoundRect(
                            color = accentColor,
                            topLeft = Offset(photoLeft, photoTop),
                            size = Size(photoW, photoH),
                            cornerRadius = CornerRadius(rad),
                            style = Stroke(width = strokePx * 1.25f),
                        )
                        val inset = 4.dp.toPx()
                        drawRoundRect(
                            color = accentColor.copy(alpha = accentColor.alpha * 0.7f),
                            topLeft = Offset(photoLeft - inset, photoTop - inset),
                            size = Size(photoW + inset * 2f, photoH + inset * 2f),
                            cornerRadius = CornerRadius(rad + inset * 0.8f),
                            style = Stroke(width = (strokePx * 0.6f).coerceAtLeast(1f)),
                        )
                    }
                }

                FrameStyle.NONE -> Unit
            }
        }

        // Photo / live viewfinder window
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = sidePad, top = topPad, end = sidePad, bottom = bottomPad)
                .clip(RoundedCornerShape(innerRadius)),
        ) {
            content()

            // Recessed inner shadow for Polaroid well
            if (frame.style == FrameStyle.INSTANT) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color(0x55000000),
                                0.03f to Color.Transparent,
                                1f to Color.Transparent,
                            ),
                        ),
                )
            }
            if ((frame.style == FrameStyle.INSTANT || frame.style == FrameStyle.FILM_BORDER) &&
                frame.innerBorder && frame.accentLineWidth > 0.02f
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(color = accentColor, style = Stroke(width = lineStrokeDp.toPx()))
                }
            }
        }

        // Film rebate edge text & frame number in top border strip
        if (frame.style == FrameStyle.FILM_BORDER && frame.filmMarkings) {
            val edgeLabel = frame.filmEdgeText.trim().ifEmpty { "KEEPSAKE 400" }.uppercase()
            val frameNum = frame.filmFrameNumber.trim().ifEmpty { "12A" }.uppercase()
            Text(
                text = edgeLabel,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 8.sp,
                letterSpacing = 1.1.sp,
                color = Color(0xFFE8A84C),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = sidePad, top = (topPad / 2) - 5.dp),
            )
            Text(
                text = "\u25B8 $frameNum",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 8.sp,
                letterSpacing = 1.1.sp,
                color = Color(0xFFE8A84C),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = sidePad, top = (topPad / 2) - 5.dp),
            )
        }

        // Caption rendered in exact chosen font, size, color & alignment
        val caption = frame.captionText?.trim()
        if (!caption.isNullOrEmpty()) {
            val captionFamily = remember(frame.captionFont.id) {
                FontManager.resolveComposeFontFamily(context, frame.captionFont)
            }
            val captionColor = frame.captionColor.argb?.let { Color(it) }
                ?: if (darkBg) Color(0xE8F4EADA) else Color(0xDC30241A)
            val align = when (frame.captionAlign) {
                TextAlignOption.LEFT -> Alignment.BottomStart
                TextAlignOption.CENTER -> Alignment.BottomCenter
                TextAlignOption.RIGHT -> Alignment.BottomEnd
            }
            val textAlign = when (frame.captionAlign) {
                TextAlignOption.LEFT -> TextAlign.Start
                TextAlignOption.CENTER -> TextAlign.Center
                TextAlignOption.RIGHT -> TextAlign.End
            }
            Text(
                text = caption,
                fontFamily = captionFamily,
                fontStyle = if (frame.captionFont.id == FontRef.SERIF_ITALIC.id) FontStyle.Italic else FontStyle.Normal,
                fontSize = (13f * frame.captionSize.coerceIn(0.6f, 1.8f)).coerceAtMost(24f).sp,
                color = captionColor,
                textAlign = textAlign,
                maxLines = 1,
                modifier = Modifier
                    .align(align)
                    .padding(
                        start = sidePad,
                        end = sidePad,
                        bottom = (bottomPad / 2 - 8.dp).coerceAtLeast(4.dp),
                    ),
            )
        }
    }
}
