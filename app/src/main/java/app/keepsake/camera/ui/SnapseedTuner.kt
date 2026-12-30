package app.keepsake.camera.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatAlignRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BorderInner
import androidx.compose.material.icons.rounded.Brightness7
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.CropDin
import androidx.compose.material.icons.rounded.CropPortrait
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Deblur
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Exposure
import androidx.compose.material.icons.rounded.FilterFrames
import androidx.compose.material.icons.rounded.Flare
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.LensBlur
import androidx.compose.material.icons.rounded.LineWeight
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.RoundedCorner
import androidx.compose.material.icons.rounded.ScatterPlot
import androidx.compose.material.icons.rounded.SouthEast
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material.icons.rounded.SpaceBar
import androidx.compose.material.icons.rounded.Texture
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Tonality
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material.icons.rounded.Vignette
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import app.keepsake.camera.pipeline.AccentLineStyle
import app.keepsake.camera.pipeline.CaptionColor
import app.keepsake.camera.pipeline.DateStampColor
import app.keepsake.camera.pipeline.DateStampConfig
import app.keepsake.camera.pipeline.DateStampFormat
import app.keepsake.camera.pipeline.DateStampPosition
import app.keepsake.camera.pipeline.FrameAccentColor
import app.keepsake.camera.pipeline.FrameColor
import app.keepsake.camera.pipeline.FrameConfig
import app.keepsake.camera.pipeline.FrameStyle
import app.keepsake.camera.pipeline.LookParams
import app.keepsake.camera.pipeline.LookTweakState
import app.keepsake.camera.pipeline.TextAlignOption
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

enum class TuneTier(val label: String) {
    BASIC("Basic"),
    ADVANCED("Advanced"),
}

enum class TuneParam(
    val label: String,
    val icon: ImageVector,
    val tier: TuneTier,
    val min: Float,
    val max: Float,
    val signed: Boolean,
    val tooltip: String,
) {
    // BASIC — everyday photographic controls right up front.
    STRENGTH("Strength", Icons.Rounded.AutoFixHigh, TuneTier.BASIC, 0f, 1f, false, "Controls how strongly the camera's signature look is applied."),
    EXPOSURE("Exposure", Icons.Rounded.Exposure, TuneTier.BASIC, -1f, 1f, true, "Brightens or darkens the whole photo with smooth highlight roll-off."),
    CONTRAST("Contrast", Icons.Rounded.Contrast, TuneTier.BASIC, -1f, 1f, true, "Shapes light and dark separation using a filmic S-curve."),
    HIGHLIGHTS("Highlights", Icons.Rounded.WbSunny, TuneTier.BASIC, -1f, 1f, true, "Recovers bright skies or lifts luminous areas without touching shadows."),
    SHADOWS("Shadows", Icons.Rounded.Tonality, TuneTier.BASIC, -1f, 1f, true, "Lifts dark details or deepens moody shadows."),
    SATURATION("Color", Icons.Rounded.Palette, TuneTier.BASIC, -1f, 1f, true, "Adjusts overall color richness all the way down to black and white."),
    TEMPERATURE("Warmth", Icons.Rounded.Thermostat, TuneTier.BASIC, -1f, 1f, true, "Shifts colors warmer (golden amber) or cooler (crisp blue)."),
    FADE("Fade", Icons.Rounded.Opacity, TuneTier.BASIC, 0f, 1f, false, "Lifts pure blacks for a soft, matte vintage print look."),
    GRAIN("Grain", Icons.Rounded.Grain, TuneTier.BASIC, 0f, 1f, false, "Adds organic film grain texture — dial freely on any camera."),
    VIGNETTE("Vignette", Icons.Rounded.Vignette, TuneTier.BASIC, 0f, 1f, false, "Darkens the edges softly to draw attention toward the center."),

    // ADVANCED — fine color, lens, texture & VHS controls.
    TINT("Tint", Icons.Rounded.WbTwilight, TuneTier.ADVANCED, -1f, 1f, true, "Balances green (negative) vs magenta (positive) tones."),
    VIBRANCE("Vibrance", Icons.Rounded.AutoAwesome, TuneTier.ADVANCED, -1f, 1f, true, "Boosts muted colors more than already-rich skin tones."),
    SHARPNESS("Sharp", Icons.Rounded.Deblur, TuneTier.ADVANCED, 0f, 1f, false, "Enhances crisp edge detail and micro-contrast."),
    GRAIN_SIZE("Grain size", Icons.Rounded.LensBlur, TuneTier.ADVANCED, 0f, 1f, false, "Switches film grain from ultra-fine micro-texture to chunky vintage clumps."),
    BLOOM("Bloom", Icons.Rounded.Flare, TuneTier.ADVANCED, 0f, 1f, false, "Adds warm film halation glow around bright highlights and lamps."),
    SOFT_BLUR("Soft", Icons.Rounded.BlurOn, TuneTier.ADVANCED, 0f, 1f, false, "Creates dreamy vintage lens diffusion across the image."),
    CHROMATIC("Shift", Icons.Rounded.Gradient, TuneTier.ADVANCED, 0f, 1f, false, "Adds radial red/blue lens fringing toward the corners."),
    LIGHT_LEAK("Leaks", Icons.Rounded.Brightness7, TuneTier.ADVANCED, 0f, 1f, false, "Burns warm amber-crimson light leaks across the frame edges."),
    DUST("Dust", Icons.Rounded.ScatterPlot, TuneTier.ADVANCED, 0f, 1f, false, "Sprinkles bright and dark analog dust specks across the film."),
    SCRATCHES("Wear", Icons.Rounded.Texture, TuneTier.ADVANCED, 0f, 1f, false, "Adds vertical silver film scratches like an old negative."),
    SCANLINES("Scanlines", Icons.Rounded.Tv, TuneTier.ADVANCED, 0f, 1f, false, "Overlays horizontal analog CRT/VHS scanlines."),
    CHROMA_BLEED("Bleed", Icons.Rounded.ViewColumn, TuneTier.ADVANCED, 0f, 1f, false, "Smears horizontal RGB color channels like worn magnetic tape."),
    LINE_JITTER("Jitter", Icons.Rounded.Waves, TuneTier.ADVANCED, 0f, 1f, false, "Adds subtle horizontal wobble and tracking drift across lines."),
    FLASH_LOOK("Flash", Icons.Rounded.FlashOn, TuneTier.ADVANCED, 0f, 1f, false, "Brightens the center with punchy falloff like a direct camera flash."),
    ;

    val span: Float get() = max - min

    fun read(base: LookParams, intensity: Float, tweaks: LookTweakState): Float = when (this) {
        STRENGTH -> intensity
        EXPOSURE -> tweaks.exposure
        CONTRAST -> tweaks.contrast
        HIGHLIGHTS -> tweaks.highlights
        SHADOWS -> tweaks.shadows
        SATURATION -> tweaks.saturation
        VIBRANCE -> tweaks.vibrance
        TEMPERATURE -> tweaks.temperature
        TINT -> tweaks.tint
        SHARPNESS -> tweaks.sharpness
        FADE -> tweaks.fade
        GRAIN -> tweaks.grainOverride ?: (base.grain * intensity)
        GRAIN_SIZE -> tweaks.grainSizeOverride ?: base.grainSize
        VIGNETTE -> tweaks.vignetteOverride ?: (base.vignette * intensity)
        BLOOM -> tweaks.bloomOverride ?: (base.bloom * intensity)
        SOFT_BLUR -> tweaks.softBlurOverride ?: (base.softBlur * intensity)
        CHROMATIC -> tweaks.chromaticAberrationOverride ?: (base.chromaticAberration * intensity)
        LIGHT_LEAK -> tweaks.lightLeakOverride ?: (base.lightLeak * intensity)
        DUST -> tweaks.dustOverride ?: (base.dust * intensity)
        SCRATCHES -> tweaks.scratchesOverride ?: (base.scratches * intensity)
        SCANLINES -> tweaks.scanlinesOverride ?: (base.scanlines * intensity)
        CHROMA_BLEED -> tweaks.chromaBleedOverride ?: (base.chromaBleed * intensity)
        LINE_JITTER -> tweaks.lineJitterOverride ?: (base.lineJitter * intensity)
        FLASH_LOOK -> tweaks.flashLookOverride ?: (base.flashLook * intensity)
    }

    fun write(newValue: Float, intensity: Float, tweaks: LookTweakState): Pair<Float, LookTweakState> {
        val v = newValue.coerceIn(min, max)
        return when (this) {
            STRENGTH -> v to tweaks
            EXPOSURE -> intensity to tweaks.copy(exposure = v)
            CONTRAST -> intensity to tweaks.copy(contrast = v)
            HIGHLIGHTS -> intensity to tweaks.copy(highlights = v)
            SHADOWS -> intensity to tweaks.copy(shadows = v)
            SATURATION -> intensity to tweaks.copy(saturation = v)
            VIBRANCE -> intensity to tweaks.copy(vibrance = v)
            TEMPERATURE -> intensity to tweaks.copy(temperature = v)
            TINT -> intensity to tweaks.copy(tint = v)
            SHARPNESS -> intensity to tweaks.copy(sharpness = v)
            FADE -> intensity to tweaks.copy(fade = v)
            GRAIN -> intensity to tweaks.copy(grainOverride = v)
            GRAIN_SIZE -> intensity to tweaks.copy(grainSizeOverride = v)
            VIGNETTE -> intensity to tweaks.copy(vignetteOverride = v)
            BLOOM -> intensity to tweaks.copy(bloomOverride = v)
            SOFT_BLUR -> intensity to tweaks.copy(softBlurOverride = v)
            CHROMATIC -> intensity to tweaks.copy(chromaticAberrationOverride = v)
            LIGHT_LEAK -> intensity to tweaks.copy(lightLeakOverride = v)
            DUST -> intensity to tweaks.copy(dustOverride = v)
            SCRATCHES -> intensity to tweaks.copy(scratchesOverride = v)
            SCANLINES -> intensity to tweaks.copy(scanlinesOverride = v)
            CHROMA_BLEED -> intensity to tweaks.copy(chromaBleedOverride = v)
            LINE_JITTER -> intensity to tweaks.copy(lineJitterOverride = v)
            FLASH_LOOK -> intensity to tweaks.copy(flashLookOverride = v)
        }
    }

    fun isModified(base: LookParams, intensity: Float, tweaks: LookTweakState): Boolean = when (this) {
        STRENGTH -> abs(intensity - 1f) > 0.02f
        EXPOSURE -> abs(tweaks.exposure) > 0.02f
        CONTRAST -> abs(tweaks.contrast) > 0.02f
        HIGHLIGHTS -> abs(tweaks.highlights) > 0.02f
        SHADOWS -> abs(tweaks.shadows) > 0.02f
        SATURATION -> abs(tweaks.saturation) > 0.02f
        VIBRANCE -> abs(tweaks.vibrance) > 0.02f
        TEMPERATURE -> abs(tweaks.temperature) > 0.02f
        TINT -> abs(tweaks.tint) > 0.02f
        SHARPNESS -> abs(tweaks.sharpness) > 0.02f
        FADE -> abs(tweaks.fade) > 0.02f
        GRAIN -> tweaks.grainOverride != null && abs(tweaks.grainOverride - base.grain * intensity) > 0.02f
        GRAIN_SIZE -> tweaks.grainSizeOverride != null && abs(tweaks.grainSizeOverride - base.grainSize) > 0.02f
        VIGNETTE -> tweaks.vignetteOverride != null && abs(tweaks.vignetteOverride - base.vignette * intensity) > 0.02f
        BLOOM -> tweaks.bloomOverride != null && abs(tweaks.bloomOverride - base.bloom * intensity) > 0.02f
        SOFT_BLUR -> tweaks.softBlurOverride != null && abs(tweaks.softBlurOverride - base.softBlur * intensity) > 0.02f
        CHROMATIC -> tweaks.chromaticAberrationOverride != null && abs(tweaks.chromaticAberrationOverride - base.chromaticAberration * intensity) > 0.02f
        LIGHT_LEAK -> tweaks.lightLeakOverride != null && abs(tweaks.lightLeakOverride - base.lightLeak * intensity) > 0.02f
        DUST -> tweaks.dustOverride != null && abs(tweaks.dustOverride - base.dust * intensity) > 0.02f
        SCRATCHES -> tweaks.scratchesOverride != null && abs(tweaks.scratchesOverride - base.scratches * intensity) > 0.02f
        SCANLINES -> tweaks.scanlinesOverride != null && abs(tweaks.scanlinesOverride - base.scanlines * intensity) > 0.02f
        CHROMA_BLEED -> tweaks.chromaBleedOverride != null && abs(tweaks.chromaBleedOverride - base.chromaBleed * intensity) > 0.02f
        LINE_JITTER -> tweaks.lineJitterOverride != null && abs(tweaks.lineJitterOverride - base.lineJitter * intensity) > 0.02f
        FLASH_LOOK -> tweaks.flashLookOverride != null && abs(tweaks.flashLookOverride - base.flashLook * intensity) > 0.02f
    }

    fun formatValue(value: Float): String {
        val pct = (value * 100).roundToInt()
        return if (signed && pct > 0) "+$pct" else "$pct"
    }

    fun normalized(value: Float): Float = ((value - min) / span).coerceIn(0f, 1f)

    companion object {
        val basic: List<TuneParam> = entries.filter { it.tier == TuneTier.BASIC }
        val advanced: List<TuneParam> = entries.filter { it.tier == TuneTier.ADVANCED }
    }
}

enum class TuneDockTab {
    DIAL,
    FRAME,
    DATE,
}

/**
 * Wraps the photo/viewfinder to enable Snapseed-style gestures:
 * - Drag UP/DOWN anywhere to pick a tool (floating menu shows icons + labels + values).
 * - Drag LEFT/RIGHT anywhere to adjust smoothly with haptic ticks at steps & zero.
 * - Press & hold without dragging for before/after preview (when [onHoldBeforeAfter] is set).
 */
@Composable
fun SnapseedGestureOverlay(
    tuningActive: Boolean,
    activeParam: TuneParam,
    baseParams: LookParams,
    intensity: Float,
    tweaks: LookTweakState,
    accentColor: Color,
    onSelectParam: (TuneParam) -> Unit,
    onValueChange: (TuneParam, Float) -> Unit,
    onHoldBeforeAfter: ((Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val rowStepPx = with(density) { 42.dp.toPx() }
    val touchSlop = with(density) { 10.dp.toPx() }

    val latestTuningActive by rememberUpdatedState(tuningActive)
    val latestParam by rememberUpdatedState(activeParam)
    val latestBase by rememberUpdatedState(baseParams)
    val latestIntensity by rememberUpdatedState(intensity)
    val latestTweaks by rememberUpdatedState(tweaks)
    val latestOnSelect by rememberUpdatedState(onSelectParam)
    val latestOnValue by rememberUpdatedState(onValueChange)
    val latestBeforeAfter by rememberUpdatedState(onHoldBeforeAfter)

    var showParamMenu by remember { mutableStateOf(false) }
    var isAdjustingHorizontally by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                var dragMode = 0 // 0 = undecided, 1 = horizontal, 2 = vertical
                var accumX = 0f
                var accumY = 0f
                var startVal = 0f
                var startParamIndex = 0
                var lastStepTick = 0
                var crossedZero = false
                var holdingOriginal = false

                val params = TuneParam.entries
                var pointerUp = false
                while (!pointerUp) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) {
                        pointerUp = true
                        if (holdingOriginal) {
                            latestBeforeAfter?.invoke(false)
                            holdingOriginal = false
                        }
                        if (dragMode == 2) showParamMenu = false
                        if (dragMode == 1) isAdjustingHorizontally = false
                        break
                    }

                    val delta = change.positionChange()
                    accumX += delta.x
                    accumY += delta.y

                    if (!latestTuningActive) {
                        if (!holdingOriginal && abs(accumX) < touchSlop && abs(accumY) < touchSlop) {
                            if (change.uptimeMillis - down.uptimeMillis > 140L) {
                                latestBeforeAfter?.invoke(true)
                                holdingOriginal = true
                            }
                        } else if (holdingOriginal && (abs(accumX) > touchSlop || abs(accumY) > touchSlop)) {
                            latestBeforeAfter?.invoke(false)
                            holdingOriginal = false
                        }
                        continue
                    }

                    if (dragMode == 0) {
                        if (abs(accumX) > touchSlop || abs(accumY) > touchSlop) {
                            if (abs(accumX) >= abs(accumY)) {
                                dragMode = 1
                                startVal = latestParam.read(latestBase, latestIntensity, latestTweaks)
                                lastStepTick = (startVal * 10f).roundToInt()
                                crossedZero = false
                                isAdjustingHorizontally = true
                            } else {
                                dragMode = 2
                                startParamIndex = params.indexOf(latestParam)
                                showParamMenu = true
                            }
                            change.consume()
                        } else if (latestBeforeAfter != null &&
                            !holdingOriginal &&
                            change.uptimeMillis - down.uptimeMillis > 260L
                        ) {
                            latestBeforeAfter?.invoke(true)
                            holdingOriginal = true
                        }
                    } else if (dragMode == 1) {
                        if (holdingOriginal) {
                            latestBeforeAfter?.invoke(false)
                            holdingOriginal = false
                        }
                        change.consume()
                        val widthPx = size.width.coerceAtLeast(300).toFloat()
                        val nextRaw = startVal + (accumX / (widthPx * 0.78f)) * latestParam.span
                        val clamped = nextRaw.coerceIn(latestParam.min, latestParam.max)
                        val tick = (clamped * 10f).roundToInt()
                        if (latestParam.signed && abs(clamped) < 0.025f && !crossedZero) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            crossedZero = true
                        } else {
                            if (abs(clamped) > 0.06f) crossedZero = false
                            if (tick != lastStepTick) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                lastStepTick = tick
                            }
                        }
                        latestOnValue(latestParam, clamped)
                    } else if (dragMode == 2) {
                        if (holdingOriginal) {
                            latestBeforeAfter?.invoke(false)
                            holdingOriginal = false
                        }
                        change.consume()
                        val steps = (-accumY / rowStepPx).roundToInt()
                        val nextIdx = (startParamIndex + steps).coerceIn(0, params.lastIndex)
                        val candidate = params[nextIdx]
                        if (candidate != latestParam) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            latestOnSelect(candidate)
                        }
                    }
                }
                if (holdingOriginal) latestBeforeAfter?.invoke(false)
                showParamMenu = false
                isAdjustingHorizontally = false
            }
        },
    ) {
        // Ultra-slim M3 top pill readout while tuning.
        AnimatedVisibility(
            visible = tuningActive,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            val valNow = activeParam.read(baseParams, intensity, tweaks)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xB8181310), RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = activeParam.icon,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "${activeParam.label} (${activeParam.tier.label})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFF5EBDD),
                        )
                    }
                    Text(
                        text = activeParam.formatValue(valNow),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                    )
                }
                M3ProgressTrack(
                    param = activeParam,
                    value = valNow,
                    accentColor = accentColor,
                    modifier = Modifier.fillMaxWidth().height(8.dp),
                )
            }
        }

        // Snapseed floating vertical picker — shown ONLY while dragging vertically.
        AnimatedVisibility(
            visible = showParamMenu,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center),
        ) {
            val activeIdx = TuneParam.entries.indexOf(activeParam)
            val start = (activeIdx - 2).coerceAtLeast(0)
            val end = (start + 5).coerceAtMost(TuneParam.entries.size)
            Column(
                modifier = Modifier
                    .width(232.dp)
                    .background(Color(0xDC181310), RoundedCornerShape(18.dp))
                    .border(1.dp, Color(0x33F5EBDD), RoundedCornerShape(18.dp))
                    .padding(vertical = 8.dp),
            ) {
                TuneParam.entries.subList(start, end).forEach { param ->
                    val selected = param == activeParam
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (selected) accentColor.copy(alpha = 0.25f) else Color.Transparent)
                            .padding(horizontal = 16.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = param.icon,
                                contentDescription = null,
                                tint = if (selected) accentColor else Color(0x99E5D8C6),
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = param.label,
                                color = if (selected) Color(0xFFFFF8EC) else Color(0xB8E5D8C6),
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                fontSize = if (selected) 15.sp else 13.sp,
                            )
                        }
                        Text(
                            text = param.formatValue(param.read(baseParams, intensity, tweaks)),
                            fontFamily = FontFamily.Monospace,
                            color = if (selected) accentColor else Color(0x99CBBBA5),
                            fontSize = 12.sp,
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = tuningActive && !showParamMenu && !isAdjustingHorizontally,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp),
        ) {
            Text(
                text = "\u2195 tool  \u00B7  \u2194 adjust  \u00B7  hold icon for info",
                fontSize = 10.sp,
                color = Color(0xDDF5EBDD),
                modifier = Modifier
                    .background(Color(0x8816120F), RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 3.dp),
            )
        }
    }
}

@Composable
private fun M3ProgressTrack(
    param: TuneParam,
    value: Float,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val cy = size.height / 2f
        val trackH = size.height * 0.52f
        val norm = param.normalized(value)
        val zeroNorm = param.normalized(0f)

        drawRoundRect(
            color = Color(0x44F5EBDD),
            topLeft = Offset(0f, cy - trackH / 2f),
            size = Size(size.width, trackH),
            cornerRadius = CornerRadius(trackH / 2f),
        )
        val startX = if (param.signed) size.width * zeroNorm else 0f
        val endX = size.width * norm
        val left = minOf(startX, endX)
        val width = abs(endX - startX)
        if (width > 1f) {
            drawRoundRect(
                color = accentColor,
                topLeft = Offset(left, cy - trackH / 2f),
                size = Size(width, trackH),
                cornerRadius = CornerRadius(trackH / 2f),
            )
        }
        if (param.signed) {
            val zx = size.width * zeroNorm
            drawCircle(
                color = Color(0xFFFFF8EC).copy(alpha = 0.85f),
                radius = trackH * 0.55f,
                center = Offset(zx, cy),
            )
        }
        drawCircle(
            color = Color(0xFFFFF8EC),
            radius = size.height * 0.5f,
            center = Offset(endX, cy),
        )
    }
}

/**
 * Clean Material 3 slider supporting direct tap-to-jump and drag scrubbing.
 * For signed parameters, zero sits in the center and active track fills outward symmetrically.
 */
@Composable
fun MaterialCenteredSlider(
    param: TuneParam,
    value: Float,
    accentColor: Color,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    MaterialRangeSlider(
        value = value,
        min = param.min,
        max = param.max,
        signed = param.signed,
        accentColor = accentColor,
        onValueChange = onValueChange,
        modifier = modifier,
    )
}

@Composable
fun MaterialRangeSlider(
    value: Float,
    min: Float,
    max: Float,
    signed: Boolean,
    accentColor: Color,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val horizontalPadPx = with(density) { 14.dp.toPx() }
    val span = (max - min).coerceAtLeast(0.0001f)
    val latestOnChange by rememberUpdatedState(onValueChange)
    var isDragging by remember { mutableStateOf(false) }

    fun valueForX(x: Float, widthPx: Float): Float {
        val usable = (widthPx - horizontalPadPx * 2f).coerceAtLeast(1f)
        val frac = ((x - horizontalPadPx) / usable).coerceIn(0f, 1f)
        val raw = min + frac * span
        return if (signed && abs(raw) < span * 0.025f) 0f else raw
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(42.dp)
            .pointerInput(min, max, signed) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    isDragging = true
                    var lastZero = abs(value) < 0.01f
                    var lastTick = ((value - min) / span * 20f).roundToInt()

                    val initial = valueForX(down.position.x, size.width.toFloat())
                    if (signed && initial == 0f && !lastZero) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        lastZero = true
                    }
                    latestOnChange(initial)
                    down.consume()

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        change.consume()
                        val next = valueForX(change.position.x, size.width.toFloat())
                        if (signed && next == 0f && !lastZero) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            lastZero = true
                        } else {
                            if (abs(next) > span * 0.04f) lastZero = false
                            val tick = ((next - min) / span * 20f).roundToInt()
                            if (tick != lastTick) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                lastTick = tick
                            }
                        }
                        latestOnChange(next)
                    }
                    isDragging = false
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val usable = (size.width - horizontalPadPx * 2f).coerceAtLeast(1f)
            val cy = size.height / 2f
            val trackH = 10.dp.toPx()
            val norm = ((value - min) / span).coerceIn(0f, 1f)
            val zeroNorm = ((0f - min) / span).coerceIn(0f, 1f)

            val trackStartX = horizontalPadPx
            val trackEndX = size.width - horizontalPadPx
            val thumbX = trackStartX + usable * norm
            val zeroX = trackStartX + usable * zeroNorm

            drawRoundRect(
                color = Color(0x38F5EBDD),
                topLeft = Offset(trackStartX, cy - trackH / 2f),
                size = Size(trackEndX - trackStartX, trackH),
                cornerRadius = CornerRadius(trackH / 2f),
            )

            val fillStart = if (signed) minOf(zeroX, thumbX) else trackStartX
            val fillWidth = if (signed) abs(thumbX - zeroX) else (thumbX - trackStartX)
            if (fillWidth > 1f) {
                drawRoundRect(
                    color = accentColor,
                    topLeft = Offset(fillStart, cy - trackH / 2f),
                    size = Size(fillWidth, trackH),
                    cornerRadius = CornerRadius(trackH / 2f),
                )
            }

            if (signed) {
                drawCircle(
                    color = Color(0xFFF5EBDD).copy(alpha = 0.85f),
                    radius = 2.6.dp.toPx(),
                    center = Offset(zeroX, cy),
                )
            }

            drawCircle(color = Color(0xFFF5EBDD).copy(alpha = 0.45f), radius = 2.dp.toPx(), center = Offset(trackStartX + 4.dp.toPx(), cy))
            drawCircle(color = Color(0xFFF5EBDD).copy(alpha = 0.45f), radius = 2.dp.toPx(), center = Offset(trackEndX - 4.dp.toPx(), cy))

            val thumbW = if (isDragging) 6.dp.toPx() else 5.dp.toPx()
            val thumbH = if (isDragging) 28.dp.toPx() else 24.dp.toPx()
            if (isDragging) {
                drawCircle(color = accentColor.copy(alpha = 0.24f), radius = 20.dp.toPx(), center = Offset(thumbX, cy))
            }
            drawRoundRect(
                color = Color(0xFF1F1915),
                topLeft = Offset(thumbX - (thumbW + 5.dp.toPx()) / 2f, cy - (thumbH + 2.dp.toPx()) / 2f),
                size = Size(thumbW + 5.dp.toPx(), thumbH + 2.dp.toPx()),
                cornerRadius = CornerRadius((thumbW + 5.dp.toPx()) / 2f),
            )
            drawRoundRect(
                color = accentColor,
                topLeft = Offset(thumbX - thumbW / 2f, cy - thumbH / 2f),
                size = Size(thumbW, thumbH),
                cornerRadius = CornerRadius(thumbW / 2f),
            )
        }
    }
}

private enum class FrameSubTab(val label: String) {
    LOOK("Look"),
    SIZE("Size"),
    TEXTURE("Texture"),
    TEXT("Text"),
}

private enum class DateSubTab(val label: String) {
    STYLE("Style"),
    FONT("Font"),
    TUNE("Tune"),
}

private enum class FrameSliderKind(val label: String, val min: Float, val max: Float, val isPercent: Boolean, val tooltip: String) {
    WIDTH("Width", 0.02f, 0.18f, true, "Adjusts the thickness of the border around your photo."),
    CHIN("Chin", 1.0f, 4.5f, false, "Adds weighted bottom margin — works on every frame style."),
    RADIUS("Corners", 0.0f, 0.14f, true, "Rounds the inner photo corners from razor-sharp to pill-soft."),
    OPACITY("Opacity", 0.25f, 1.0f, true, "Blends the paper border softly against the dark backdrop."),
    SHADOW("Shadow", 0.0f, 1.0f, true, "Controls recessed well depth shadow inside the photo opening."),
}

private enum class TextureSliderKind(val label: String) {
    PAPER("Paper grain"),
    LINE("Line weight"),
}

private enum class DateSliderKind(val label: String, val icon: ImageVector, val min: Float, val max: Float) {
    SIZE("Size", Icons.Rounded.FormatSize, 0.6f, 1.8f),
    GLOW("Glow", Icons.Rounded.Flare, 0f, 1f),
    OPACITY("Opacity", Icons.Rounded.Opacity, 0.3f, 1f),
    SPACING("Spacing", Icons.Rounded.SpaceBar, 0f, 0.3f),
}

private data class TooltipData(
    val title: String,
    val body: String,
    val isHolding: Boolean = false,
)

/**
 * Compact Snapseed-style bottom dock featuring:
 * - Basic / Advanced toggle split so everyday controls stay effortless.
 * - Floating high-z-index tooltips that show while held + ~2s after release without shifting layout.
 * - Full editable Frame builder (style, shape, details, film markings, paper texture, caption + fonts).
 * - Rich Date stamp editor (format, custom text, fonts via Google Fonts / local import, size, glow, opacity, spacing).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SnapseedBottomDock(
    accentHex: Long,
    activeParam: TuneParam,
    baseParams: LookParams,
    intensity: Float,
    tweaks: LookTweakState,
    dateStamp: DateStampConfig,
    onSelectParam: (TuneParam) -> Unit,
    onValueChange: (TuneParam, Float) -> Unit,
    onTweaksChange: (LookTweakState) -> Unit,
    onDateStampChange: (DateStampConfig) -> Unit,
    onReset: () -> Unit,
    onSavePreset: (name: String, accentHex: Long) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accentColor = Color(accentHex)
    val density = LocalDensity.current
    var activeTab by remember { mutableStateOf(TuneDockTab.DIAL) }
    var activeTier by remember { mutableStateOf(activeParam.tier) }
    var frameSubTab by remember { mutableStateOf(FrameSubTab.LOOK) }
    var frameSlider by remember { mutableStateOf(FrameSliderKind.WIDTH) }
    var textureSlider by remember { mutableStateOf(TextureSliderKind.PAPER) }
    var dateSubTab by remember { mutableStateOf(DateSubTab.STYLE) }
    var dateSlider by remember { mutableStateOf(DateSliderKind.SIZE) }

    var showSaveDialog by remember { mutableStateOf(false) }
    var showDateTextDialog by remember { mutableStateOf(false) }
    var showCaptionDialog by remember { mutableStateOf(false) }
    var showFilmMarkingDialog by remember { mutableStateOf(false) }
    var showDateFontSheet by remember { mutableStateOf(false) }
    var showCaptionFontSheet by remember { mutableStateOf(false) }

    var tooltip by remember { mutableStateOf<TooltipData?>(null) }
    var tooltipKey by remember { mutableIntStateOf(0) }

    val activeFrame = tweaks.frameOverride ?: baseParams.frame

    fun showTooltip(title: String, body: String, isHolding: Boolean = false) {
        tooltip = TooltipData(title, body, isHolding)
        tooltipKey++
    }

    // Auto-dismiss ~2 seconds after release (never dismiss while user is still holding).
    LaunchedEffect(tooltipKey, tooltip?.isHolding) {
        val current = tooltip ?: return@LaunchedEffect
        if (!current.isHolding) {
            delay(2000)
            tooltip = null
        }
    }

    LaunchedEffect(activeParam) {
        activeTier = activeParam.tier
    }

    Box(modifier = modifier.fillMaxWidth()) {
        // Floating high-z-index tooltip overlay: zero layout shift!
        tooltip?.let { data ->
            val offsetYPx = with(density) { (-68).dp.roundToPx() }
            Popup(
                alignment = Alignment.TopCenter,
                offset = IntOffset(0, offsetYPx),
                onDismissRequest = { tooltip = null },
                properties = PopupProperties(focusable = false, clippingEnabled = false),
            ) {
                Row(
                    modifier = Modifier
                        .widthIn(min = 180.dp, max = 330.dp)
                        .shadow(14.dp, RoundedCornerShape(14.dp))
                        .background(Color(0xF02B221B), RoundedCornerShape(14.dp))
                        .border(1.dp, accentColor.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                        .clickable { tooltip = null }
                        .padding(horizontal = 13.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp),
                    )
                    Column {
                        Text(data.title, color = Color(0xFFFFF4E2), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(data.body, color = Color(0xFFE0D2BD), fontSize = 11.sp, lineHeight = 14.sp)
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF211A15), RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            when (activeTab) {
                TuneDockTab.DIAL -> {
                    val curVal = activeParam.read(baseParams, intensity, tweaks)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.clickable {
                                showTooltip(activeParam.label, activeParam.tooltip, isHolding = false)
                            },
                        ) {
                            Icon(activeParam.icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
                            Text(activeParam.label, color = Color(0xFFF5EBDD), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = activeParam.formatValue(curVal),
                                fontFamily = FontFamily.Monospace,
                                color = accentColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Icon(Icons.Rounded.Info, contentDescription = "Info", tint = Color(0x99CBBBA5), modifier = Modifier.size(14.dp))
                        }

                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0x22FFFFFF))
                                .padding(2.dp),
                        ) {
                            TuneTier.entries.forEach { tier ->
                                val selected = activeTier == tier
                                Text(
                                    text = tier.label,
                                    fontSize = 10.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (selected) Color(0xFF1A1512) else Color(0xFFD6C7B2),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) accentColor else Color.Transparent)
                                        .clickable {
                                            activeTier = tier
                                            val list = if (tier == TuneTier.BASIC) TuneParam.basic else TuneParam.advanced
                                            if (activeParam !in list) onSelectParam(list.first())
                                        }
                                        .padding(horizontal = 9.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }

                    MaterialCenteredSlider(
                        param = activeParam,
                        value = curVal,
                        accentColor = accentColor,
                        onValueChange = { onValueChange(activeParam, it) },
                    )

                    val visibleTools = if (activeTier == TuneTier.BASIC) TuneParam.basic else TuneParam.advanced
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        visibleTools.forEach { param ->
                            IconToolButton(
                                icon = param.icon,
                                label = param.label,
                                selected = param == activeParam,
                                modified = param.isModified(baseParams, intensity, tweaks),
                                accentColor = accentColor,
                                onClick = { onSelectParam(param) },
                                onHoldChange = { holding ->
                                    if (holding) {
                                        showTooltip(param.label, param.tooltip, isHolding = true)
                                    } else {
                                        tooltip = tooltip?.copy(isHolding = false)
                                    }
                                },
                            )
                        }
                    }
                }

                TuneDockTab.FRAME -> {
                    // Clean header + 4 clear pills (Look / Size / Texture / Text)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (activeFrame.style == FrameStyle.NONE) "Frame" else "${activeFrame.style.label} frame",
                            color = Color(0xFFF5EBDD),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (activeFrame.style != FrameStyle.NONE) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0x22FFFFFF))
                                    .padding(2.dp),
                            ) {
                                FrameSubTab.entries.forEach { sub ->
                                    val sel = frameSubTab == sub
                                    Text(
                                        text = sub.label,
                                        fontSize = 10.sp,
                                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                                        color = if (sel) Color(0xFF1A1512) else Color(0xFFD6C7B2),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (sel) accentColor else Color.Transparent)
                                            .clickable { frameSubTab = sub }
                                            .padding(horizontal = 9.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }

                    when (if (activeFrame.style == FrameStyle.NONE) FrameSubTab.LOOK else frameSubTab) {
                        FrameSubTab.LOOK -> {
                            // Row 1: Visual miniature thumbnails showing real proportions of each frame style.
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                FrameStyle.entries.forEach { style ->
                                    val desc = when (style) {
                                        FrameStyle.NONE -> "No border around your photo."
                                        FrameStyle.INSTANT -> "Polaroid print with thick bottom chin & recessed well shadow."
                                        FrameStyle.FILM_BORDER -> "35mm film strip with sprocket perforations, rails & rebate text."
                                        FrameStyle.MATTE -> "Museum gallery mat with wide 3D beveled inner edge."
                                        FrameStyle.FINE_LINE -> "Minimal editorial print with outer rule & corner L-ticks."
                                        FrameStyle.ROUNDED -> "Sculpted rounded vintage mount with soft drop shadow."
                                    }
                                    FrameStyleSwatch(
                                        style = style,
                                        paperColor = Color(activeFrame.color.argb),
                                        selected = activeFrame.style == style,
                                        accentColor = accentColor,
                                        onClick = {
                                            val nextRadius = if (style == FrameStyle.ROUNDED && activeFrame.cornerRadius < 0.015f) {
                                                0.07f
                                            } else {
                                                activeFrame.cornerRadius
                                            }
                                            onTweaksChange(
                                                tweaks.copy(
                                                    frameOverride = activeFrame.copy(
                                                        style = style,
                                                        cornerRadius = nextRadius,
                                                    ),
                                                ),
                                            )
                                        },
                                        onHoldChange = { holding ->
                                            if (holding) showTooltip("${style.label} frame", desc, true)
                                            else tooltip = tooltip?.copy(isHolding = false)
                                        },
                                    )
                                }
                            }

                            // Row 2: Paper colors ALWAYS visible (never buried behind scrolling styles!).
                            if (activeFrame.style != FrameStyle.NONE) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    FrameColor.entries.forEach { color ->
                                        ColorDotSwatch(
                                            label = color.label,
                                            color = Color(color.argb),
                                            selected = activeFrame.color == color,
                                            accentColor = accentColor,
                                            onClick = {
                                                onTweaksChange(tweaks.copy(frameOverride = activeFrame.copy(color = color)))
                                            },
                                        )
                                    }
                                }
                            }

                            // Contextual Film controls shown directly under Look when Film is active.
                            if (activeFrame.style == FrameStyle.FILM_BORDER) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    ToggleChip(
                                        icon = Icons.Rounded.ViewColumn,
                                        label = "Holes",
                                        selected = activeFrame.sprocketHoles,
                                        accentColor = accentColor,
                                        onClick = {
                                            onTweaksChange(tweaks.copy(frameOverride = activeFrame.copy(sprocketHoles = !activeFrame.sprocketHoles)))
                                        },
                                    )
                                    ToggleChip(
                                        icon = Icons.Rounded.Label,
                                        label = "Rebate",
                                        selected = activeFrame.filmMarkings,
                                        accentColor = accentColor,
                                        onClick = {
                                            onTweaksChange(tweaks.copy(frameOverride = activeFrame.copy(filmMarkings = !activeFrame.filmMarkings)))
                                        },
                                    )
                                    ToggleChip(
                                        icon = Icons.Rounded.Edit,
                                        label = "${activeFrame.filmEdgeText.take(10)} · ${activeFrame.filmFrameNumber}",
                                        selected = false,
                                        accentColor = accentColor,
                                        onClick = { showFilmMarkingDialog = true },
                                    )
                                }
                            }
                        }

                        FrameSubTab.SIZE -> {
                            val currentVal = when (frameSlider) {
                                FrameSliderKind.WIDTH -> activeFrame.thickness
                                FrameSliderKind.CHIN -> activeFrame.bottomChinRatio
                                FrameSliderKind.RADIUS -> activeFrame.cornerRadius
                                FrameSliderKind.OPACITY -> activeFrame.borderOpacity
                                FrameSliderKind.SHADOW -> activeFrame.innerShadow
                            }
                            val readout = if (frameSlider.isPercent) {
                                "${(currentVal * 100).roundToInt()}%"
                            } else {
                                String.format("%.1fx", currentVal)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    FrameSliderKind.entries.forEach { kind ->
                                        val sel = frameSlider == kind
                                        Text(
                                            text = kind.label,
                                            fontSize = 11.sp,
                                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                                            color = if (sel) Color(0xFF1A1512) else Color(0xFFD6C7B2),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (sel) accentColor else Color(0x1EFFFFFF))
                                                .tapAndHoldTooltip(
                                                    onClick = { frameSlider = kind },
                                                    onHoldChange = { h ->
                                                        if (h) showTooltip(kind.label, kind.tooltip, true)
                                                        else tooltip = tooltip?.copy(isHolding = false)
                                                    },
                                                    onLongHaptic = {},
                                                )
                                                .padding(horizontal = 10.dp, vertical = 5.dp),
                                        )
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(readout, fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = accentColor, fontWeight = FontWeight.Bold)
                            }
                            MaterialRangeSlider(
                                value = currentVal,
                                min = frameSlider.min,
                                max = frameSlider.max,
                                signed = false,
                                accentColor = accentColor,
                                onValueChange = { v ->
                                    val updated = when (frameSlider) {
                                        FrameSliderKind.WIDTH -> activeFrame.copy(thickness = v)
                                        FrameSliderKind.CHIN -> activeFrame.copy(bottomChinRatio = v)
                                        FrameSliderKind.RADIUS -> activeFrame.copy(cornerRadius = v)
                                        FrameSliderKind.OPACITY -> activeFrame.copy(borderOpacity = v)
                                        FrameSliderKind.SHADOW -> activeFrame.copy(innerShadow = v)
                                    }
                                    onTweaksChange(tweaks.copy(frameOverride = updated))
                                },
                            )
                        }

                        FrameSubTab.TEXTURE -> {
                            val texVal = if (textureSlider == TextureSliderKind.PAPER) {
                                activeFrame.paperTexture
                            } else {
                                activeFrame.accentLineWidth
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    TextureSliderKind.entries.forEach { kind ->
                                        val sel = textureSlider == kind
                                        Text(
                                            text = kind.label,
                                            fontSize = 11.sp,
                                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                                            color = if (sel) Color(0xFF1A1512) else Color(0xFFD6C7B2),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (sel) accentColor else Color(0x1EFFFFFF))
                                                .clickable { textureSlider = kind }
                                                .padding(horizontal = 10.dp, vertical = 5.dp),
                                        )
                                    }
                                }
                                Text("${(texVal * 100).roundToInt()}%", fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = accentColor, fontWeight = FontWeight.Bold)
                            }
                            MaterialRangeSlider(
                                value = texVal,
                                min = 0f,
                                max = 1f,
                                signed = false,
                                accentColor = accentColor,
                                onValueChange = { v ->
                                    val updated = if (textureSlider == TextureSliderKind.PAPER) {
                                        activeFrame.copy(paperTexture = v)
                                    } else {
                                        activeFrame.copy(accentLineWidth = v, innerBorder = v > 0.02f || activeFrame.innerBorder)
                                    }
                                    onTweaksChange(tweaks.copy(frameOverride = updated))
                                },
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ToggleChip(
                                    icon = Icons.Rounded.BorderInner,
                                    label = if (activeFrame.innerBorder) "Line on" else "Line off",
                                    selected = activeFrame.innerBorder,
                                    accentColor = accentColor,
                                    onClick = {
                                        onTweaksChange(tweaks.copy(frameOverride = activeFrame.copy(innerBorder = !activeFrame.innerBorder)))
                                    },
                                )
                                AccentLineStyle.entries.forEach { ls ->
                                    val sel = activeFrame.accentLineStyle == ls
                                    Text(
                                        text = ls.label,
                                        fontSize = 11.sp,
                                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                                        color = if (sel) accentColor else Color(0xFFD6C7B2),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (sel) accentColor.copy(alpha = 0.22f) else Color(0x18FFFFFF))
                                            .border(
                                                if (sel) 1.dp else 0.dp,
                                                if (sel) accentColor else Color.Transparent,
                                                RoundedCornerShape(10.dp),
                                            )
                                            .clickable {
                                                onTweaksChange(
                                                    tweaks.copy(
                                                        frameOverride = activeFrame.copy(
                                                            accentLineStyle = ls,
                                                            innerBorder = true,
                                                        ),
                                                    ),
                                                )
                                                textureSlider = TextureSliderKind.LINE
                                            }
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                    )
                                }
                                FrameAccentColor.entries.forEach { ac ->
                                    ColorDotSwatch(
                                        label = ac.label,
                                        color = ac.argb?.let { Color(it) } ?: Color(0xFF9C8D79),
                                        selected = activeFrame.accentLineColor == ac,
                                        accentColor = accentColor,
                                        onClick = {
                                            onTweaksChange(tweaks.copy(frameOverride = activeFrame.copy(accentLineColor = ac)))
                                        },
                                    )
                                }
                            }
                        }

                        FrameSubTab.TEXT -> {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Icon(Icons.Rounded.FormatSize, contentDescription = null, tint = accentColor, modifier = Modifier.size(14.dp))
                                    Text("Caption size", color = Color(0xFFE6D9C7), fontSize = 11.sp)
                                }
                                Text("${(activeFrame.captionSize * 100).roundToInt()}%", fontFamily = FontFamily.Monospace, color = accentColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            MaterialRangeSlider(
                                value = activeFrame.captionSize,
                                min = 0.6f,
                                max = 1.8f,
                                signed = false,
                                accentColor = accentColor,
                                onValueChange = { v ->
                                    onTweaksChange(tweaks.copy(frameOverride = activeFrame.copy(captionSize = v)))
                                },
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconToolButton(
                                    icon = Icons.Rounded.Edit,
                                    label = if (activeFrame.captionText.isNullOrBlank()) "Add text" else "Edit text",
                                    selected = !activeFrame.captionText.isNullOrBlank(),
                                    modified = false,
                                    accentColor = accentColor,
                                    onClick = { showCaptionDialog = true },
                                    onHoldChange = { h ->
                                        if (h) showTooltip("Frame caption", "Add a handwritten or serif note centered in the bottom margin.", true)
                                        else tooltip = tooltip?.copy(isHolding = false)
                                    },
                                )
                                IconToolButton(
                                    icon = Icons.Rounded.FontDownload,
                                    label = activeFrame.captionFont.displayName.take(8),
                                    selected = true,
                                    modified = false,
                                    accentColor = accentColor,
                                    onClick = { showCaptionFontSheet = true },
                                    onHoldChange = { h ->
                                        if (h) showTooltip("Caption font", "Pick a built-in, imported (.ttf/.otf), or Google Font.", true)
                                        else tooltip = tooltip?.copy(isHolding = false)
                                    },
                                )
                                TextAlignOption.entries.forEach { al ->
                                    val icon = when (al) {
                                        TextAlignOption.LEFT -> Icons.AutoMirrored.Rounded.FormatAlignLeft
                                        TextAlignOption.CENTER -> Icons.Rounded.FormatAlignCenter
                                        TextAlignOption.RIGHT -> Icons.AutoMirrored.Rounded.FormatAlignRight
                                    }
                                    IconToolButton(
                                        icon = icon,
                                        label = al.label,
                                        selected = activeFrame.captionAlign == al,
                                        modified = false,
                                        accentColor = accentColor,
                                        onClick = {
                                            onTweaksChange(tweaks.copy(frameOverride = activeFrame.copy(captionAlign = al)))
                                        },
                                    )
                                }
                                CaptionColor.entries.forEach { cc ->
                                    ColorDotSwatch(
                                        label = cc.label,
                                        color = cc.argb?.let { Color(it) } ?: Color(0xFF9C8D79),
                                        selected = activeFrame.captionColor == cc,
                                        accentColor = accentColor,
                                        onClick = {
                                            onTweaksChange(tweaks.copy(frameOverride = activeFrame.copy(captionColor = cc)))
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                TuneDockTab.DATE -> {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Date stamp", color = Color(0xFFF5EBDD), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        if (dateStamp.enabled) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0x22FFFFFF))
                                    .padding(2.dp),
                            ) {
                                DateSubTab.entries.forEach { sub ->
                                    val sel = dateSubTab == sub
                                    Text(
                                        text = sub.label,
                                        fontSize = 10.sp,
                                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                                        color = if (sel) Color(0xFF1A1512) else Color(0xFFD6C7B2),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (sel) accentColor else Color.Transparent)
                                            .clickable { dateSubTab = sub }
                                            .padding(horizontal = 9.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }

                    when (if (!dateStamp.enabled) DateSubTab.STYLE else dateSubTab) {
                        DateSubTab.STYLE -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconToolButton(
                                    icon = Icons.Rounded.DateRange,
                                    label = if (dateStamp.enabled) "On" else "Off",
                                    selected = dateStamp.enabled,
                                    modified = false,
                                    accentColor = accentColor,
                                    onClick = { onDateStampChange(dateStamp.copy(enabled = !dateStamp.enabled)) },
                                    onHoldChange = { h ->
                                        if (h) showTooltip("Date stamp", "Burns a retro timestamp directly onto your photo.", true)
                                        else tooltip = tooltip?.copy(isHolding = false)
                                    },
                                )
                                if (dateStamp.enabled) {
                                    DateStampColor.entries.forEach { c ->
                                        ColorDotSwatch(
                                            label = c.label,
                                            color = Color(c.argb),
                                            selected = dateStamp.color == c,
                                            accentColor = accentColor,
                                            onClick = { onDateStampChange(dateStamp.copy(color = c)) },
                                        )
                                    }
                                    DateStampPosition.entries.forEach { p ->
                                        val icon = when (p) {
                                            DateStampPosition.BOTTOM_RIGHT -> Icons.Rounded.SouthEast
                                            DateStampPosition.BOTTOM_LEFT -> Icons.Rounded.SouthWest
                                            DateStampPosition.TOP_RIGHT -> Icons.Rounded.NorthEast
                                        }
                                        val short = when (p) {
                                            DateStampPosition.BOTTOM_RIGHT -> "Right"
                                            DateStampPosition.BOTTOM_LEFT -> "Left"
                                            DateStampPosition.TOP_RIGHT -> "Top"
                                        }
                                        IconToolButton(
                                            icon = icon,
                                            label = short,
                                            selected = dateStamp.position == p,
                                            modified = false,
                                            accentColor = accentColor,
                                            onClick = { onDateStampChange(dateStamp.copy(position = p)) },
                                            onHoldChange = { h ->
                                                if (h) showTooltip("Position", "Places the stamp in the ${p.label.lowercase()} corner.", true)
                                                else tooltip = tooltip?.copy(isHolding = false)
                                            },
                                        )
                                    }
                                }
                            }
                        }

                        DateSubTab.FONT -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconToolButton(
                                    icon = Icons.Rounded.FontDownload,
                                    label = dateStamp.font.displayName.take(8),
                                    selected = true,
                                    modified = false,
                                    accentColor = accentColor,
                                    onClick = { showDateFontSheet = true },
                                    onHoldChange = { h ->
                                        if (h) showTooltip("Date font", "Choose built-in, local .ttf/.otf, or search Google Fonts.", true)
                                        else tooltip = tooltip?.copy(isHolding = false)
                                    },
                                )
                                IconToolButton(
                                    icon = Icons.Rounded.Edit,
                                    label = "Text",
                                    selected = !dateStamp.customDateText.isNullOrBlank(),
                                    modified = false,
                                    accentColor = accentColor,
                                    onClick = { showDateTextDialog = true },
                                    onHoldChange = { h ->
                                        if (h) showTooltip("Custom text", "Override today's date with any text.", true)
                                        else tooltip = tooltip?.copy(isHolding = false)
                                    },
                                )
                                DateStampFormat.entries.forEach { fmt ->
                                    val sel = dateStamp.format == fmt
                                    Text(
                                        text = fmt.label,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp,
                                        color = if (sel) Color(0xFF1A1512) else Color(0xFFE6D9C7),
                                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (sel) accentColor else Color(0x22FFFFFF))
                                            .clickable { onDateStampChange(dateStamp.copy(format = fmt)) }
                                            .padding(horizontal = 9.dp, vertical = 7.dp),
                                    )
                                }
                            }
                        }

                        DateSubTab.TUNE -> {
                            val currentVal = when (dateSlider) {
                                DateSliderKind.SIZE -> dateStamp.sizeScale
                                DateSliderKind.GLOW -> dateStamp.glow
                                DateSliderKind.OPACITY -> dateStamp.opacity
                                DateSliderKind.SPACING -> dateStamp.letterSpacing
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    DateSliderKind.entries.forEach { kind ->
                                        val sel = dateSlider == kind
                                        Text(
                                            text = kind.label,
                                            fontSize = 11.sp,
                                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                                            color = if (sel) accentColor else Color(0xFFCBBBA5),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (sel) accentColor.copy(alpha = 0.2f) else Color(0x16FFFFFF))
                                                .clickable { dateSlider = kind }
                                                .padding(horizontal = 9.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = "${(currentVal * 100).roundToInt()}%",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = accentColor,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            MaterialRangeSlider(
                                value = currentVal,
                                min = dateSlider.min,
                                max = dateSlider.max,
                                signed = false,
                                accentColor = accentColor,
                                onValueChange = { v ->
                                    val next = when (dateSlider) {
                                        DateSliderKind.SIZE -> dateStamp.copy(sizeScale = v)
                                        DateSliderKind.GLOW -> dateStamp.copy(glow = v)
                                        DateSliderKind.OPACITY -> dateStamp.copy(opacity = v)
                                        DateSliderKind.SPACING -> dateStamp.copy(letterSpacing = v)
                                    }
                                    onDateStampChange(next)
                                },
                            )
                        }
                    }
                }
            }

            // Compact bottom icon toolbar.
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    DockTabIcon(
                        icon = Icons.Rounded.Tune,
                        contentDescription = "Tune",
                        selected = activeTab == TuneDockTab.DIAL,
                        accentColor = accentColor,
                        onClick = { activeTab = TuneDockTab.DIAL },
                        onHoldChange = { h ->
                            if (h) showTooltip("Adjust", "Switch between Basic and Advanced editing controls.", true)
                            else tooltip = tooltip?.copy(isHolding = false)
                        },
                    )
                    DockTabIcon(
                        icon = Icons.Rounded.FilterFrames,
                        contentDescription = "Frame",
                        selected = activeTab == TuneDockTab.FRAME,
                        accentColor = accentColor,
                        onClick = { activeTab = TuneDockTab.FRAME },
                        onHoldChange = { h ->
                            if (h) showTooltip("Frames", "Customize style, shape, borders, film markings & captions.", true)
                            else tooltip = tooltip?.copy(isHolding = false)
                        },
                    )
                    DockTabIcon(
                        icon = Icons.Rounded.DateRange,
                        contentDescription = "Date stamp",
                        selected = activeTab == TuneDockTab.DATE,
                        accentColor = accentColor,
                        onClick = { activeTab = TuneDockTab.DATE },
                        onHoldChange = { h ->
                            if (h) showTooltip("Date stamp", "Customize format, font (local/Google Fonts), glow & size.", true)
                            else tooltip = tooltip?.copy(isHolding = false)
                        },
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TooltipHoldCircleButton(
                        icon = Icons.Rounded.RestartAlt,
                        contentDescription = "Reset",
                        onClick = onReset,
                        onHoldChange = { h ->
                            if (h) showTooltip("Reset", "Clears all tweaks back to this camera's default look.", true)
                            else tooltip = tooltip?.copy(isHolding = false)
                        },
                    )
                    TooltipHoldCircleButton(
                        icon = Icons.Rounded.BookmarkAdd,
                        contentDescription = "Save preset",
                        onClick = { showSaveDialog = true },
                        onHoldChange = { h ->
                            if (h) showTooltip("Save preset", "Saves these exact adjustments to My cameras.", true)
                            else tooltip = tooltip?.copy(isHolding = false)
                        },
                    )
                    Spacer(Modifier.width(4.dp))
                    IconButton(
                        onClick = onDone,
                        modifier = Modifier.size(40.dp).background(accentColor, CircleShape),
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = "Done", tint = Color(0xFF1A1512))
                    }
                }
            }
        }
    }

    if (showSaveDialog) {
        SavePresetDialog(
            initialColor = accentHex,
            onDismiss = { showSaveDialog = false },
            onConfirm = { name, hex ->
                onSavePreset(name, hex)
                showSaveDialog = false
            },
        )
    }

    if (showDateTextDialog) {
        var text by remember(dateStamp.customDateText) { mutableStateOf(dateStamp.customDateText.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showDateTextDialog = false },
            title = { Text("Custom date stamp") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Leave blank for today") },
                    placeholder = { Text("e.g. '98  07  14") },
                    singleLine = true,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDateStampChange(dateStamp.copy(customDateText = text.ifBlank { null }))
                        showDateTextDialog = false
                    },
                ) { Text("Apply") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showDateTextDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (showCaptionDialog) {
        var caption by remember(activeFrame.captionText) { mutableStateOf(activeFrame.captionText.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showCaptionDialog = false },
            title = { Text("Frame caption") },
            text = {
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    label = { Text("Caption under photo") },
                    placeholder = { Text("e.g. Goa, December '26") },
                    singleLine = true,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onTweaksChange(
                            tweaks.copy(frameOverride = activeFrame.copy(captionText = caption.ifBlank { null })),
                        )
                        showCaptionDialog = false
                    },
                ) { Text("Apply") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showCaptionDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (showFilmMarkingDialog) {
        var edgeText by remember(activeFrame.filmEdgeText) { mutableStateOf(activeFrame.filmEdgeText) }
        var frameNum by remember(activeFrame.filmFrameNumber) { mutableStateOf(activeFrame.filmFrameNumber) }
        AlertDialog(
            onDismissRequest = { showFilmMarkingDialog = false },
            title = { Text("Film rebate text") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = edgeText,
                        onValueChange = { edgeText = it },
                        label = { Text("Film stock label") },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = frameNum,
                        onValueChange = { frameNum = it },
                        label = { Text("Frame number") },
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onTweaksChange(
                            tweaks.copy(
                                frameOverride = activeFrame.copy(
                                    filmEdgeText = edgeText.ifBlank { "KEEPSAKE 400" },
                                    filmFrameNumber = frameNum.ifBlank { "12A" },
                                ),
                            ),
                        )
                        showFilmMarkingDialog = false
                    },
                ) { Text("Apply") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showFilmMarkingDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (showDateFontSheet) {
        FontPickerSheet(
            title = "Date stamp font",
            selectedFont = dateStamp.font,
            accentColor = accentColor,
            previewSample = "'26  12  30",
            onSelect = { font -> onDateStampChange(dateStamp.copy(font = font)) },
            onDismiss = { showDateFontSheet = false },
        )
    }

    if (showCaptionFontSheet) {
        FontPickerSheet(
            title = "Caption font",
            selectedFont = activeFrame.captionFont,
            accentColor = accentColor,
            previewSample = activeFrame.captionText?.takeIf { it.isNotBlank() } ?: "Summer memories",
            onSelect = { font ->
                onTweaksChange(tweaks.copy(frameOverride = activeFrame.copy(captionFont = font)))
            },
            onDismiss = { showCaptionFontSheet = false },
        )
    }
}

@Composable
private fun FrameStyleSwatch(
    style: FrameStyle,
    paperColor: Color,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    onHoldChange: (Boolean) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .width(58.dp)
            .clip(RoundedCornerShape(10.dp))
            .tapAndHoldTooltip(
                onClick = onClick,
                onHoldChange = onHoldChange,
                onLongHaptic = { haptics.performHapticFeedback(HapticFeedbackType.LongPress) },
            )
            .padding(vertical = 2.dp),
    ) {
        Box(
            modifier = Modifier
                .size(width = 48.dp, height = 42.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (selected) accentColor.copy(alpha = 0.22f) else Color(0x18FFFFFF))
                .border(
                    width = if (selected) 1.8.dp else 1.dp,
                    color = if (selected) accentColor else Color(0x33F5EBDD),
                    shape = RoundedCornerShape(8.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (style == FrameStyle.NONE) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "None",
                    tint = if (selected) accentColor else Color(0xFFCBBBA5),
                    modifier = Modifier.size(18.dp),
                )
            } else {
                Canvas(modifier = Modifier.size(width = 30.dp, height = 30.dp)) {
                    val photoFill = Color(0xFF5D7686)
                    val paper = if (style == FrameStyle.FILM_BORDER) Color(0xFF1F1A17) else paperColor
                    val ink = if (style == FrameStyle.FILM_BORDER) Color(0xFFE8A84C) else Color(0xFF3E3126)
                    drawRoundRect(paper, cornerRadius = CornerRadius(if (style == FrameStyle.ROUNDED) 7f else 2f))
                    when (style) {
                        FrameStyle.INSTANT -> {
                            drawRect(photoFill, topLeft = Offset(3.dp.toPx(), 2.5.dp.toPx()), size = Size(size.width - 6.dp.toPx(), size.height - 10.5.dp.toPx()))
                        }
                        FrameStyle.FILM_BORDER -> {
                            drawRect(photoFill, topLeft = Offset(5.5.dp.toPx(), 4.dp.toPx()), size = Size(size.width - 11.dp.toPx(), size.height - 8.dp.toPx()))
                            repeat(3) { i ->
                                val y = 6.dp.toPx() + i * 6.8.dp.toPx()
                                drawRect(Color(0xFFEBE2D3), Offset(1.8.dp.toPx(), y), Size(2.4.dp.toPx(), 4.dp.toPx()))
                                drawRect(Color(0xFFEBE2D3), Offset(size.width - 4.2.dp.toPx(), y), Size(2.4.dp.toPx(), 4.dp.toPx()))
                            }
                            drawRect(ink, Offset(5.5.dp.toPx(), 1.8.dp.toPx()), Size(6.dp.toPx(), 1.2.dp.toPx()))
                        }
                        FrameStyle.MATTE -> {
                            drawRect(Color(0x8830241A), Offset(5.dp.toPx(), 5.dp.toPx()), Size(size.width - 10.dp.toPx(), size.height - 10.dp.toPx()))
                            drawRect(photoFill, Offset(6.5.dp.toPx(), 6.5.dp.toPx()), Size(size.width - 13.dp.toPx(), size.height - 13.dp.toPx()))
                        }
                        FrameStyle.FINE_LINE -> {
                            drawRect(ink.copy(alpha = 0.7f), Offset(2.dp.toPx(), 2.dp.toPx()), Size(size.width - 4.dp.toPx(), size.height - 4.dp.toPx()), style = Stroke(width = 1.dp.toPx()))
                            drawRect(photoFill, Offset(5.dp.toPx(), 5.dp.toPx()), Size(size.width - 10.dp.toPx(), size.height - 10.dp.toPx()))
                        }
                        FrameStyle.ROUNDED -> {
                            drawRoundRect(photoFill, Offset(3.5.dp.toPx(), 3.5.dp.toPx()), Size(size.width - 7.dp.toPx(), size.height - 7.dp.toPx()), CornerRadius(6.dp.toPx()))
                        }
                        FrameStyle.NONE -> Unit
                    }
                }
            }
        }
        Text(
            text = style.label,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) Color(0xFFFFF8EC) else Color(0xFFCBBBA5),
            maxLines = 1,
        )
    }
}

@Composable
private fun ToggleChip(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) accentColor.copy(alpha = 0.22f) else Color(0x18FFFFFF))
            .border(
                width = 1.dp,
                color = if (selected) accentColor else Color(0x33F5EBDD),
                shape = RoundedCornerShape(12.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) accentColor else Color(0xFFD6C7B2),
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) Color(0xFFFFF8EC) else Color(0xFFD6C7B2),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ColorDotSwatch(
    label: String,
    color: Color,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .width(46.dp)
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .border(
                    width = if (selected) 2.5.dp else 1.dp,
                    color = if (selected) accentColor else Color(0x55F5EBDD),
                    shape = CircleShape,
                )
                .padding(4.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            fontSize = 10.sp,
            color = if (selected) Color(0xFFFFF8EC) else Color(0xFFCBBBA5),
            maxLines = 1,
        )
    }
}

/**
 * Tap calls [onClick]; holding longer than 340ms fires [onHoldChange](true) and releasing calls
 * [onHoldChange](false), so floating tooltips stay visible while held and auto-dismiss after release.
 */
private fun Modifier.tapAndHoldTooltip(
    onClick: () -> Unit,
    onHoldChange: (Boolean) -> Unit,
    onLongHaptic: () -> Unit,
): Modifier = this.pointerInput(onClick, onHoldChange) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val downTime = down.uptimeMillis
        var longPressed = false
        val slop = viewConfiguration.touchSlop
        var moved = false

        while (true) {
            val event = withTimeoutOrNull(45L) { awaitPointerEvent() }
            if (event == null) {
                if (!longPressed && !moved && android.os.SystemClock.uptimeMillis() - downTime >= 340L) {
                    longPressed = true
                    onLongHaptic()
                    onHoldChange(true)
                }
                continue
            }
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed) {
                if (longPressed) {
                    onHoldChange(false)
                } else if (!moved) {
                    onClick()
                }
                break
            }
            if ((change.position - down.position).getDistance() > slop) {
                moved = true
                if (longPressed) {
                    onHoldChange(false)
                    longPressed = false
                }
            }
        }
    }
}

@Composable
private fun IconToolButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    modified: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    onHoldChange: (Boolean) -> Unit = {},
) {
    val haptics = LocalHapticFeedback.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .width(56.dp)
            .clip(RoundedCornerShape(12.dp))
            .tapAndHoldTooltip(
                onClick = onClick,
                onHoldChange = onHoldChange,
                onLongHaptic = { haptics.performHapticFeedback(HapticFeedbackType.LongPress) },
            )
            .padding(vertical = 3.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (selected) accentColor.copy(alpha = 0.24f) else Color(0x1FFFFFFF))
                    .border(
                        width = if (selected) 1.5.dp else 0.dp,
                        color = if (selected) accentColor else Color.Transparent,
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (selected) accentColor else Color(0xFFE6D9C7),
                    modifier = Modifier.size(20.dp),
                )
            }
            if (modified) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(8.dp)
                        .background(accentColor, CircleShape)
                        .border(1.dp, Color(0xFF211A15), CircleShape),
                )
            }
        }
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) Color(0xFFFFF8EC) else Color(0xFFCBBBA5),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DockTabIcon(
    icon: ImageVector,
    contentDescription: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    onHoldChange: (Boolean) -> Unit = {},
) {
    val haptics = LocalHapticFeedback.current
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(if (selected) accentColor.copy(alpha = 0.22f) else Color.Transparent)
            .tapAndHoldTooltip(
                onClick = onClick,
                onHoldChange = onHoldChange,
                onLongHaptic = { haptics.performHapticFeedback(HapticFeedbackType.LongPress) },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (selected) accentColor else Color(0xFFD6C7B2),
        )
    }
}

@Composable
private fun TooltipHoldCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    onHoldChange: (Boolean) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .tapAndHoldTooltip(
                onClick = onClick,
                onHoldChange = onHoldChange,
                onLongHaptic = { haptics.performHapticFeedback(HapticFeedbackType.LongPress) },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = Color(0xFFD6C7B2))
    }
}
