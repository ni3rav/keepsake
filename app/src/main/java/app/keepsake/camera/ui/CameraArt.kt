package app.keepsake.camera.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import app.keepsake.camera.pipeline.CameraBodyType
import app.keepsake.camera.pipeline.CameraLook

/**
 * Original 2.5D layered vector illustrations for every camera body on the shelf.
 * Each silhouette is intentionally distinct and not modeled after any real branded camera.
 * Replace any draw* function below to swap a camera's artwork.
 */
@Composable
fun CameraIllustration(
    look: CameraLook,
    modifier: Modifier = Modifier,
) {
    val accent = Color(look.accentHex)
    val secondary = Color(look.secondaryHex)
    Canvas(modifier = modifier) {
        // Soft shelf contact shadow under every camera.
        drawOval(
            color = Color.Black.copy(alpha = 0.34f),
            topLeft = Offset(size.width * 0.14f, size.height * 0.84f),
            size = Size(size.width * 0.72f, size.height * 0.10f),
        )
        when (look.bodyType) {
            CameraBodyType.SLR_WARM -> drawSlrWarm(accent, secondary)
            CameraBodyType.RANGEFINDER_CREAM -> drawRangefinderCream(accent, secondary)
            CameraBodyType.COMPACT_SLIDE -> drawCompactSlide(accent, secondary)
            CameraBodyType.INSTANT_BOX -> drawInstantBox(accent, secondary)
            CameraBodyType.DISPOSABLE_FLASH -> drawDisposableFlash(accent, secondary)
            CameraBodyType.ANTIQUE_BOX -> drawAntiqueBox(accent, secondary)
            CameraBodyType.NOIR_TLR -> drawNoirTlr(accent, secondary)
            CameraBodyType.CAMCORDER_88 -> drawCamcorder88(accent, secondary)
            CameraBodyType.RANGEFINDER_NIGHT -> drawRangefinderNight(accent, secondary)
            CameraBodyType.COMPACT_SAGE -> drawCompactSage(accent, secondary)
        }
    }
}

private fun DrawScope.drawLensBarrel(
    center: Offset,
    outerRadius: Float,
    ringColor: Color = Color(0xFFD8D0C5),
    glassTint: Color = Color(0xFF3E5E72),
) {
    // Drop shadow behind barrel
    drawCircle(
        color = Color.Black.copy(alpha = 0.32f),
        radius = outerRadius * 1.05f,
        center = Offset(center.x + outerRadius * 0.05f, center.y + outerRadius * 0.09f),
    )
    // Outer metal barrel
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(ringColor, Color(0xFF4A4540)),
            start = Offset(center.x - outerRadius, center.y - outerRadius),
            end = Offset(center.x + outerRadius, center.y + outerRadius),
        ),
        radius = outerRadius,
        center = center,
    )
    // Dark recessed ring
    drawCircle(
        color = Color(0xFF1A1918),
        radius = outerRadius * 0.84f,
        center = center,
    )
    // Subtle groove ring
    drawCircle(
        color = Color(0xFF6B655D),
        radius = outerRadius * 0.72f,
        center = center,
        style = Stroke(width = outerRadius * 0.05f),
    )
    // Glass element
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(glassTint, Color(0xFF121820), Color(0xFF0A0C0F)),
            center = Offset(center.x - outerRadius * 0.16f, center.y - outerRadius * 0.16f),
            radius = outerRadius * 0.70f,
        ),
        radius = outerRadius * 0.58f,
        center = center,
    )
    // Specular reflections
    drawCircle(
        color = Color.White.copy(alpha = 0.58f),
        radius = outerRadius * 0.13f,
        center = Offset(center.x - outerRadius * 0.20f, center.y - outerRadius * 0.20f),
    )
    drawCircle(
        color = Color(0xFF9EE4E8).copy(alpha = 0.35f),
        radius = outerRadius * 0.06f,
        center = Offset(center.x + outerRadius * 0.16f, center.y + outerRadius * 0.18f),
    )
}

private fun DrawScope.drawSlrWarm(accent: Color, secondary: Color) {
    val w = size.width
    val h = size.height
    // Top pentaprism hump
    val prism = Path().apply {
        moveTo(w * 0.33f, h * 0.31f)
        lineTo(w * 0.40f, h * 0.17f)
        lineTo(w * 0.60f, h * 0.17f)
        lineTo(w * 0.67f, h * 0.31f)
        close()
    }
    drawPath(prism, brush = Brush.verticalGradient(listOf(Color(0xFFE5DAC8), Color(0xFFA89982))))
    // Shutter dial + button
    drawRoundRect(Color(0xFFB5A790), Offset(w * 0.19f, h * 0.23f), Size(w * 0.11f, h * 0.07f), CornerRadius(6f))
    drawRoundRect(accent, Offset(w * 0.72f, h * 0.21f), Size(w * 0.09f, h * 0.08f), CornerRadius(6f))
    // Main metal top plate
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFEDE2D1), Color(0xFFC2B29A))),
        topLeft = Offset(w * 0.10f, h * 0.29f),
        size = Size(w * 0.80f, h * 0.14f),
        cornerRadius = CornerRadius(w * 0.04f),
    )
    // Leatherette lower body
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(secondary, Color(0xFF2B1C12))),
        topLeft = Offset(w * 0.10f, h * 0.40f),
        size = Size(w * 0.80f, h * 0.45f),
        cornerRadius = CornerRadius(w * 0.05f),
    )
    // Brass accent stripe
    drawRect(accent, Offset(w * 0.10f, h * 0.39f), Size(w * 0.80f, h * 0.025f))
    drawLensBarrel(Offset(w * 0.50f, h * 0.60f), w * 0.22f, Color(0xFFE0D1B8), Color(0xFF8C5B38))
}

private fun DrawScope.drawRangefinderCream(accent: Color, secondary: Color) {
    val w = size.width
    val h = size.height
    drawRoundRect(Color(0xFFC4B6A4), Offset(w * 0.70f, h * 0.26f), Size(w * 0.12f, h * 0.07f), CornerRadius(5f))
    // Cream top plate
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFF6EFE5), Color(0xFFD9CCBC))),
        topLeft = Offset(w * 0.11f, h * 0.32f),
        size = Size(w * 0.78f, h * 0.17f),
        cornerRadius = CornerRadius(w * 0.05f),
    )
    // Warm tan body wrap
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(accent, secondary)),
        topLeft = Offset(w * 0.11f, h * 0.46f),
        size = Size(w * 0.78f, h * 0.39f),
        cornerRadius = CornerRadius(w * 0.05f),
    )
    // Offset viewfinder glass
    drawRoundRect(
        color = Color(0xFF2B353E),
        topLeft = Offset(w * 0.62f, h * 0.35f),
        size = Size(w * 0.16f, h * 0.08f),
        cornerRadius = CornerRadius(4f),
    )
    drawCircle(Color(0xFFD9E6EE), w * 0.018f, Offset(w * 0.66f, h * 0.38f))
    drawLensBarrel(Offset(w * 0.44f, h * 0.62f), w * 0.20f, Color(0xFFF0E6D8), Color(0xFF9C7660))
}

private fun DrawScope.drawCompactSlide(accent: Color, secondary: Color) {
    val w = size.width
    val h = size.height
    // Sleek dark slate body
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(secondary, Color(0xFF151C26))),
        topLeft = Offset(w * 0.12f, h * 0.33f),
        size = Size(w * 0.76f, h * 0.50f),
        cornerRadius = CornerRadius(w * 0.08f),
    )
    // Sliding front metallic shield
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(Color(0xFFD8D6D2), Color(0xFF8C929C))),
        topLeft = Offset(w * 0.12f, h * 0.33f),
        size = Size(w * 0.24f, h * 0.50f),
        cornerRadius = CornerRadius(w * 0.06f),
    )
    // Crimson shutter button + racing stripe
    drawRect(accent, Offset(w * 0.36f, h * 0.33f), Size(w * 0.045f, h * 0.50f))
    drawRoundRect(accent, Offset(w * 0.68f, h * 0.27f), Size(w * 0.11f, h * 0.07f), CornerRadius(6f))
    // Small flash window
    drawRoundRect(Color(0xFFF4EED8), Offset(w * 0.46f, h * 0.39f), Size(w * 0.14f, h * 0.07f), CornerRadius(4f))
    drawLensBarrel(Offset(w * 0.61f, h * 0.62f), w * 0.18f, Color(0xFFCFCFD2), Color(0xFF3E6A94))
}

private fun DrawScope.drawInstantBox(accent: Color, secondary: Color) {
    val w = size.width
    val h = size.height
    // Upper boxy cream shell
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(secondary, Color(0xFFD2C7B4))),
        topLeft = Offset(w * 0.14f, h * 0.18f),
        size = Size(w * 0.72f, h * 0.52f),
        cornerRadius = CornerRadius(w * 0.07f),
    )
    // Rainbow accent ribbon
    drawRect(Color(0xFFE06C4E), Offset(w * 0.46f, h * 0.53f), Size(w * 0.08f, h * 0.20f))
    drawRect(Color(0xFFE8B949), Offset(w * 0.49f, h * 0.53f), Size(w * 0.03f, h * 0.20f))
    drawRect(accent, Offset(w * 0.52f, h * 0.53f), Size(w * 0.03f, h * 0.20f))
    // Lower chin & ejection slot
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF423E3B), Color(0xFF201D1B))),
        topLeft = Offset(w * 0.12f, h * 0.66f),
        size = Size(w * 0.76f, h * 0.20f),
        cornerRadius = CornerRadius(w * 0.05f),
    )
    drawRect(Color(0xFF0E0D0C), Offset(w * 0.20f, h * 0.75f), Size(w * 0.60f, h * 0.045f))
    // Flash bar
    drawRoundRect(Color(0xFFF6F2E8), Offset(w * 0.22f, h * 0.24f), Size(w * 0.24f, h * 0.10f), CornerRadius(6f))
    drawCircle(accent, w * 0.055f, Offset(w * 0.73f, h * 0.56f))
    drawLensBarrel(Offset(w * 0.50f, h * 0.44f), w * 0.17f, Color(0xFF56514C), Color(0xFF4B8F96))
}

private fun DrawScope.drawDisposableFlash(accent: Color, secondary: Color) {
    val w = size.width
    val h = size.height
    // Matte dark plastic body
    drawRoundRect(
        color = Color(0xFF242423),
        topLeft = Offset(w * 0.12f, h * 0.34f),
        size = Size(w * 0.76f, h * 0.46f),
        cornerRadius = CornerRadius(w * 0.06f),
    )
    // Paper wrap label in green/amber
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(secondary, Color(0xFF234B3A))),
        topLeft = Offset(w * 0.14f, h * 0.39f),
        size = Size(w * 0.72f, h * 0.36f),
        cornerRadius = CornerRadius(w * 0.04f),
    )
    drawRect(accent, Offset(w * 0.14f, h * 0.65f), Size(w * 0.72f, h * 0.06f))
    // Winding wheel peeking at top right
    drawRoundRect(Color(0xFF3E3D3A), Offset(w * 0.70f, h * 0.28f), Size(w * 0.13f, h * 0.07f), CornerRadius(4f))
    // Big bright flash window
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFFFFDF0), Color(0xFFDCC99E))),
        topLeft = Offset(w * 0.20f, h * 0.42f),
        size = Size(w * 0.20f, h * 0.12f),
        cornerRadius = CornerRadius(5f),
    )
    // Small viewfinder
    drawRoundRect(Color(0xFF191D21), Offset(w * 0.66f, h * 0.43f), Size(w * 0.11f, h * 0.08f), CornerRadius(4f))
    drawLensBarrel(Offset(w * 0.50f, h * 0.55f), w * 0.13f, accent, Color(0xFF2D4039))
}

private fun DrawScope.drawAntiqueBox(accent: Color, secondary: Color) {
    val w = size.width
    val h = size.height
    // Top strap handle
    drawArc(
        color = Color(0xFF3D2C1C),
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(w * 0.34f, h * 0.10f),
        size = Size(w * 0.32f, h * 0.16f),
        style = Stroke(width = w * 0.038f),
    )
    // Tall upright antique box body
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(secondary, Color(0xFF241A10))),
        topLeft = Offset(w * 0.22f, h * 0.19f),
        size = Size(w * 0.56f, h * 0.67f),
        cornerRadius = CornerRadius(w * 0.04f),
    )
    // Brass corner trim
    drawRoundRect(
        color = accent,
        topLeft = Offset(w * 0.25f, h * 0.22f),
        size = Size(w * 0.50f, h * 0.61f),
        cornerRadius = CornerRadius(w * 0.03f),
        style = Stroke(width = w * 0.018f),
    )
    // Waist viewfinder plate
    drawCircle(Color(0xFF191714), w * 0.055f, Offset(w * 0.50f, h * 0.32f))
    drawCircle(accent, w * 0.055f, Offset(w * 0.50f, h * 0.32f), style = Stroke(width = w * 0.014f))
    drawLensBarrel(Offset(w * 0.50f, h * 0.61f), w * 0.16f, accent, Color(0xFF6B5335))
}

private fun DrawScope.drawNoirTlr(accent: Color, secondary: Color) {
    val w = size.width
    val h = size.height
    // Waist-level viewfinder hood
    val hood = Path().apply {
        moveTo(w * 0.28f, h * 0.24f)
        lineTo(w * 0.32f, h * 0.14f)
        lineTo(w * 0.68f, h * 0.14f)
        lineTo(w * 0.72f, h * 0.24f)
        close()
    }
    drawPath(hood, Color(0xFF26262B))
    // Upright twin-lens body
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF34343B), secondary)),
        topLeft = Offset(w * 0.24f, h * 0.22f),
        size = Size(w * 0.52f, h * 0.64f),
        cornerRadius = CornerRadius(w * 0.045f),
    )
    // Chrome edge trim
    drawRoundRect(
        color = Color(0xFFCACAD0),
        topLeft = Offset(w * 0.26f, h * 0.24f),
        size = Size(w * 0.48f, h * 0.60f),
        cornerRadius = CornerRadius(w * 0.035f),
        style = Stroke(width = w * 0.015f),
    )
    // Viewing lens (top) + taking lens (bottom)
    drawLensBarrel(Offset(w * 0.50f, h * 0.41f), w * 0.13f, Color(0xFFD2D2D8), accent)
    drawLensBarrel(Offset(w * 0.50f, h * 0.68f), w * 0.15f, Color(0xFFD2D2D8), Color(0xFF2A2B30))
}

private fun DrawScope.drawCamcorder88(accent: Color, secondary: Color) {
    val w = size.width
    val h = size.height
    // Top viewfinder stub
    drawRoundRect(Color(0xFF202329), Offset(w * 0.26f, h * 0.20f), Size(w * 0.36f, h * 0.13f), CornerRadius(6f))
    // Main VHS shoulder body
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(secondary, Color(0xFF17191E))),
        topLeft = Offset(w * 0.16f, h * 0.31f),
        size = Size(w * 0.68f, h * 0.48f),
        cornerRadius = CornerRadius(w * 0.06f),
    )
    // Retro blue side stripe
    drawRect(accent, Offset(w * 0.16f, h * 0.66f), Size(w * 0.68f, h * 0.06f))
    // Red tally REC indicator
    drawCircle(Color(0xFFE04538), w * 0.032f, Offset(w * 0.72f, h * 0.40f))
    // Side strap grip silhouette
    drawRoundRect(
        color = Color(0xFF141518),
        topLeft = Offset(w * 0.12f, h * 0.43f),
        size = Size(w * 0.12f, h * 0.30f),
        cornerRadius = CornerRadius(8f),
    )
    // Big matte lens hood
    drawLensBarrel(Offset(w * 0.52f, h * 0.52f), w * 0.20f, Color(0xFF6B707A), Color(0xFF2B4D70))
}

private fun DrawScope.drawRangefinderNight(accent: Color, secondary: Color) {
    val w = size.width
    val h = size.height
    drawRoundRect(Color(0xFF151924), Offset(w * 0.68f, h * 0.26f), Size(w * 0.13f, h * 0.07f), CornerRadius(5f))
    // Brushed gunmetal top plate
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF3E4960), secondary)),
        topLeft = Offset(w * 0.11f, h * 0.32f),
        size = Size(w * 0.78f, h * 0.16f),
        cornerRadius = CornerRadius(w * 0.05f),
    )
    // Midnight body with glowing cyan trim
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF1A2232), Color(0xFF0E131D))),
        topLeft = Offset(w * 0.11f, h * 0.45f),
        size = Size(w * 0.78f, h * 0.40f),
        cornerRadius = CornerRadius(w * 0.05f),
    )
    drawRect(accent, Offset(w * 0.11f, h * 0.45f), Size(w * 0.78f, h * 0.025f))
    drawCircle(Color(0xFFD95A96), w * 0.026f, Offset(w * 0.22f, h * 0.40f))
    drawRoundRect(Color(0xFF131822), Offset(w * 0.62f, h * 0.36f), Size(w * 0.15f, h * 0.07f), CornerRadius(4f))
    drawLensBarrel(Offset(w * 0.46f, h * 0.62f), w * 0.20f, accent, Color(0xFF285C6E))
}

private fun DrawScope.drawCompactSage(accent: Color, secondary: Color) {
    val w = size.width
    val h = size.height
    drawRoundRect(Color(0xFFE6DEC9), Offset(w * 0.70f, h * 0.28f), Size(w * 0.10f, h * 0.06f), CornerRadius(6f))
    // Soft sage shell
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(accent, secondary)),
        topLeft = Offset(w * 0.13f, h * 0.33f),
        size = Size(w * 0.74f, h * 0.50f),
        cornerRadius = CornerRadius(w * 0.10f),
    )
    // Cream vertical leather grip
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFF3ECDD), Color(0xFFD8CEBC))),
        topLeft = Offset(w * 0.13f, h * 0.33f),
        size = Size(w * 0.22f, h * 0.50f),
        cornerRadius = CornerRadius(w * 0.08f),
    )
    // Minimal flash + viewfinder pill
    drawRoundRect(Color(0xFFF8F4E8), Offset(w * 0.44f, h * 0.38f), Size(w * 0.18f, h * 0.065f), CornerRadius(6f))
    drawRoundRect(Color(0xFF243028), Offset(w * 0.67f, h * 0.38f), Size(w * 0.11f, h * 0.065f), CornerRadius(6f))
    drawLensBarrel(Offset(w * 0.58f, h * 0.62f), w * 0.18f, Color(0xFFEDE6D6), Color(0xFF476950))
}
