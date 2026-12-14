package com.touchlock.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.touchlock.presentation.theme.Alpha
import com.touchlock.presentation.theme.LayoutFraction
import com.touchlock.presentation.theme.LocalTextColors
import com.touchlock.presentation.theme.PatternMetric
import com.touchlock.presentation.theme.confirm
import kotlin.math.abs
import kotlin.math.min

/**
 * Classic 3×3 pattern lock. Sizes come from [PatternMetric] so density does not change the feel.
 */
@Composable
fun PatternLock(
    modifier: Modifier = Modifier,
    onPatternComplete: (List<Int>) -> Unit,
    onGestureStart: () -> Unit = {},
    isError: Boolean = false,
    contentDescription: String? = null,
) {
    val text = LocalTextColors.current
    val dotColor = text.accent
    val idleColor = text.disabled
    val errorColor = text.error
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val strokePx = with(density) { PatternMetric.stroke.toPx() }
    val dotPx = with(density) { PatternMetric.dot.toPx() }
    val dotSelectedPx = with(density) { PatternMetric.dotSelected.toPx() }
    val ringPx = with(density) { PatternMetric.ring.toPx() }
    val ringStrokePx = with(density) { PatternMetric.ringStroke.toPx() }
    val hitPx = with(density) { PatternMetric.hit.toPx() }
    val epsilonPx = with(density) { PatternMetric.centerEpsilon.toPx() }
    val onComplete by rememberUpdatedState(onPatternComplete)
    val onStart by rememberUpdatedState(onGestureStart)

    var dots by remember {
        mutableStateOf(List(PatternMetric.grid * PatternMetric.grid) { Offset.Zero })
    }
    var selectedDots by remember { mutableStateOf(listOf<Int>()) }
    var currentTouch by remember { mutableStateOf<Offset?>(null) }
    var drawing by remember { mutableStateOf(false) }
    var seenError by remember { mutableStateOf(false) }

    LaunchedEffect(isError) {
        if (!seenError) {
            seenError = true
            return@LaunchedEffect
        }
        if (!isError) {
            selectedDots = emptyList()
            currentTouch = null
            drawing = false
        }
    }

    val described =
        if (contentDescription == null) {
            modifier
        } else {
            modifier.semantics { this.contentDescription = contentDescription }
        }

    Canvas(
        described
            .fillMaxWidth()
            .aspectRatio(LayoutFraction.square)
            .onSizeChanged { size ->
                val row = size.height.toFloat() / PatternMetric.grid
                val col = size.width.toFloat() / PatternMetric.grid
                dots =
                    List(PatternMetric.grid * PatternMetric.grid) { index ->
                        val y = index / PatternMetric.grid
                        val x = index % PatternMetric.grid
                        Offset(x * col + col / 2f, y * row + row / 2f)
                    }
            }
            .pointerInput(hitPx, epsilonPx) {
                detectDragGestures(
                    onDragStart = { offset ->
                        onStart()
                        drawing = true
                        selectedDots = emptyList()
                        currentTouch = offset
                        val hit = hitIndex(dots, offset, hitPx)
                        if (hit != -1) selectedDots = listOf(hit)
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        if (!drawing) return@detectDragGestures
                        val position = change.position
                        currentTouch = position
                        val hit = hitIndex(dots, position, hitPx)
                        if (hit != -1 && hit !in selectedDots) {
                            if (selectedDots.isNotEmpty()) {
                                val last = dots[selectedDots.last()]
                                val next = dots[hit]
                                val mid = Offset((last.x + next.x) / 2f, (last.y + next.y) / 2f)
                                val bridge = dots.indexOfFirst { dot ->
                                    (dot - mid).getDistanceSquared() <= epsilonPx * epsilonPx
                                }
                                if (bridge != -1 && bridge !in selectedDots) {
                                    selectedDots = selectedDots + bridge
                                }
                            }
                            selectedDots = selectedDots + hit
                        }
                    },
                    onDragEnd = {
                        if (drawing) {
                            drawing = false
                            currentTouch = null
                            if (selectedDots.isNotEmpty()) haptics.confirm()
                            onComplete(selectedDots)
                        }
                    },
                    onDragCancel = {
                        drawing = false
                        currentTouch = null
                        selectedDots = emptyList()
                    },
                )
            }
    ) {
        val cell = size.width / PatternMetric.grid
        val line = if (isError) errorColor else dotColor
        val stroke = strokePx
        if (selectedDots.size > 1) {
            for (index in 0 until selectedDots.size - 1) {
                drawLine(
                    color = line,
                    start = dots[selectedDots[index]],
                    end = dots[selectedDots[index + 1]],
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
            }
        }
        val finger = currentTouch
        if (drawing && finger != null && selectedDots.isNotEmpty()) {
            drawLine(
                color = line.copy(alpha = Alpha.patternTrail),
                start = dots[selectedDots.last()],
                end = finger,
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
        }
        val ink = if (isError) errorColor else dotColor
        for (index in dots.indices) {
            val selected = index in selectedDots
            val radius =
                if (selected) {
                    min(dotSelectedPx, cell * PatternMetric.selectedCellFraction)
                } else {
                    min(dotPx, cell * PatternMetric.dotCellFraction)
                }
            drawCircle(
                color = if (selected) ink else idleColor,
                radius = radius,
                center = dots[index],
            )
            if (selected) {
                drawCircle(
                    color = ink.copy(alpha = Alpha.patternRing),
                    radius = min(ringPx, cell * PatternMetric.ringCellFraction),
                    center = dots[index],
                    style = Stroke(width = ringStrokePx),
                )
            }
        }
    }
}

private fun hitIndex(dots: List<Offset>, point: Offset, hitPx: Float): Int {
    if (dots.isEmpty() || dots.first() == Offset.Zero) return -1
    val cell =
        if (dots.size >= PatternMetric.grid) {
            abs(dots[1].x - dots[0].x)
        } else {
            hitPx
        }
    val radius = min(hitPx, cell * PatternMetric.hitCellFraction)
    val radiusSq = radius * radius
    return dots.indexOfFirst { (it - point).getDistanceSquared() <= radiusSq }
}
