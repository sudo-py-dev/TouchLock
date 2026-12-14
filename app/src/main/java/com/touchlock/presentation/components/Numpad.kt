package com.touchlock.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.ripple.rememberRipple
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import com.touchlock.R
import com.touchlock.presentation.icons.TouchLockIcons
import com.touchlock.presentation.theme.Feedback
import com.touchlock.presentation.theme.IconSize
import com.touchlock.presentation.theme.LayoutFraction
import com.touchlock.presentation.theme.LayoutSize
import com.touchlock.presentation.theme.LocalTextColors
import com.touchlock.presentation.theme.Spacing
import com.touchlock.presentation.theme.TouchLockShape
import com.touchlock.presentation.theme.confirm
import com.touchlock.presentation.theme.tick

private val NumpadRows =
    listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf("DEL", "0", "OK"),
    )

@Composable
internal fun Numpad(
    enabled: Boolean,
    confirmEnabled: Boolean,
    onDigit: (String) -> Unit,
    onDelete: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            modifier.widthIn(max = LayoutSize.numpadMaxWidth).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Spacing.medium),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            NumpadRows.forEach { row ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
                ) {
                    row.forEach { key ->
                        NumpadKey(
                            text = key,
                            enabled = enabled && (key != "OK" || confirmEnabled),
                            onClick = {
                                when (key) {
                                    "DEL" -> onDelete()
                                    "OK" -> onConfirm()
                                    else -> onDigit(key)
                                }
                            },
                            modifier =
                                Modifier.weight(LayoutFraction.fill)
                                    .aspectRatio(LayoutFraction.square),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NumpadKey(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val ink = LocalTextColors.current
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val confirm = text == "OK" && enabled
    val foreground =
        when {
            !enabled -> ink.disabled
            confirm -> ink.onAccent
            else -> ink.primary
        }
    val face =
        if (confirm) {
            Modifier.clip(TouchLockShape.pill).background(scheme.primary)
        } else {
            Modifier.glassMaterial(
                tone = GlassTone.Strong,
                shape = TouchLockShape.pill,
                floating = false,
            )
        }
    Box(
        modifier
            .then(face)
            .clickable(
                interactionSource = interaction,
                indication = rememberRipple(bounded = true, color = foreground),
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    if (confirm) haptics.confirm() else haptics.tick()
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (text == "DEL") {
            Icon(
                TouchLockIcons.Backspace,
                contentDescription = stringResource(R.string.del_button),
                modifier = Modifier.size(IconSize.large),
                tint = foreground,
            )
        } else {
            Text(
                text = if (text == "OK") stringResource(R.string.ok_button) else text,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = foreground,
            )
        }
    }
}
