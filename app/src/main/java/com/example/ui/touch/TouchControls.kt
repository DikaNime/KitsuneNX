package com.example.ui.touch

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ControlButtonId
import com.example.data.model.TouchControlSpec
import com.example.hardware.ControllerLiveState
import com.example.ui.theme.ElevatedAluminum
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TextPrimary
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun ResponsiveTouchOverlay(
    controls: List<TouchControlSpec>,
    globalOpacity: Float,
    globalScale: Float,
    hapticEnabled: Boolean,
    liveState: ControllerLiveState,
    onStickMove: (isLeft: Boolean, x: Float, y: Float) -> Unit,
    onButtonStateChange: (ControlButtonId, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }

        controls.filter { it.visible }.forEach { spec ->
            val scaledSizeDp = (spec.sizeDp * globalScale).coerceIn(32f, 175f)
            val sizePx = with(density) { scaledSizeDp.dp.toPx() }
            val leftPx = (spec.xRatio * widthPx - sizePx / 2f).coerceIn(0f, (widthPx - sizePx).coerceAtLeast(0f))
            val topPx = (spec.yRatio * heightPx - sizePx / 2f).coerceIn(0f, (heightPx - sizePx).coerceAtLeast(0f))
            val finalAlpha = (spec.opacity * globalOpacity).coerceIn(0.15f, 1f)
            val isPressed = spec.id in liveState.pressedButtons

            val accent = when (spec.id) {
                ControlButtonId.LEFT_STICK,
                ControlButtonId.DPAD,
                ControlButtonId.BTN_L,
                ControlButtonId.BTN_ZL,
                ControlButtonId.BTN_MINUS,
                ControlButtonId.BTN_CAPTURE,
                ControlButtonId.BTN_L3 -> NeonCyan
                else -> NeonCrimson
            }

            Box(
                modifier = Modifier
                    .offset { IntOffset(leftPx.roundToInt(), topPx.roundToInt()) }
                    .size(scaledSizeDp.dp)
                    .alpha(finalAlpha),
                contentAlignment = Alignment.Center
            ) {
                when (spec.id) {
                    ControlButtonId.LEFT_STICK, ControlButtonId.RIGHT_STICK -> {
                        val isLeft = spec.id == ControlButtonId.LEFT_STICK
                        val hwX = if (isLeft) liveState.leftStickX else liveState.rightStickX
                        val hwY = if (isLeft) liveState.leftStickY else liveState.rightStickY
                        AnalogStickControl(
                            accent = accent,
                            externalX = hwX,
                            externalY = hwY,
                            onMove = { x, y -> onStickMove(isLeft, x, y) }
                        )
                    }
                    ControlButtonId.DPAD -> {
                        DPadControl(
                            accent = accent,
                            isPressed = isPressed,
                            onPressChanged = { down ->
                                if (down && hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onButtonStateChange(ControlButtonId.DPAD, down)
                            }
                        )
                    }
                    else -> {
                        val isShoulder = spec.id in setOf(
                            ControlButtonId.BTN_L, ControlButtonId.BTN_R,
                            ControlButtonId.BTN_ZL, ControlButtonId.BTN_ZR
                        )
                        TouchActionButton(
                            label = spec.id.shortLabel,
                            accent = accent,
                            isShoulder = isShoulder,
                            isPressed = isPressed,
                            onPressChanged = { down ->
                                if (down && hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onButtonStateChange(spec.id, down)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalogStickControl(
    accent: Color,
    externalX: Float,
    externalY: Float,
    onMove: (Float, Float) -> Unit
) {
    var knobX by remember { mutableFloatStateOf(0f) }
    var knobY by remember { mutableFloatStateOf(0f) }
    var activeTouch by remember { mutableStateOf(false) }

    val displayX = if (activeTouch) knobX else externalX
    val displayY = if (activeTouch) knobY else externalY

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { activeTouch = true },
                    onDragEnd = {
                        activeTouch = false
                        knobX = 0f
                        knobY = 0f
                        onMove(0f, 0f)
                    },
                    onDragCancel = {
                        activeTouch = false
                        knobX = 0f
                        knobY = 0f
                        onMove(0f, 0f)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val maxRadius = size.width * 0.36f
                        val newPxX = knobX * maxRadius + dragAmount.x
                        val newPxY = knobY * maxRadius + dragAmount.y
                        val dist = hypot(newPxX, newPxY)
                        val clampedDist = dist.coerceAtMost(maxRadius)
                        val scale = if (dist > 0.001f) clampedDist / dist else 0f
                        knobX = ((newPxX * scale) / maxRadius).coerceIn(-1f, 1f)
                        knobY = ((newPxY * scale) / maxRadius).coerceIn(-1f, 1f)
                        onMove(knobX, knobY)
                    }
                )
            }
    ) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        drawCircle(
            color = ObsidianBg.copy(alpha = 0.62f),
            radius = radius,
            center = center
        )
        drawCircle(
            color = accent.copy(alpha = if (activeTouch) 0.9f else 0.45f),
            radius = radius - 2f,
            center = center,
            style = Stroke(width = 2.5f)
        )
        val travel = radius * 0.46f
        val knobCenter = Offset(center.x + displayX * travel, center.y + displayY * travel)
        drawCircle(
            color = ElevatedAluminum.copy(alpha = 0.92f),
            radius = radius * 0.42f,
            center = knobCenter
        )
        drawCircle(
            color = accent,
            radius = radius * 0.42f,
            center = knobCenter,
            style = Stroke(width = 3f)
        )
    }
}

@Composable
private fun DPadControl(
    accent: Color,
    isPressed: Boolean,
    onPressChanged: (Boolean) -> Unit
) {
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    onPressChanged(true)
                    waitForUpOrCancellation()
                    onPressChanged(false)
                }
            }
    ) {
        val w = size.width
        val h = size.height
        val arm = w * 0.34f
        val fill = if (isPressed) accent.copy(alpha = 0.42f) else ObsidianBg.copy(alpha = 0.65f)
        val stroke = accent.copy(alpha = if (isPressed) 1f else 0.6f)

        drawRoundRect(
            color = fill,
            topLeft = Offset((w - arm) / 2f, 2f),
            size = Size(arm, h - 4f),
            cornerRadius = CornerRadius(10f, 10f)
        )
        drawRoundRect(
            color = fill,
            topLeft = Offset(2f, (h - arm) / 2f),
            size = Size(w - 4f, arm),
            cornerRadius = CornerRadius(10f, 10f)
        )
        drawRoundRect(
            color = stroke,
            topLeft = Offset((w - arm) / 2f, 2f),
            size = Size(arm, h - 4f),
            cornerRadius = CornerRadius(10f, 10f),
            style = Stroke(width = 2.2f)
        )
        drawRoundRect(
            color = stroke,
            topLeft = Offset(2f, (h - arm) / 2f),
            size = Size(w - 4f, arm),
            cornerRadius = CornerRadius(10f, 10f),
            style = Stroke(width = 2.2f)
        )
    }
}

@Composable
private fun TouchActionButton(
    label: String,
    accent: Color,
    isShoulder: Boolean,
    isPressed: Boolean,
    onPressChanged: (Boolean) -> Unit
) {
    val shape = if (isShoulder) RoundedCornerShape(14.dp) else CircleShape
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(shape)
            .background(
                if (isPressed) accent.copy(alpha = 0.36f) else ObsidianBg.copy(alpha = 0.68f)
            )
            .border(
                width = if (isPressed) 2.dp else 1.5.dp,
                color = if (isPressed) accent else accent.copy(alpha = 0.6f),
                shape = shape
            )
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    onPressChanged(true)
                    waitForUpOrCancellation()
                    onPressChanged(false)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = if (label.length > 2) JetBrainsMonoFontFamily else SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (label.length > 2) 11.sp else 15.sp,
            color = if (isPressed) TextPrimary else accent
        )
    }
}

@Composable
fun TouchLayoutEditorCanvas(
    controls: List<TouchControlSpec>,
    selectedId: ControlButtonId?,
    snapToGrid: Boolean,
    onSelect: (ControlButtonId) -> Unit,
    onMove: (ControlButtonId, Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }

        // Alignment Blueprint Grid
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cols = 12
            val rows = 8
            for (c in 1 until cols) {
                val x = size.width * c / cols
                drawLine(
                    color = Color(0xFF222222),
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = if (c == cols / 2) 2f else 1f
                )
            }
            for (r in 1 until rows) {
                val y = size.height * r / rows
                drawLine(
                    color = Color(0xFF222222),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = if (r == rows / 2) 2f else 1f
                )
            }
        }

        controls.forEach { spec ->
            val sizePx = with(density) { spec.sizeDp.dp.toPx() }
            val leftPx = (spec.xRatio * widthPx - sizePx / 2f).coerceIn(0f, (widthPx - sizePx).coerceAtLeast(0f))
            val topPx = (spec.yRatio * heightPx - sizePx / 2f).coerceIn(0f, (heightPx - sizePx).coerceAtLeast(0f))
            val isSelected = spec.id == selectedId
            val accent = if (isSelected) Color.White else if (spec.visible) Color(0xFFBDBDBD) else Color(0xFF555555)

            Box(
                modifier = Modifier
                    .offset { IntOffset(leftPx.roundToInt(), topPx.roundToInt()) }
                    .size(spec.sizeDp.dp)
                    .alpha(if (spec.visible) spec.opacity else 0.35f)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = if (isSelected) 0.28f else 0.14f))
                    .border(
                        width = if (isSelected) 2.5.dp else 1.5.dp,
                        color = accent,
                        shape = CircleShape
                    )
                    .pointerInput(spec.id, snapToGrid, widthPx, heightPx) {
                        detectDragGestures(
                            onDragStart = { onSelect(spec.id) },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val rawX = (spec.xRatio + dragAmount.x / widthPx).coerceIn(0.05f, 0.95f)
                                val rawY = (spec.yRatio + dragAmount.y / heightPx).coerceIn(0.08f, 0.92f)
                                val finalX = if (snapToGrid) (rawX * 24f).roundToInt() / 24f else rawX
                                val finalY = if (snapToGrid) (rawY * 16f).roundToInt() / 16f else rawY
                                onMove(spec.id, finalX, finalY)
                            }
                        )
                    }
                    .pointerInput(spec.id) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            onSelect(spec.id)
                            waitForUpOrCancellation()
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = spec.id.shortLabel,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = TextPrimary
                )
            }
        }
    }
}
