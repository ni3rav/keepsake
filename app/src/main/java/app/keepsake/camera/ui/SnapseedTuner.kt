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
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.FilterFrames
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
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
    val min: Float,
    val max: Float,
    val signed: Boolean,
    val defaultValue: Float,
) {
    STRENGTH("Strength", 0f, 1f, false, 1f),
    EXPOSURE("Exposure", -0.8f, 0.8f, true, 0f),
    CONTRAST("Contrast", -0.6f, 0.6f, true, 0f),
    SATURATION("Saturation", -1f, 0.8f, true, 0f),
    TEMPERATURE("Warmth", -0.8f, 0.8f, true, 0f),
    FADE("Fade", 0f, 0.6f, false, 0f),
    GRAIN("Grain", 0f, 1.5f, false, 1f),
    VIGNETTE("Vignette", 0f, 1.5f, false, 1f),
    BLOOM("Bloom", 0f, 1.5f, false, 1f),
    SOFT_BLUR("Soft blur", 0f, 1.5f, false, 1f),
    CHROMATIC("Color shift", 0f, 1.5f, false, 1f),
    LIGHT_LEAK("Light leaks", 0f, 1.5f, false, 1f),
    DUST("Dust", 0f, 1.5f, false, 1f),
    SCRATCHES("Scratches", 0f, 1.5f, false, 1f),
    SCANLINES("Scanlines", 0f, 1.5f, false, 1f),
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
 * - Drag UP/DOWN anywhere to pick a parameter (floating list appears only while dragging).
 * - Drag LEFT/RIGHT anywhere to dial the selected parameter smoothly with subtle haptics.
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
    val rowStepPx = with(density) { 40.dp.toPx() }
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

                // If not in tuning mode, support clean hold-for-original if provided.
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
        // Ultra-slim Snapseed top readout & thin ruler while tuning (never covers the center).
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
                    .background(Color(0xAA16120F), RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = activeParam.label.uppercase(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                        color = Color(0xFFF5EBDD),
                    )
                    Text(
                        text = activeParam.formatValue(valNow),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                    )
                }
                ThinProgressRuler(
                    param = activeParam,
                    value = valNow,
                    accentColor = accentColor,
                    modifier = Modifier.fillMaxWidth().height(8.dp),
                )
            }
        }

        // Floating Snapseed vertical parameter picker — ONLY visible while dragging vertically.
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
                    .width(210.dp)
                    .background(Color(0xCC16120F), RoundedCornerShape(16.dp))
                    .border(1.dp, Color(0x44F5EBDD), RoundedCornerShape(16.dp))
                    .padding(vertical = 8.dp),
            ) {
                TuneParam.entries.subList(start, end).forEach { param ->
                    val selected = param == activeParam
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (selected) accentColor.copy(alpha = 0.28f) else Color.Transparent)
                            .padding(horizontal = 16.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = param.label,
                            color = if (selected) Color(0xFFFFF8EC) else Color(0xB8E5D8C6),
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            fontSize = if (selected) 15.sp else 13.sp,
                        )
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

        // Subtle gesture hint pill at the bottom edge of the preview while idle in Tune mode.
        AnimatedVisibility(
            visible = tuningActive && !showParamMenu && !isAdjustingHorizontally,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp),
        ) {
            Text(
                text = "Swipe \u2195 tool  \u00B7  \u2194 adjust",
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
private fun ThinProgressRuler(
    param: TuneParam,
    value: Float,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val y = size.height / 2f
        val norm = param.normalized(value)
        val zeroNorm = param.normalized(0f)

        // Track background
        drawLine(
            color = Color(0x55F5EBDD),
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 3f,
            cap = StrokeCap.Round,
        )
        // Active fill (from zero for signed params, from left edge otherwise)
        val startX = if (param.signed) size.width * zeroNorm else 0f
        val endX = size.width * norm
        drawLine(
            color = accentColor,
            start = Offset(startX, y),
            end = Offset(endX, y),
            strokeWidth = 4.5f,
            cap = StrokeCap.Round,
        )
        // Subtle zero tick for signed params
        if (param.signed) {
            val zx = size.width * zeroNorm
            drawLine(
                color = Color.White.copy(alpha = 0.85f),
                start = Offset(zx, 0f),
                end = Offset(zx, size.height),
                strokeWidth = 2.5f,
            )
        }
        // Thumb marker
        drawCircle(
            color = Color(0xFFFFF8EC),
            radius = size.height * 0.55f,
            center = Offset(endX, y),
        )
    }
}

/**
 * Physical camera-style horizontal tick-mark dial ruler that scrolls under a fixed center needle.
 */
@Composable
fun VintageTickDial(
    param: TuneParam,
    value: Float,
    accentColor: Color,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val latestValue by rememberUpdatedState(value)
    val latestParam by rememberUpdatedState(param)
    val latestOnChange by rememberUpdatedState(onValueChange)
    var dragAccum by remember { mutableFloatStateOf(0f) }
    var lastTick by remember { mutableStateOf(0) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .pointerInput(param) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        dragAccum = 0f
                        lastTick = (latestValue * 20f).roundToInt()
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        dragAccum += dragAmount
                        val pixelsPerUnit = size.width * 0.85f
                        val next = (latestValue + (dragAmount / pixelsPerUnit) * latestParam.span)
                            .coerceIn(latestParam.min, latestParam.max)
                        val tick = (next * 20f).roundToInt()
                        if (tick != lastTick) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            lastTick = tick
                        }
                        latestOnChange(next)
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val centerX = size.width / 2f
            val pixelsPerRange = size.width * 0.95f
            val totalTicks = 40
            val norm = param.normalized(value)

            for (i in 0..totalTicks) {
                val t = i.toFloat() / totalTicks
                val x = centerX + (t - norm) * pixelsPerRange
                if (x < -4f || x > size.width + 4f) continue
                val distFromCenter = (abs(x - centerX) / (size.width / 2f)).coerceIn(0f, 1f)
                val alpha = (1f - distFromCenter * 0.78f).coerceIn(0.12f, 0.95f)
                val isMajor = i % 5 == 0
                val isZeroTick = param.signed && abs(param.min + t * param.span) < (param.span / totalTicks) * 0.6f
                val tickHeight = when {
                    isZeroTick -> size.height * 0.66f
                    isMajor -> size.height * 0.48f
                    else -> size.height * 0.28f
                }
                val tickColor = when {
                    isZeroTick -> Color(0xFFFFF4E2).copy(alpha = alpha)
                    isMajor -> Color(0xFFE6D7C2).copy(alpha = alpha)
                    else -> Color(0xFF9F8F7D).copy(alpha = alpha)
                }
                drawLine(
                    color = tickColor,
                    start = Offset(x, (size.height - tickHeight) / 2f),
                    end = Offset(x, (size.height + tickHeight) / 2f),
                    strokeWidth = if (isMajor || isZeroTick) 3f else 2f,
                    cap = StrokeCap.Round,
                )
            }

            // Fixed center brass needle
            drawLine(
                color = accentColor,
                start = Offset(centerX, 2f),
                end = Offset(centerX, size.height - 2f),
                strokeWidth = 4.5f,
                cap = StrokeCap.Round,
            )
            drawCircle(
                color = accentColor,
                radius = 4.5f,
                center = Offset(centerX, 4f),
            )
        }
    }
}

/**
 * Compact inline bottom dock replacing the old full-height ModalBottomSheet.
 * Keeps the entire photo / viewfinder unobstructed above it.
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
            .background(Color(0xFF211A15), RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        when (activeTab) {
            TuneDockTab.DIAL -> {
                // Parameter chip strip with subtle modified dot indicator.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TuneParam.entries.forEach { param ->
                        val selected = param == activeParam
                        val modified = param.isModified(intensity, tweaks)
                        val curVal = param.read(intensity, tweaks)
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (selected) accentColor.copy(alpha = 0.25f) else Color(0x22FFFFFF),
                                )
                                .border(
                                    width = if (selected) 1.dp else 0.dp,
                                    color = if (selected) accentColor else Color.Transparent,
                                    shape = RoundedCornerShape(14.dp),
                                )
                                .clickable { onSelectParam(param) }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            if (modified) {
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .background(accentColor, CircleShape),
                                )
                            }
                            Text(
                                text = param.label,
                                color = if (selected) Color(0xFFFFF8EC) else Color(0xFFD6C7B2),
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            )
                            if (selected || modified) {
                                Text(
                                    text = param.formatValue(curVal),
                                    fontFamily = FontFamily.Monospace,
                                    color = accentColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }

                // Physical horizontal tick dial ruler.
                VintageTickDial(
                    param = activeParam,
                    value = activeParam.read(intensity, tweaks),
                    accentColor = accentColor,
                    onValueChange = { onValueChange(activeParam, it) },
                )
            }

            TuneDockTab.FRAME -> {
                val selectedFrame = tweaks.frameStyleOverride ?: baseFrameStyle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FrameStyle.entries.forEach { style ->
                        FilterChip(
                            selected = tweaks.frameEnabled && selectedFrame == style,
                            onClick = {
                                onTweaksChange(
                                    tweaks.copy(
                                        frameEnabled = style != FrameStyle.NONE,
                                        frameStyleOverride = style,
                                    ),
                                )
                            },
                            label = { Text(style.label) },
                        )
                    }
                }
            }

            TuneDockTab.DATE -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilterChip(
                        selected = dateStamp.enabled,
                        onClick = { onDateStampChange(dateStamp.copy(enabled = !dateStamp.enabled)) },
                        label = { Text(if (dateStamp.enabled) "Stamp ON" else "Stamp OFF") },
                    )
                    if (dateStamp.enabled) {
                        FilterChip(
                            selected = !dateStamp.customDateText.isNullOrBlank(),
                            onClick = { showDateTextDialog = true },
                            label = {
                                Text(dateStamp.customDateText?.takeIf { it.isNotBlank() } ?: "Custom text")
                            },
                        )
                        DateStampColor.entries.forEach { c ->
                            FilterChip(
                                selected = dateStamp.color == c,
                                onClick = { onDateStampChange(dateStamp.copy(color = c)) },
                                label = { Text(c.label) },
                            )
                        }
                        DateStampPosition.entries.forEach { p ->
                            FilterChip(
                                selected = dateStamp.position == p,
                                onClick = { onDateStampChange(dateStamp.copy(position = p)) },
                                label = { Text(p.label) },
                            )
                        }
                    }
                }
            }
        }

        // Compact bottom icon toolbar.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                DockIconButton(
                    icon = Icons.Rounded.Tune,
                    contentDescription = "Dial",
                    selected = activeTab == TuneDockTab.DIAL,
                    accentColor = accentColor,
                    onClick = { activeTab = TuneDockTab.DIAL },
                )
                DockIconButton(
                    icon = Icons.Rounded.FilterFrames,
                    contentDescription = "Frame",
                    selected = activeTab == TuneDockTab.FRAME,
                    accentColor = accentColor,
                    onClick = { activeTab = TuneDockTab.FRAME },
                )
                DockIconButton(
                    icon = Icons.Rounded.DateRange,
                    contentDescription = "Date stamp",
                    selected = activeTab == TuneDockTab.DATE,
                    accentColor = accentColor,
                    onClick = { activeTab = TuneDockTab.DATE },
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                IconButton(onClick = onReset) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset", tint = Color(0xFFD6C7B2))
                }
                IconButton(onClick = { showSaveDialog = true }) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Save preset", tint = Color(0xFFD6C7B2))
                }
                Spacer(Modifier.width(2.dp))
                IconButton(
                    onClick = onDone,
                    modifier = Modifier
                        .size(38.dp)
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
private fun DockIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(38.dp)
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
