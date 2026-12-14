package com.touchlock.presentation.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.LayoutDirection
import com.touchlock.R
import com.touchlock.presentation.theme.Alpha
import com.touchlock.presentation.theme.IconSize
import com.touchlock.presentation.theme.LayoutFraction
import com.touchlock.presentation.theme.LayoutSize
import com.touchlock.presentation.theme.Spacing
import com.touchlock.presentation.theme.TouchLockShape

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
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val confirm = text == "OK"
    val glowLevel =
        if (!enabled) Alpha.none
        else if (pressed || confirm) {
            if (pressed) Alpha.glowPressed else Alpha.glowActive
        } else Alpha.none
    val foreground =
        when {
            !enabled -> scheme.onSurfaceVariant
            confirm -> scheme.primary
            else -> scheme.onSurface
        }
    Box(
        modifier
            .glassMaterial(
                tone = GlassTone.Regular,
                shape = TouchLockShape.pill,
                glow =
                    when {
                        !enabled -> GlassGlowKind.None
                        confirm -> GlassGlowKind.Accent
                        pressed -> GlassGlowKind.Accent
                        else -> GlassGlowKind.None
                    },
                glowLevel = glowLevel,
                rim =
                    if (confirm && enabled) scheme.primary.copy(alpha = Alpha.rimActive) else null,
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (text == "DEL") {
            Icon(
                Icons.AutoMirrored.Filled.Backspace,
                contentDescription = stringResource(R.string.del_button),
                modifier = Modifier.size(IconSize.large),
                tint = foreground,
            )
        } else {
            Text(
                text = if (text == "OK") stringResource(R.string.ok_button) else text,
                style =
                    if (text == "OK") MaterialTheme.typography.labelLarge
                    else MaterialTheme.typography.titleLarge,
                maxLines = 1,
                color = foreground,
            )
        }
    }
}
