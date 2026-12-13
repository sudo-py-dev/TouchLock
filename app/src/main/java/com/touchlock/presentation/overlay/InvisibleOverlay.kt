package com.touchlock.presentation.overlay

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.touchlock.R

@Composable
fun InvisibleOverlay(
    isShieldActive: Boolean,
    topSafeArea: androidx.compose.ui.unit.Dp = 0.dp,
    bottomSafeArea: androidx.compose.ui.unit.Dp = 0.dp,
    onToggleShield: () -> Unit,
) {
    val bgColor by
        animateColorAsState(
            targetValue =
                if (isShieldActive) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.8f)
                else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f),
            label = "bgColor",
        )
    val iconColor by
        animateColorAsState(
            targetValue =
                if (isShieldActive) MaterialTheme.colorScheme.onErrorContainer
                else MaterialTheme.colorScheme.onPrimaryContainer,
            label = "iconColor",
        )

    Box(
        modifier =
            if (isShieldActive) {
                Modifier.fillMaxSize()
                    .background(Color.Transparent)
                    .clickable(enabled = true, onClick = {}) // Consume all touches!
            } else {
                Modifier.wrapContentSize().padding(top = topSafeArea + 16.dp, end = 16.dp)
            },
        contentAlignment = Alignment.TopEnd,
    ) {
        // Floating toggle button
        IconButton(
            onClick = onToggleShield,
            modifier =
                Modifier.run {
                        if (isShieldActive)
                            align(Alignment.TopEnd).padding(top = topSafeArea + 16.dp, end = 16.dp)
                        else this
                    }
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(bgColor),
        ) {
            Icon(
                imageVector = if (isShieldActive) Icons.Default.Lock else Icons.Default.LockOpen,
                contentDescription =
                    if (isShieldActive) stringResource(R.string.unlock_shield)
                    else stringResource(R.string.lock_shield),
                tint = iconColor,
                modifier = Modifier.size(28.dp),
            )
        }
    }
}
