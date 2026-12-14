package com.touchlock.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import com.touchlock.presentation.theme.Alpha
import com.touchlock.presentation.theme.IconSize
import com.touchlock.presentation.theme.LayoutFraction
import com.touchlock.presentation.theme.LayoutSize
import com.touchlock.presentation.theme.Motion
import com.touchlock.presentation.theme.Spacing
import com.touchlock.presentation.theme.TouchLockShape

@Composable
internal fun IconWell(
    icon: ImageVector,
    content: Color,
    modifier: Modifier = Modifier,
    size: Dp = LayoutSize.statusIconContainer,
    contentDescription: String? = null,
) {
    Box(
        modifier.size(size).glassMaterial(tone = GlassTone.Regular, shape = TouchLockShape.pill),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = contentDescription,
            tint = content,
            modifier = Modifier.size(IconSize.large),
        )
    }
}

@Composable
internal fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier.fillMaxWidth(),
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
internal fun SelectionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
    icon: ImageVector? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val content = scheme.onSurface
    val detailColor = scheme.onSurfaceVariant
    Row(
        modifier
            .fillMaxWidth()
            .glassMaterial(
                tone = GlassTone.Regular,
                shape = TouchLockShape.md,
                glow = if (selected) GlassGlowKind.Accent else GlassGlowKind.None,
                glowLevel = if (selected) Alpha.glowActive else Alpha.none,
                rim = if (selected) scheme.primary.copy(alpha = Alpha.rimActive) else null,
            )
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .minimumInteractiveComponentSize()
            .defaultMinSize(minHeight = LayoutSize.minTouch)
            .padding(horizontal = Spacing.medium, vertical = Spacing.small),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
    ) {
        if (icon != null) {
            IconWell(
                icon = icon,
                content = if (selected) scheme.primary else content,
                size = LayoutSize.methodIconContainer,
            )
        }
        Column(Modifier.weight(LayoutFraction.fill)) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = content)
            if (detail != null) {
                Text(detail, style = MaterialTheme.typography.labelSmall, color = detailColor)
            }
        }
        Box(Modifier.size(IconSize.large), contentAlignment = Alignment.Center) {
            if (selected) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = null,
                    tint = scheme.primary,
                    modifier = Modifier.size(IconSize.large),
                )
            }
        }
    }
}

@Composable
internal fun GlassListRow(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = LayoutSize.minTouch)
            .clickable(onClick = onClick)
            .padding(horizontal = Spacing.large, vertical = Spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(IconSize.large),
        )
        Text(
            title,
            modifier = Modifier.weight(LayoutFraction.fill),
            style = MaterialTheme.typography.bodyLarge,
        )
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(IconSize.large),
        )
    }
}

@Composable
internal fun ToneBanner(
    text: String,
    content: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .fillMaxWidth()
            .glassMaterial(
                tone = GlassTone.Strong,
                shape = TouchLockShape.md,
                glow = GlassGlowKind.Critical,
                glowLevel = Alpha.glowActive,
                rim = content.copy(alpha = Alpha.rimActive),
            )
            .padding(Spacing.large),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = content,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
internal fun PinDots(
    count: Int,
    filled: Int,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier.fillMaxWidth().heightIn(min = LayoutSize.pinIndicatorHeight),
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count) { index ->
            val target =
                when {
                    isError -> scheme.error
                    index < filled -> scheme.tertiary
                    else -> scheme.outlineVariant
                }
            val color by animateColorAsState(target, Motion.quick(), label = "pin-dot")
            Box(Modifier.size(LayoutSize.pinDot).clip(TouchLockShape.pill).background(color))
        }
    }
}
