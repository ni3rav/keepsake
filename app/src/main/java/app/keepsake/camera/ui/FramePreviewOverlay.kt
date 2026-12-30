package app.keepsake.camera.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.keepsake.camera.fonts.FontManager
import app.keepsake.camera.fonts.FontRef
import app.keepsake.camera.pipeline.AccentLineStyle
import app.keepsake.camera.pipeline.FrameConfig
import app.keepsake.camera.pipeline.FrameLayoutMath
import app.keepsake.camera.pipeline.FrameStyle
import app.keepsake.camera.pipeline.TextAlignOption
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Live viewfinder frame renderer sharing exact proportional geometry with
 * [app.keepsake.camera.pipeline.PhotoOverlayRenderer] via [FrameLayoutMath].
 * The inner photo strictly preserves [photoAspect] regardless of frame style, width, or chin!
 */
@Composable
fun FramedViewfinderContainer(
    frame: FrameConfig,
    photoAspect: Float,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        val maxWPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val maxHPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val geo = remember(maxWPx, maxHPx, photoAspect, frame) {
            FrameLayoutMath.fitInBounds(maxWPx, maxHPx, photoAspect, frame)
        }

        if (frame.style == FrameStyle.NONE) {
            val wDp = with(density) { geo.photoWidth.toDp() }
            val hDp = with(density) { geo.photoHeight.toDp() }
            Box(
                modifier = Modifier
                    .width(wDp)
                    .height(hDp)
                    .clip(RoundedCornerShape(14.dp)),
                content = content,
            )
            return@BoxWithConstraints
        }

        val blendedArgb = FrameLayoutMath.compositeOverBackdrop(frame.color.argb.toInt(), frame.borderOpacity)
        val bgColor = Color(blendedArgb)
        val darkBg = bgColor.luminance() < 0.45f
        val accentColor = frame.accentLineColor.argb?.let { Color(it) }
            ?: if (darkBg) Color(0xB9F0E4D2) else Color(0x96261E16)
        val innerRadDp = with(density) { geo.innerRadius.toDp() }
        val outerRadDp = with(density) { geo.outerRadius.toDp() }
        val totalWDp = with(density) { geo.totalWidth.toDp() }
        val totalHDp = with(density) { geo.totalHeight.toDp() }
        val photoWDp = with(density) { geo.photoWidth.toDp() }
        val photoHDp = with(density) { geo.photoHeight.toDp() }
        val sidePadDp = with(density) { geo.sidePad.toDp() }
        val topPadDp = with(density) { geo.topPad.toDp() }
        val bottomPadDp = with(density) { geo.bottomPad.toDp() }
        val minDimPx = minOf(geo.photoWidth, geo.photoHeight)

        val textureDots = remember(frame.paperTexture, darkBg) {
            val k = frame.paperTexture.coerceIn(0f, 1f)
            if (k < 0.03f) emptyList() else {
                val rng = Random(42)
                List((140 + k * 280).roundToInt()) {
                    Triple(rng.nextFloat(), rng.nextFloat(), rng.nextBoolean())
                }
            }
        }
        val textureFibers = remember(frame.paperTexture, darkBg) {
            val k = frame.paperTexture.coerceIn(0f, 1f)
            if (k < 0.03f) emptyList() else {
                val rng = Random(107)
                List((14 + k * 34).roundToInt()) {
                    floatArrayOf(
                        rng.nextFloat(),
                        rng.nextFloat(),
                        0.015f + rng.nextFloat() * 0.032f,
                        rng.nextFloat() * Math.PI.toFloat(),
                        if (rng.nextBoolean()) 1f else 0f,
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .width(totalWDp)
                .height(totalHDp)
                .clip(RoundedCornerShape(outerRadDp))
                .background(bgColor),
        ) {
            // Background chrome: paper texture, matte bevel, film rails & sprockets, rounded shadow.
            Canvas(modifier = Modifier.fillMaxSize()) {
                val kTex = frame.paperTexture.coerceIn(0f, 1f)
                if (kTex >= 0.03f) {
                    val dotRadius = (1.1f + 0.9f * kTex) * (minDimPx / 340f).coerceIn(0.6f, 1.8f)
                    textureDots.forEach { (fx, fy, light) ->
                        val alpha = (if (darkBg) 0.06f else 0.07f) + 0.14f * kTex
                        val c = if (light) Color.White.copy(alpha = alpha) else Color.Black.copy(alpha = alpha)
                        drawCircle(c, radius = dotRadius, center = Offset(fx * size.width, fy * size.height))
                    }
                    val fiberStroke = (minDimPx * 0.002f).coerceAtLeast(0.8f)
                    textureFibers.forEach { arr ->
                        val x1 = arr[0] * size.width
                        val y1 = arr[1] * size.height
                        val len = arr[2] * minDimPx
                        val angle = arr[3]
                        val light = arr[4] > 0.5f
                        val c = if (light) Color(0xFFFFF8E8).copy(alpha = 0.05f + 0.14f * kTex)
                        else Color(0xFF2A2016).copy(alpha = 0.05f + 0.14f * kTex)
                        drawLine(c, Offset(x1, y1), Offset(x1 + cos(angle) * len, y1 + sin(angle) * len), strokeWidth = fiberStroke)
                    }
                }

                val strokeW = geo.strokeWidth
                val doubleGap = maxOf(strokeW * 2.1f, minDimPx * 0.008f)

                when (frame.style) {
                    FrameStyle.INSTANT -> {
                        drawRoundRect(
                            color = if (darkBg) Color(0x36FFFFFF) else Color(0x30281E14),
                            topLeft = Offset.Zero,
                            size = size,
                            cornerRadius = CornerRadius(geo.outerRadius),
                            style = Stroke(width = 2f),
                        )
                    }

                    FrameStyle.MATTE -> {
                        val b = geo.bevelDepth
                        val bx = geo.photoLeft - b
                        val by = geo.photoTop - b
                        val bw = geo.photoWidth + b * 2f
                        val bh = geo.photoHeight + b * 2f
                        val bevelRad = geo.innerRadius + b * 0.45f
                        drawRoundRect(
                            color = if (darkBg) Color(0x88EBE0CC) else Color(0xD8FFFCF5),
                            topLeft = Offset(bx, by),
                            size = Size(bw, bh),
                            cornerRadius = CornerRadius(bevelRad),
                        )
                        val shadowTri = Path().apply {
                            moveTo(bx, by + bh)
                            lineTo(bx + bw, by + bh)
                            lineTo(bx + bw, by)
                            lineTo(geo.photoRight, geo.photoTop)
                            lineTo(geo.photoRight, geo.photoBottom)
                            lineTo(geo.photoLeft, geo.photoBottom)
                            close()
                        }
                        drawPath(shadowTri, color = if (darkBg) Color(0xA8000000) else Color(0x7430241A))
                        if (frame.innerBorder && frame.accentLineWidth > 0.02f) {
                            drawStyledRoundRect(Offset(bx, by), Size(bw, bh), bevelRad, accentColor, strokeW, frame.accentLineStyle, doubleGap)
                        }
                        drawRoundRect(
                            color = if (darkBg) Color(0x38FFFFFF) else Color(0x381E1610),
                            topLeft = Offset(1f, 1f),
                            size = Size(size.width - 2f, size.height - 2f),
                            cornerRadius = CornerRadius(geo.outerRadius),
                            style = Stroke(width = 1.6f),
                        )
                    }

                    FrameStyle.ROUNDED -> {
                        if (frame.innerShadow > 0.02f) {
                            val dropOff = (minDimPx * 0.01f).coerceAtLeast(1.5f)
                            drawRoundRect(
                                color = Color.Black.copy(alpha = (if (darkBg) 0.52f else 0.26f) * frame.innerShadow.coerceIn(0f, 1f)),
                                topLeft = Offset(geo.photoLeft + dropOff * 0.6f, geo.photoTop + dropOff),
                                size = Size(geo.photoWidth, geo.photoHeight),
                                cornerRadius = CornerRadius(geo.innerRadius),
                            )
                        }
                    }

                    FrameStyle.FILM_BORDER -> {
                        val railColor = if (darkBg) Color(0x4CFFF0D2) else Color(0x44281E14)
                        drawLine(railColor, Offset(geo.photoLeft - geo.railOffset, geo.photoTop), Offset(geo.photoLeft - geo.railOffset, geo.photoBottom), strokeWidth = 1.2f)
                        drawLine(railColor, Offset(geo.photoRight + geo.railOffset, geo.photoTop), Offset(geo.photoRight + geo.railOffset, geo.photoBottom), strokeWidth = 1.2f)

                        if (frame.sprocketHoles) {
                            val holeColor = if (darkBg) Color(0xEBF5ECDE) else Color(0xD81A1410)
                            val holeStrokeColor = if (darkBg) Color(0x55000000) else Color(0x48FFFFFF)
                            val railW = (geo.photoLeft - geo.railOffset).coerceAtLeast(1f)
                            val leftX = (railW - geo.holeWidth) / 2f
                            val rightX = geo.photoRight + geo.railOffset + (railW - geo.holeWidth) / 2f
                            val rad = CornerRadius(geo.holeWidth * 0.22f)
                            var y = geo.photoTop + geo.holeHeight * 0.28f
                            while (y + geo.holeHeight <= geo.photoBottom - geo.holeHeight * 0.08f) {
                                val s = Size(geo.holeWidth, geo.holeHeight)
                                drawRoundRect(holeColor, Offset(leftX, y), s, rad)
                                drawRoundRect(holeStrokeColor, Offset(leftX, y), s, rad, style = Stroke(width = 1f))
                                drawRoundRect(holeColor, Offset(rightX, y), s, rad)
                                drawRoundRect(holeStrokeColor, Offset(rightX, y), s, rad, style = Stroke(width = 1f))
                                y += geo.holeStep
                            }
                        }
                    }

                    FrameStyle.FINE_LINE, FrameStyle.NONE -> Unit
                }
            }

            // Inner photo window (STRICTLY keeps photoAspect, clipped cleanly to innerRadius on TextureView!)
            Box(
                modifier = Modifier
                    .offset { IntOffset(geo.photoLeft.roundToInt(), geo.photoTop.roundToInt()) }
                    .width(photoWDp)
                    .height(photoHDp)
                    .clip(RoundedCornerShape(innerRadDp)),
            ) {
                content()

                // Recessed well shadow (top & left inner gradient)
                if (frame.innerShadow > 0.02f) {
                    val kS = frame.innerShadow.coerceIn(0f, 1f)
                    val topFrac = (geo.shadowDepth / geo.photoHeight).coerceIn(0.01f, 0.2f)
                    val leftFrac = (geo.shadowDepth / geo.photoWidth).coerceIn(0.01f, 0.2f)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to Color.Black.copy(alpha = 0.54f * kS),
                                    topFrac to Color.Transparent,
                                    1f to Color.Transparent,
                                ),
                            ),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    0f to Color.Black.copy(alpha = 0.36f * kS),
                                    leftFrac to Color.Transparent,
                                    1f to Color.Transparent,
                                ),
                            ),
                    )
                }
            }

            // Foreground accent strokes & corner ticks drawn cleanly ABOVE the photo edges.
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeW = geo.strokeWidth
                val doubleGap = maxOf(strokeW * 2.1f, minDimPx * 0.008f)
                when (frame.style) {
                    FrameStyle.INSTANT, FrameStyle.FILM_BORDER -> {
                        if (frame.innerBorder && frame.accentLineWidth > 0.02f) {
                            drawStyledRoundRect(
                                Offset(geo.photoLeft, geo.photoTop),
                                Size(geo.photoWidth, geo.photoHeight),
                                geo.innerRadius,
                                accentColor,
                                strokeW,
                                frame.accentLineStyle,
                                doubleGap,
                            )
                        }
                    }

                    FrameStyle.FINE_LINE -> {
                        if (frame.accentLineWidth > 0.02f) {
                            val m = geo.outerRuleMargin
                            drawStyledRoundRect(
                                Offset(m, m),
                                Size(size.width - m * 2f, size.height - m * 2f),
                                geo.outerRadius * 0.6f,
                                accentColor,
                                strokeW * 1.15f,
                                frame.accentLineStyle,
                                doubleGap,
                            )
                        }
                        if (frame.innerBorder) {
                            val tick = maxOf(8f, minDimPx * 0.044f)
                            val gap = maxOf(2f, minOf(geo.sidePad, geo.topPad) * 0.14f)
                            val l = geo.photoLeft - gap
                            val t = geo.photoTop - gap
                            val r = geo.photoRight + gap
                            val b = geo.photoBottom + gap
                            val tw = maxOf(1.1f, strokeW * 1.15f)
                            drawLine(accentColor, Offset(l, t), Offset(l + tick, t), strokeWidth = tw)
                            drawLine(accentColor, Offset(l, t), Offset(l, t + tick), strokeWidth = tw)
                            drawLine(accentColor, Offset(r, t), Offset(r - tick, t), strokeWidth = tw)
                            drawLine(accentColor, Offset(r, t), Offset(r, t + tick), strokeWidth = tw)
                            drawLine(accentColor, Offset(l, b), Offset(l + tick, b), strokeWidth = tw)
                            drawLine(accentColor, Offset(l, b), Offset(l, b - tick), strokeWidth = tw)
                            drawLine(accentColor, Offset(r, b), Offset(r - tick, b), strokeWidth = tw)
                            drawLine(accentColor, Offset(r, b), Offset(r, b - tick), strokeWidth = tw)
                        }
                    }

                    FrameStyle.ROUNDED -> {
                        if (frame.innerBorder && frame.accentLineWidth > 0.02f) {
                            drawStyledRoundRect(
                                Offset(geo.photoLeft, geo.photoTop),
                                Size(geo.photoWidth, geo.photoHeight),
                                geo.innerRadius,
                                accentColor,
                                strokeW * 1.25f,
                                frame.accentLineStyle,
                                doubleGap,
                            )
                        }
                    }

                    FrameStyle.MATTE, FrameStyle.NONE -> Unit
                }
            }

            // Contrast-aware film rebate text & frame number centered inside the top strip.
            if (frame.style == FrameStyle.FILM_BORDER && frame.filmMarkings) {
                val markColor = if (darkBg) Color(0xE6E8A84C) else Color(0xDC3E2A18)
                val fontSp = with(density) { (geo.topPad * 0.42f).coerceIn(7f, minDimPx * 0.032f).toSp() }
                val edgeLabel = frame.filmEdgeText.trim().ifEmpty { "KEEPSAKE 400" }.uppercase()
                val frameNum = frame.filmFrameNumber.trim().ifEmpty { "12A" }.uppercase()
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = sidePadDp, end = sidePadDp),
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .width(photoWDp)
                            .height(topPadDp),
                    ) {
                        Text(
                            text = edgeLabel,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = fontSp,
                            letterSpacing = 1.sp,
                            color = markColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.align(Alignment.CenterStart),
                        )
                        Text(
                            text = "\u25B8 $frameNum",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = fontSp,
                            letterSpacing = 1.sp,
                            color = markColor,
                            maxLines = 1,
                            modifier = Modifier.align(Alignment.CenterEnd),
                        )
                    }
                }
            }

            // Caption truly vertically centered inside the bottom chin, mirroring PhotoOverlayRenderer!
            val caption = frame.captionText?.trim()
            if (!caption.isNullOrEmpty()) {
                val captionFamily = remember(frame.captionFont.id) {
                    FontManager.resolveComposeFontFamily(context, frame.captionFont)
                }
                val captionColor = frame.captionColor.argb?.let { Color(it) }
                    ?: if (darkBg) Color(0xECF4EADA) else Color(0xE22A1F16)
                val align = when (frame.captionAlign) {
                    TextAlignOption.LEFT -> Alignment.CenterStart
                    TextAlignOption.CENTER -> Alignment.Center
                    TextAlignOption.RIGHT -> Alignment.CenterEnd
                }
                val textAlign = when (frame.captionAlign) {
                    TextAlignOption.LEFT -> TextAlign.Start
                    TextAlignOption.CENTER -> TextAlign.Center
                    TextAlignOption.RIGHT -> TextAlign.End
                }
                val captionPx = (minDimPx * 0.044f * frame.captionSize.coerceIn(0.6f, 1.8f))
                    .coerceAtMost(geo.bottomPad * 0.56f)
                val captionSp = with(density) { captionPx.toSp() }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .width(photoWDp)
                        .height(bottomPadDp),
                ) {
                    Text(
                        text = caption,
                        fontFamily = captionFamily,
                        fontStyle = if (frame.captionFont.id == FontRef.SERIF_ITALIC.id) FontStyle.Italic else FontStyle.Normal,
                        fontSize = captionSp,
                        color = captionColor,
                        textAlign = textAlign,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.align(align),
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawStyledRoundRect(
    topLeft: Offset,
    size: Size,
    radius: Float,
    color: Color,
    strokeWidth: Float,
    lineStyle: AccentLineStyle,
    doubleGap: Float,
) {
    val dash = if (lineStyle == AccentLineStyle.DASHED) {
        PathEffect.dashPathEffect(floatArrayOf(strokeWidth * 4.2f, strokeWidth * 2.8f), 0f)
    } else {
        null
    }
    drawRoundRect(
        color = color,
        topLeft = topLeft,
        size = size,
        cornerRadius = CornerRadius(radius),
        style = Stroke(width = strokeWidth, pathEffect = dash),
    )
    if (lineStyle == AccentLineStyle.DOUBLE) {
        drawRoundRect(
            color = color,
            topLeft = Offset(topLeft.x - doubleGap, topLeft.y - doubleGap),
            size = Size(size.width + doubleGap * 2f, size.height + doubleGap * 2f),
            cornerRadius = CornerRadius(radius + doubleGap * 0.6f),
            style = Stroke(width = (strokeWidth * 0.55f).coerceAtLeast(1f), pathEffect = null),
        )
    }
}
