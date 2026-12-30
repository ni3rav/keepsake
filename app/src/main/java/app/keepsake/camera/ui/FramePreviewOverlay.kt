package app.keepsake.camera.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.keepsake.camera.pipeline.FrameConfig
import app.keepsake.camera.pipeline.FrameLayoutMath
import app.keepsake.camera.pipeline.FrameStyle
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Live viewfinder Instant print frame sharing exact proportional geometry and cotton-rag paper
 * texture with [app.keepsake.camera.pipeline.PhotoOverlayRenderer] via [FrameLayoutMath].
 * Strictly preserves [photoAspect] regardless of frame width or chin.
 */
@Composable
fun FramedViewfinderContainer(
    frame: FrameConfig,
    photoAspect: Float,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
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
        val outerRadDp = with(density) { geo.outerRadius.toDp() }
        val totalWDp = with(density) { geo.totalWidth.toDp() }
        val totalHDp = with(density) { geo.totalHeight.toDp() }
        val photoWDp = with(density) { geo.photoWidth.toDp() }
        val photoHDp = with(density) { geo.photoHeight.toDp() }
        val minDimPx = minOf(geo.photoWidth, geo.photoHeight)

        val paperPatches = remember(frame.paperTexture, darkBg) {
            val k = frame.paperTexture.coerceIn(0f, 1f)
            if (k < 0.03f) emptyList() else {
                val rng = Random(73)
                List((18 + k * 28).roundToInt()) {
                    floatArrayOf(rng.nextFloat(), rng.nextFloat(), 0.045f + rng.nextFloat() * 0.09f, if (rng.nextBoolean()) 1f else 0f)
                }
            }
        }
        val textureDots = remember(frame.paperTexture, darkBg) {
            val k = frame.paperTexture.coerceIn(0f, 1f)
            if (k < 0.03f) emptyList() else {
                val rng = Random(42)
                List((220 + k * 420).roundToInt()) {
                    Triple(rng.nextFloat(), rng.nextFloat(), rng.nextBoolean())
                }
            }
        }
        val textureFibers = remember(frame.paperTexture, darkBg) {
            val k = frame.paperTexture.coerceIn(0f, 1f)
            if (k < 0.03f) emptyList() else {
                val rng = Random(107)
                List((22 + k * 46).roundToInt()) {
                    floatArrayOf(
                        rng.nextFloat(),
                        rng.nextFloat(),
                        0.016f + rng.nextFloat() * 0.036f,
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
            // Archival paper texture: radial aged edge wash, tooth patches, grain stipples & fibers.
            Canvas(modifier = Modifier.fillMaxSize()) {
                val kTex = frame.paperTexture.coerceIn(0f, 1f)
                if (kTex >= 0.03f) {
                    val edgeTint = if (darkBg) {
                        Color.Black.copy(alpha = 0.17f * kTex)
                    } else {
                        Color(0xFF5C4428).copy(alpha = 0.16f * kTex)
                    }
                    drawRect(
                        brush = Brush.radialGradient(
                            0f to Color.Transparent,
                            0.58f to Color.Transparent,
                            1f to edgeTint,
                            center = Offset(size.width / 2f, size.height / 2f),
                            radius = maxOf(size.width, size.height) * 0.72f,
                        ),
                    )
                    paperPatches.forEach { arr ->
                        val light = arr[3] > 0.5f
                        val alpha = 0.025f + 0.068f * kTex
                        val c = if (light) Color(0xFFFFFAF0).copy(alpha = alpha) else Color(0xFF302416).copy(alpha = alpha)
                        drawCircle(c, radius = arr[2] * minDimPx, center = Offset(arr[0] * size.width, arr[1] * size.height))
                    }
                    val dotRadius = (1.1f + 1.0f * kTex) * (minDimPx / 340f).coerceIn(0.65f, 1.85f)
                    textureDots.forEach { (fx, fy, light) ->
                        val alpha = (if (darkBg) 0.07f else 0.08f) + 0.16f * kTex
                        val c = if (light) Color.White.copy(alpha = alpha) else Color.Black.copy(alpha = alpha)
                        drawCircle(c, radius = dotRadius, center = Offset(fx * size.width, fy * size.height))
                    }
                    val fiberStroke = (minDimPx * 0.0022f).coerceAtLeast(0.85f)
                    textureFibers.forEach { arr ->
                        val x1 = arr[0] * size.width
                        val y1 = arr[1] * size.height
                        val len = arr[2] * minDimPx
                        val angle = arr[3]
                        val light = arr[4] > 0.5f
                        val c = if (light) Color(0xFFFFF8E8).copy(alpha = 0.06f + 0.16f * kTex)
                        else Color(0xFF2C2014).copy(alpha = 0.06f + 0.16f * kTex)
                        drawLine(c, Offset(x1, y1), Offset(x1 + cos(angle) * len, y1 + sin(angle) * len), strokeWidth = fiberStroke)
                    }
                }

                // Subtle outer physical print rim.
                drawRoundRect(
                    color = if (darkBg) Color(0x36FFFFFF) else Color(0x2E2A1E12),
                    topLeft = Offset.Zero,
                    size = size,
                    cornerRadius = CornerRadius(geo.outerRadius),
                    style = Stroke(width = 2f),
                )
            }

            // Inner photo window (STRICTLY keeps photoAspect).
            Box(
                modifier = Modifier
                    .offset { IntOffset(geo.photoLeft.roundToInt(), geo.photoTop.roundToInt()) }
                    .width(photoWDp)
                    .height(photoHDp),
            ) {
                content()

                // Recessed Polaroid well shadow (top + left inner gradient).
                val kS = frame.innerShadow.coerceIn(0f, 1f)
                if (kS > 0.02f) {
                    val topFrac = (geo.shadowDepth / geo.photoHeight).coerceIn(0.01f, 0.2f)
                    val leftFrac = (geo.shadowDepth / geo.photoWidth).coerceIn(0.01f, 0.2f)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to Color.Black.copy(alpha = 0.56f * kS),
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
                                    0f to Color.Black.copy(alpha = 0.38f * kS),
                                    leftFrac to Color.Transparent,
                                    1f to Color.Transparent,
                                ),
                            ),
                    )
                }
            }

            // Crisp hairline lip around photo cutout.
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    color = if (darkBg) Color(0x3AFFF8EB) else Color(0x34221810),
                    topLeft = Offset(geo.photoLeft, geo.photoTop),
                    size = Size(geo.photoWidth, geo.photoHeight),
                    style = Stroke(width = (minDimPx * 0.0022f).coerceAtLeast(1f)),
                )
            }
        }
    }
}
