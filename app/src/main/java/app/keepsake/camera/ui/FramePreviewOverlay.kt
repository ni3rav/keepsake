package app.keepsake.camera.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import app.keepsake.camera.pipeline.FrameConfig
import app.keepsake.camera.pipeline.FrameLayoutMath
import app.keepsake.camera.pipeline.FrameStyle
import app.keepsake.camera.pipeline.PaperTextureGenerator

/**
 * Live viewfinder Instant print frame sharing exact proportional geometry and seamless cotton-rag
 * paper texture with [app.keepsake.camera.pipeline.PhotoOverlayRenderer] via [FrameLayoutMath]
 * and [PaperTextureGenerator]. Strictly preserves [photoAspect] and hard-clips the live preview
 * so the camera feed can never bleed into the paper border.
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
                    .clip(RoundedCornerShape(14.dp))
                    .clipToBounds(),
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
        val sidePadDp = with(density) { geo.sidePad.toDp() }
        val topPadDp = with(density) { geo.topPad.toDp() }
        val bottomPadDp = with(density) { geo.bottomPad.toDp() }

        // Cached seamless cotton-rag paper noise tile (identical to exported JPEG).
        val paperBrush = remember(darkBg) {
            val tile = PaperTextureGenerator.getTile(darkPaper = darkBg).asImageBitmap()
            ShaderBrush(ImageShader(tile, TileMode.Repeated, TileMode.Repeated))
        }

        Box(
            modifier = Modifier
                .width(totalWDp)
                .height(totalHDp)
                .clip(RoundedCornerShape(outerRadDp))
                .background(bgColor),
        ) {
            // Archival paper stock: seamless cotton-rag tooth + soft aged edge vignette + outer rim.
            Canvas(modifier = Modifier.fillMaxSize()) {
                val kTex = frame.paperTexture.coerceIn(0f, 1f)
                if (kTex >= 0.02f) {
                    drawRect(brush = paperBrush, alpha = kTex)
                    val edgeTint = if (darkBg) {
                        Color.Black.copy(alpha = 0.16f * kTex)
                    } else {
                        Color(0xFF5A4024).copy(alpha = 0.14f * kTex)
                    }
                    drawRect(
                        brush = Brush.radialGradient(
                            0f to Color.Transparent,
                            0.55f to Color.Transparent,
                            1f to edgeTint,
                            center = Offset(size.width / 2f, size.height / 2f),
                            radius = maxOf(size.width, size.height) * 0.72f,
                        ),
                    )
                }

                // Subtle outer physical print rim.
                drawRoundRect(
                    color = if (darkBg) Color(0x38FFFFFF) else Color(0x2E2A1E12),
                    topLeft = Offset.Zero,
                    size = size,
                    cornerRadius = CornerRadius(geo.outerRadius),
                    style = Stroke(width = 2f),
                )
            }

            // Inner photo window using REAL layout padding + hard clipToBounds() so the camera
            // TextureView can never overflow past the frame borders!
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = sidePadDp, top = topPadDp, end = sidePadDp, bottom = bottomPadDp)
                    .clipToBounds()
                    .border(
                        width = 0.75.dp,
                        color = if (darkBg) Color(0x40FFF8EB) else Color(0x38221810),
                    ),
            ) {
                content()

                // Recessed Polaroid well shadow (top + left inner gradients).
                val kS = frame.innerShadow.coerceIn(0f, 1f)
                if (kS > 0.02f) {
                    val topFrac = (geo.shadowDepth / geo.photoHeight).coerceIn(0.01f, 0.22f)
                    val leftFrac = (geo.shadowDepth / geo.photoWidth).coerceIn(0.01f, 0.22f)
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
        }
    }
}
