package app.keepsake.camera.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Brightness7
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.CropDin
import androidx.compose.material.icons.rounded.CropPortrait
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Exposure
import androidx.compose.material.icons.rounded.FilterFrames
import androidx.compose.material.icons.rounded.Flare
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.ScatterPlot
import androidx.compose.material.icons.rounded.SouthEast
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.Texture
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Vignette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.keepsake.camera.pipeline.DateStampColor
import app.keepsake.camera.pipeline.DateStampConfig
import app.keepsake.camera.pipeline.DateStampPosition
import app.keepsake.camera.pipeline.FrameStyle
import app.keepsake.camera.pipeline.LookTweakState
import kotlin.math.abs
import kotlin.math.roundToInt

enum class TuneParam(
    val label: String,
    val icon: ImageVector,
    val min: Float,
    val max: Float,
    val signed: Boolean,
    val defaultValue: Float,
) {
    STRENGTH("Strength", Icons.Rounded.AutoFixHigh, 0f, 1f, false, 1f),
    EXPOSURE("Exposure", Icons.Rounded.Exposure, -0.8f, 0.8f, true, 0f),
    CONTRAST("Contrast", Icons.Rounded.Contrast, -0.6f, 0.6f, true, 0f),
    SATURATION("Color", Icons.Rounded.Palette, -1f, 0.8f, true, 0f),
    TEMPERATURE("Warmth", Icons.Rounded.Thermostat, -0.8f, 0.8f, true, 0f),
    FADE("Fade", Icons.Rounded.Opacity, 0f, 0.6f, false, 0f),
    GRAIN("Grain", Icons.Rounded.Grain, 0f, 1.5f, false, 1f),
    VIGNETTE("Vignette", Icons.Rounded.Vignette, 0f, 1.5f, false, 1f),
    BLOOM("Bloom", Icons.Rounded.Flare, 0f, 1.5f, false, 1f),
    SOFT_BLUR("Soft", Icons.Rounded.BlurOn, 0f, 1.5f, false, 1f),
    CHROMATIC("Shift", Icons.Rounded.Gradient, 0f, 1.5f, false, 1f),
    LIGHT_LEAK("Leaks", Icons.Rounded.Brightness7, 0f, 1.5f, false, 1f),
    DUST("Dust", Icons.Rounded.ScatterPlot, 0f, 1.5f, false, 1f),
    SCRATCHES("Wear", Icons.Rounded.Texture, 0f, 1.5f, false, 1f),
    SCANLINES("VHS", Icons.Rounded.Tv, 0f, 1.5f, false, 1f),
    ;

    val span: Float get() = max - min

    fun read(intensity: Float, tweaks: LookTweakState): Float = when (this) {
        STRENGTH -> intensity
        EXPOSURE -> tweaks.exposure
        CONTRAST -> tweaks.contrast
        SATURATION -> tweaks.saturation
        TEMPERATURE -> tweaks.temperature
        FADE -> tweaks.fade
        GRAIN -> if (tweaks.grainEnabled) tweaks.grainStrength else 0f
        VIGNETTE -> if (tweaks.vignetteEnabled) tweaks.vignetteStrength else 0f
        BLOOM -> if (tweaks.bloomEnabled) tweaks.bloomStrength else 0f
        SOFT_BLUR -> if (tweaks.softBlurEnabled) tweaks.softBlurStrength else 0f
        CHROMATIC -> if (tweaks.chromaticAberrationEnabled) tweaks.chromaticAberrationStrength else 0f
        LIGHT_LEAK -> if (tweaks.lightLeakEnabled) tweaks.lightLeakStrength else 0f
        DUST -> if (tweaks.dustEnabled) tweaks.dustStrength else 0f
        SCRATCHES -> if (tweaks.scratchesEnabled) tweaks.scratchesStrength else 0f
        SCANLINES -> if (tweaks.scanlinesEnabled) tweaks.scanlinesStrength else 0f
    }

    fun write(newValue: Float, intensity: Float, tweaks: LookTweakState): Pair<Float, LookTweakState> {
        val v = newValue.coerceIn(min, max)
        val on = v > 0.01f
        return when (this) {
            STRENGTH -> v to tweaks
            EXPOSURE -> intensity to tweaks.copy(exposure = v)
            CONTRAST -> intensity to tweaks.copy(contrast = v)
            SATURATION -> intensity to tweaks.copy(saturation = v)
            TEMPERATURE -> intensity to tweaks.copy(temperature = v)
            FADE -> intensity to tweaks.copy(fade = v)
            GRAIN -> intensity to tweaks.copy(grainEnabled = on, grainStrength = v)
            VIGNETTE -> intensity to tweaks.copy(vignetteEnabled = on, vignetteStrength = v)
            BLOOM -> intensity to tweaks.copy(bloomEnabled = on, bloomStrength = v)
            SOFT_BLUR -> intensity to tweaks.copy(softBlurEnabled = on, softBlurStrength = v)
            CHROMATIC -> intensity to tweaks.copy(chromaticAberrationEnabled = on, chromaticAberrationStrength = v)
            LIGHT_LEAK -> intensity to tweaks.copy(lightLeakEnabled = on, lightLeakStrength = v)
            DUST -> intensity to tweaks.copy(dustEnabled = on, dustStrength = v)
            SCRATCHES -> intensity to tweaks.copy(scratchesEnabled = on, scratchesStrength = v)
            SCANLINES -> intensity to tweaks.copy(scanlinesEnabled = on, scanlinesStrength = v)
        }
    }

    fun isModified(intensity: Float, tweaks: LookTweakState): Boolean =
        abs(read(intensity, tweaks) - defaultValue) > 0.02f

    fun formatValue(value: Float): String {
        val pct = (value * 100).roundToInt()
        return if (signed && pct > 0) "+$pct" else "$pct"
    }

    fun normalized(value: Float): Float = ((value - min) / span).coerceIn(0f, 1f)
}

enum class TuneDockTab {
    DIAL,
    FRAME,
    DATE,
}

/**
 * Wraps the photo/viewfinder to enable Snapseed-style gestures:
 * - Drag UP/DOWN anywhere to pick a tool (icon + label floating menu appears only while dragging).
 * - Drag LEFT/RIGHT anywhere to adjust the selected tool smoothly with subtle haptics.
 * - Press & hold without dragging for before/after preview (when [onHoldBeforeAfter] is set).
 */
@Composable
fun SnapseedGestureOverlay(
    tuningActive: Boolean,
    activeParam: TuneParam,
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
                                startVal = latestParam.read(latestIntensity, latestTweaks)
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
        // Ultra-slim M3 top pill readout while tuning (shows icon, label, value & bidirectional bar).
        AnimatedVisibility(
            visible = tuningActive,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            val valNow = activeParam.read(intensity, tweaks)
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
                            text = activeParam.label,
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

        // Snapseed floating vertical picker with crisp icons — shown ONLY while dragging vertically.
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
                    .width(220.dp)
                    .background(Color(0xD8181310), RoundedCornerShape(18.dp))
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
                            text = param.formatValue(param.read(intensity, tweaks)),
                            fontFamily = FontFamily.Monospace,
                            color = if (selected) accentColor else Color(0x99CBBBA5),
                            fontSize = 12.sp,
                        )
                    }
                }
            }
        }

        // Subtle gesture hint pill at the bottom edge while idle in Tune mode.
        AnimatedVisibility(
            visible = tuningActive && !showParamMenu && !isAdjustingHorizontally,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp),
        ) {
            Text(
                text = "\u2195 tool   \u00B7   \u2194 adjust",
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
                color = Color(0xFFFFF8EC).copy(alpha = 0.8f),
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
 * For signed parameters (Exposure, Contrast, Color, Warmth), zero sits in the center and the
 * active track fills symmetrically left (negative) or right (positive) from center.
 */
@Composable
fun MaterialCenteredSlider(
    param: TuneParam,
    value: Float,
    accentColor: Color,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val horizontalPadPx = with(density) { 14.dp.toPx() }
    val latestParam by rememberUpdatedState(param)
    val latestOnChange by rememberUpdatedState(onValueChange)
    var isDragging by remember { mutableStateOf(false) }

    fun valueForX(x: Float, widthPx: Float, snapZero: Boolean): Float {
        val usable = (widthPx - horizontalPadPx * 2f).coerceAtLeast(1f)
        val frac = ((x - horizontalPadPx) / usable).coerceIn(0f, 1f)
        val raw = latestParam.min + frac * latestParam.span
        return if (snapZero && latestParam.signed && abs(raw) < latestParam.span * 0.025f) {
            0f
        } else {
            raw
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .pointerInput(param) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    isDragging = true
                    var lastZero = abs(value) < 0.01f
                    var lastTick = (value * 10f).roundToInt()

                    val initial = valueForX(down.position.x, size.width.toFloat(), snapZero = true)
                    if (latestParam.signed && initial == 0f && !lastZero) {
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
                        val next = valueForX(change.position.x, size.width.toFloat(), snapZero = true)
                        if (latestParam.signed && next == 0f && !lastZero) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            lastZero = true
                        } else {
                            if (abs(next) > latestParam.span * 0.04f) lastZero = false
                            val tick = (next * 10f).roundToInt()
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
            val norm = param.normalized(value)
            val zeroNorm = param.normalized(0f)

            val trackStartX = horizontalPadPx
            val trackEndX = size.width - horizontalPadPx
            val thumbX = trackStartX + usable * norm
            val zeroX = trackStartX + usable * zeroNorm

            // Inactive M3 capsule track
            drawRoundRect(
                color = Color(0x38F5EBDD),
                topLeft = Offset(trackStartX, cy - trackH / 2f),
                size = Size(trackEndX - trackStartX, trackH),
                cornerRadius = CornerRadius(trackH / 2f),
            )

            // Active M3 track (grows outward from zero center for signed params!)
            val fillStart = if (param.signed) minOf(zeroX, thumbX) else trackStartX
            val fillWidth = if (param.signed) abs(thumbX - zeroX) else (thumbX - trackStartX)
            if (fillWidth > 1f) {
                drawRoundRect(
                    color = accentColor,
                    topLeft = Offset(fillStart, cy - trackH / 2f),
                    size = Size(fillWidth, trackH),
                    cornerRadius = CornerRadius(trackH / 2f),
                )
            }

            // Center zero marker dot for signed params
            if (param.signed) {
                drawCircle(
                    color = Color(0xFFF5EBDD).copy(alpha = 0.85f),
                    radius = 2.6.dp.toPx(),
                    center = Offset(zeroX, cy),
                )
            }

            // M3 stop dots at track edges
            drawCircle(
                color = Color(0xFFF5EBDD).copy(alpha = 0.45f),
                radius = 2.dp.toPx(),
                center = Offset(trackStartX + 4.dp.toPx(), cy),
            )
            drawCircle(
                color = Color(0xFFF5EBDD).copy(alpha = 0.45f),
                radius = 2.dp.toPx(),
                center = Offset(trackEndX - 4.dp.toPx(), cy),
            )

            // M3 expressive vertical pill thumb with soft drag halo
            val thumbW = if (isDragging) 6.dp.toPx() else 5.dp.toPx()
            val thumbH = if (isDragging) 28.dp.toPx() else 24.dp.toPx()
            if (isDragging) {
                drawCircle(
                    color = accentColor.copy(alpha = 0.24f),
                    radius = 20.dp.toPx(),
                    center = Offset(thumbX, cy),
                )
            }
            // Subtle dark halo separating thumb from track (M3 style gap)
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
                style = androidx.compose.ui.graphics.drawscope.Fill,
            )
        }
    }
}

/**
 * Compact Snapseed-style bottom dock with icon tool strip, bidirectional M3 slider,
 * icon-driven Frame & Date strips, and action bar.
 */
@Composable
fun SnapseedBottomDock(
    accentHex: Long,
    activeParam: TuneParam,
    intensity: Float,
    tweaks: LookTweakState,
    dateStamp: DateStampConfig,
    baseFrameStyle: FrameStyle,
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
    var activeTab by remember { mutableStateOf(TuneDockTab.DIAL) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var showDateTextDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFF211A15), RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        when (activeTab) {
            TuneDockTab.DIAL -> {
                // Active tool label + signed readout directly above its M3 slider.
                val curVal = activeParam.read(intensity, tweaks)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp),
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
                            text = activeParam.label,
                            color = Color(0xFFF5EBDD),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Text(
                        text = activeParam.formatValue(curVal),
                        fontFamily = FontFamily.Monospace,
                        color = accentColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }

                // Material 3 bidirectional slider.
                MaterialCenteredSlider(
                    param = activeParam,
                    value = curVal,
                    accentColor = accentColor,
                    onValueChange = { onValueChange(activeParam, it) },
                )

                // Snapseed-style icon + short label tool strip.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TuneParam.entries.forEach { param ->
                        val selected = param == activeParam
                        val modified = param.isModified(intensity, tweaks)
                        IconToolButton(
                            icon = param.icon,
                            label = param.label,
                            selected = selected,
                            modified = modified,
                            accentColor = accentColor,
                            onClick = { onSelectParam(param) },
                        )
                    }
                }
            }

            TuneDockTab.FRAME -> {
                val selectedFrame = tweaks.frameStyleOverride ?: baseFrameStyle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FrameStyle.entries.forEach { style ->
                        val icon = when (style) {
                            FrameStyle.NONE -> Icons.Rounded.Close
                            FrameStyle.INSTANT_WHITE -> Icons.Rounded.CropPortrait
                            FrameStyle.FILM_BORDER -> Icons.Rounded.FilterFrames
                            FrameStyle.DARK_MATTE -> Icons.Rounded.CropDin
                        }
                        IconToolButton(
                            icon = icon,
                            label = style.label,
                            selected = tweaks.frameEnabled && selectedFrame == style,
                            modified = false,
                            accentColor = accentColor,
                            onClick = {
                                onTweaksChange(
                                    tweaks.copy(
                                        frameEnabled = style != FrameStyle.NONE,
                                        frameStyleOverride = style,
                                    ),
                                )
                            },
                        )
                    }
                }
            }

            TuneDockTab.DATE -> {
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
                    )
                    if (dateStamp.enabled) {
                        IconToolButton(
                            icon = Icons.Rounded.Edit,
                            label = "Text",
                            selected = !dateStamp.customDateText.isNullOrBlank(),
                            modified = false,
                            accentColor = accentColor,
                            onClick = { showDateTextDialog = true },
                        )
                        // Visual color swatch dots instead of text chips.
                        DateStampColor.entries.forEach { c ->
                            val selected = dateStamp.color == c
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .width(50.dp)
                                    .clickable { onDateStampChange(dateStamp.copy(color = c)) },
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) accentColor else Color(0x44F5EBDD),
                                            shape = CircleShape,
                                        )
                                        .padding(4.dp)
                                        .clip(CircleShape)
                                        .background(Color(c.argb)),
                                )
                                Text(
                                    text = c.label,
                                    fontSize = 10.sp,
                                    color = if (selected) Color(0xFFFFF8EC) else Color(0xFFCBBBA5),
                                    maxLines = 1,
                                )
                            }
                        }
                        // Position arrows.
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
                            )
                        }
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
                )
                DockTabIcon(
                    icon = Icons.Rounded.FilterFrames,
                    contentDescription = "Frame",
                    selected = activeTab == TuneDockTab.FRAME,
                    accentColor = accentColor,
                    onClick = { activeTab = TuneDockTab.FRAME },
                )
                DockTabIcon(
                    icon = Icons.Rounded.DateRange,
                    contentDescription = "Date stamp",
                    selected = activeTab == TuneDockTab.DATE,
                    accentColor = accentColor,
                    onClick = { activeTab = TuneDockTab.DATE },
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onReset) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset", tint = Color(0xFFD6C7B2))
                }
                IconButton(onClick = { showSaveDialog = true }) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Save preset", tint = Color(0xFFD6C7B2))
                }
                Spacer(Modifier.width(4.dp))
                IconButton(
                    onClick = onDone,
                    modifier = Modifier
                        .size(40.dp)
                        .background(accentColor, CircleShape),
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = "Done", tint = Color(0xFF1A1512))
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
                ) {
                    Text("Apply")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showDateTextDialog = false }) {
                    Text("Cancel")
                }
            },
        )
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
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .width(56.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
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
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(if (selected) accentColor.copy(alpha = 0.22f) else Color.Transparent),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (selected) accentColor else Color(0xFFD6C7B2),
        )
    }
}
