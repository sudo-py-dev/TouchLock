package com.touchlock.presentation.components

import android.view.MotionEvent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import kotlin.math.pow
import kotlin.math.sqrt

/** A Jetpack Compose implementation of the classic Android Pattern Lock. */
@Composable
fun PatternLock(
    modifier: Modifier = Modifier,
    onPatternComplete: (List<Int>) -> Unit,
    dotColor: Color = MaterialTheme.colorScheme.primary,
    lineColor: Color = MaterialTheme.colorScheme.secondary,
    errorColor: Color = MaterialTheme.colorScheme.error,
    isError: Boolean = false,
) {
    var dots by remember { mutableStateOf(List(9) { Offset.Zero }) }
    var selectedDots by remember { mutableStateOf(listOf<Int>()) }
    var currentTouchPos by remember { mutableStateOf<Offset?>(null) }
    var isDrawing by remember { mutableStateOf(false) }

    val hitRadiusSq = 120f * 120f // Slightly larger hit area for better UX

    Canvas(
        modifier =
            modifier
                .fillMaxWidth()
                .aspectRatio(1f) // Square
                .onSizeChanged { size ->
                    val width = size.width.toFloat()
                    val height = size.height.toFloat()
                    val rowHeight = height / 3
                    val colWidth = width / 3

                    dots =
                        List(9) { i ->
                            val row = i / 3
                            val col = i % 3
                            Offset(
                                col * colWidth + colWidth / 2f,
                                row * rowHeight + rowHeight / 2f,
                            )
                        }
                }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            isDrawing = true
                            selectedDots = emptyList()
                            currentTouchPos = offset

                            val hitDot = dots.indexOfFirst { dot ->
                                (dot - offset).getDistanceSquared() <= hitRadiusSq
                            }
                            if (hitDot != -1) {
                                selectedDots = listOf(hitDot)
                            }
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            if (isDrawing) {
                                val newPos = change.position
                                currentTouchPos = newPos

                                val hitDot = dots.indexOfFirst { dot ->
                                    (dot - newPos).getDistanceSquared() <= hitRadiusSq
                                }

                                if (hitDot != -1 && hitDot !in selectedDots) {
                                    // Intermediate dot detection
                                    if (selectedDots.isNotEmpty()) {
                                        val lastDotIndex = selectedDots.last()
                                        val lastDot = dots[lastDotIndex]
                                        val currentDot = dots[hitDot]

                                        // Check if there's a dot exactly in the middle
                                        val midX = (lastDot.x + currentDot.x) / 2
                                        val midY = (lastDot.y + currentDot.y) / 2
                                        val midOffset = Offset(midX, midY)

                                        val midDotIndex = dots.indexOfFirst { dot ->
                                            (dot - midOffset).getDistanceSquared() <
                                                1f // Precise center check
                                        }

                                        if (midDotIndex != -1 && midDotIndex !in selectedDots) {
                                            selectedDots = selectedDots + midDotIndex
                                        }
                                    }
                                    selectedDots = selectedDots + hitDot
                                }
                            }
                        },
                        onDragEnd = {
                            if (isDrawing) {
                                isDrawing = false
                                currentTouchPos = null
                                onPatternComplete(selectedDots)
                            }
                        },
                        onDragCancel = {
                            isDrawing = false
                            currentTouchPos = null
                            selectedDots = emptyList()
                        },
                    )
                }
    ) {
        // Draw connecting lines
        val effectiveLineColor = if (isError) errorColor else lineColor
        if (selectedDots.size > 1) {
            for (i in 0 until selectedDots.size - 1) {
                val p1 = dots[selectedDots[i]]
                val p2 = dots[selectedDots[i + 1]]
                drawLine(
                    color = effectiveLineColor,
                    start = p1,
                    end = p2,
                    strokeWidth = 20f,
                    cap = StrokeCap.Round,
                )
            }
        }

        // Draw line from last selected dot to current touch position
        if (isDrawing && currentTouchPos != null && selectedDots.isNotEmpty()) {
            val lastDot = dots[selectedDots.last()]
            drawLine(
                color = effectiveLineColor.copy(alpha = 0.5f),
                start = lastDot,
                end = currentTouchPos!!,
                strokeWidth = 20f,
                cap = StrokeCap.Round,
            )
        }

        // Draw dots
        val effectiveDotColor = if (isError) errorColor else dotColor
        for (i in 0 until 9) {
            val isSelected = i in selectedDots
            val dotRadius = if (isSelected) 30f else 15f
            val color = if (isSelected) effectiveDotColor else effectiveDotColor.copy(alpha = 0.3f)

            drawCircle(
                color = color,
                radius = dotRadius,
                center = dots[i],
            )

            // Draw outer ring if selected
            if (isSelected) {
                drawCircle(
                    color = effectiveDotColor.copy(alpha = 0.5f),
                    radius = 50f,
                    center = dots[i],
                    style = Stroke(width = 5f),
                )
            }
        }
    }
}
