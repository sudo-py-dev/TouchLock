package com.touchlock.presentation.setup

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import com.touchlock.R
import com.touchlock.presentation.components.GlassCard
import com.touchlock.presentation.components.GlassTone
import com.touchlock.presentation.components.glassMaterial
import com.touchlock.presentation.components.pressScale
import com.touchlock.presentation.theme.IconSize
import com.touchlock.presentation.theme.LayoutFraction
import com.touchlock.presentation.theme.LocalTextColors
import com.touchlock.presentation.theme.Spacing
import com.touchlock.presentation.theme.TouchLockShape
import com.touchlock.presentation.theme.confirm

@Composable
internal fun PermissionStatusCard(
    title: String,
    ready: Boolean,
    status: String,
    icon: ImageVector,
    onFix: () -> Unit,
) {
    val text = LocalTextColors.current
    val statusColor = if (ready) text.primary else text.error
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = statusColor,
                modifier = Modifier.size(IconSize.large),
            )
            Column(Modifier.weight(LayoutFraction.fill)) {
                Text(
                    title,
                    style = MaterialTheme.typography.labelMedium,
                    color = text.secondary,
                )
                Text(status, style = MaterialTheme.typography.titleSmall, color = statusColor)
            }
            if (ready) {
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = text.accent,
                    modifier = Modifier.size(IconSize.large),
                )
            } else {
                PermissionFixButton(onClick = onFix)
            }
        }
    }
}

/** Trailing action on a permission row. A pill, not the square text-button shape. */
@Composable
private fun PermissionFixButton(onClick: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    Box(Modifier.minimumInteractiveComponentSize(), contentAlignment = Alignment.Center) {
        Text(
            stringResource(R.string.fix_button),
            style = MaterialTheme.typography.labelLarge,
            color = LocalTextColors.current.accent,
            modifier =
                Modifier.pressScale(interaction)
                    .glassMaterial(
                        tone = GlassTone.Strong,
                        shape = TouchLockShape.pill,
                        floating = false,
                    )
                    .clickable(
                        interactionSource = interaction,
                        indication = LocalIndication.current,
                        onClick = {
                            haptics.confirm()
                            onClick()
                        },
                    )
                    .padding(horizontal = Spacing.medium, vertical = Spacing.small),
        )
    }
}
