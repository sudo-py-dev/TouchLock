package com.touchlock.presentation.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes

internal object TouchLockShape {
    val xs = RoundedCornerShape(TouchLockCorner.xs)
    val sm = RoundedCornerShape(TouchLockCorner.sm)
    val md = RoundedCornerShape(TouchLockCorner.md)
    val lg = RoundedCornerShape(TouchLockCorner.lg)
    val xl = RoundedCornerShape(TouchLockCorner.xl)
    val pill = CircleShape
}

internal val TouchLockShapes =
    Shapes(
        extraSmall = TouchLockShape.xs,
        small = TouchLockShape.sm,
        medium = TouchLockShape.md,
        large = TouchLockShape.lg,
        extraLarge = TouchLockShape.xl,
    )
