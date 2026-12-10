package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.hypot

@Composable
fun JoystickControlPad(
    onVectorChange: (Float, Float) -> Unit,
    isActive: Boolean,
    modifier: Modifier = Modifier,
    padSize: Dp = 148.dp
) {
    val primary = MaterialTheme.colorScheme.primary
    val surfaceHigh = MaterialTheme.colorScheme.surfaceVariant
    val outline = MaterialTheme.colorScheme.outline
    val onSurface = MaterialTheme.colorScheme.onSurface
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val animX = remember { Animatable(0f) }
    val animY = remember { Animatable(0f) }
    var isDragging by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .size(padSize)
            .testTag("analog_joystick_pad")
            .semantics { contentDescription = "Joystick analog navigasi arah GPS" },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .size(padSize)
                .pointerInput(Unit) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val maxTravel = size.width * 0.32f
                    detectDragGestures(
                        onDragStart = { offset ->
                            isDragging = true
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val dx = offset.x - center.x
                            val dy = offset.y - center.y
                            val dist = hypot(dx, dy)
                            val scale = if (dist > maxTravel) maxTravel / dist else 1f
                            val nx = (dx * scale) / maxTravel
                            val ny = (dy * scale) / maxTravel
                            scope.launch {
                                animX.snapTo(nx)
                                animY.snapTo(ny)
                            }
                            onVectorChange(nx, ny)
                        },
                        onDragEnd = {
                            isDragging = false
                            onVectorChange(0f, 0f)
                            scope.launch {
                                launch {
                                    animX.animateTo(
                                        0f,
                                        spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.65f)
                                    )
                                }
                                launch {
                                    animY.animateTo(
                                        0f,
                                        spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.65f)
                                    )
                                }
                            }
                        },
                        onDragCancel = {
                            isDragging = false
                            onVectorChange(0f, 0f)
                            scope.launch {
                                animX.snapTo(0f)
                                animY.snapTo(0f)
                            }
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val dx = change.position.x - center.x
                            val dy = change.position.y - center.y
                            val dist = hypot(dx, dy)
                            val scale = if (dist > maxTravel) maxTravel / dist else 1f
                            val nx = (dx * scale) / maxTravel
                            val ny = (dy * scale) / maxTravel
                            scope.launch {
                                animX.snapTo(nx)
                                animY.snapTo(ny)
                            }
                            onVectorChange(nx, ny)
                        }
                    )
                }
        ) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerRadius = size.minDimension * 0.46f
            val maxTravel = size.minDimension * 0.32f
            val knobRadius = size.minDimension * 0.16f

            // Outer radial base
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(surfaceHigh.copy(alpha = 0.95f), surfaceHigh.copy(alpha = 0.55f)),
                    center = center,
                    radius = outerRadius
                ),
                radius = outerRadius,
                center = center
            )

            // Outer glowing ring
            drawCircle(
                color = if (isDragging || isActive) primary.copy(alpha = 0.7f) else outline,
                radius = outerRadius,
                center = center,
                style = Stroke(width = 2.5.dp.toPx())
            )

            // Inner deadzone guide ring
            drawCircle(
                color = outline.copy(alpha = 0.45f),
                radius = outerRadius * 0.55f,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )

            // Crosshair axis lines
            val axisLen = outerRadius * 0.78f
            drawLine(
                color = outline.copy(alpha = 0.4f),
                start = Offset(center.x - axisLen, center.y),
                end = Offset(center.x + axisLen, center.y),
                strokeWidth = 1.2.dp.toPx()
            )
            drawLine(
                color = outline.copy(alpha = 0.4f),
                start = Offset(center.x, center.y - axisLen),
                end = Offset(center.x, center.y + axisLen),
                strokeWidth = 1.2.dp.toPx()
            )

            // North indicator notch at top
            drawCircle(
                color = primary.copy(alpha = 0.85f),
                radius = 3.dp.toPx(),
                center = Offset(center.x, center.y - outerRadius + 7.dp.toPx())
            )

            val knobCenter = Offset(
                x = center.x + animX.value * maxTravel,
                y = center.y + animY.value * maxTravel
            )

            // Vector tether line
            if (hypot(animX.value, animY.value) > 0.05f) {
                drawLine(
                    color = primary.copy(alpha = 0.75f),
                    start = center,
                    end = knobCenter,
                    strokeWidth = 4.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Thumbstick glow halo
            drawCircle(
                color = primary.copy(alpha = if (isDragging) 0.35f else 0.16f),
                radius = knobRadius * 1.38f,
                center = knobCenter
            )

            // Thumbstick sphere
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.4f), primary),
                    center = Offset(knobCenter.x - knobRadius * 0.28f, knobCenter.y - knobRadius * 0.28f),
                    radius = knobRadius * 1.4f
                ),
                radius = knobRadius,
                center = knobCenter
            )

            // Center dot inside knob
            drawCircle(
                color = onSurface.copy(alpha = 0.25f),
                radius = knobRadius * 0.25f,
                center = knobCenter
            )
        }
    }
}
