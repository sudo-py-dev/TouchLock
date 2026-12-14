package com.touchlock.presentation.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.HorizontalDivider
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
import com.touchlock.presentation.theme.LocalGlassColors
import com.touchlock.presentation.theme.Motion
import com.touchlock.presentation.theme.Spacing
import com.touchlock.presentation.theme.Stroke
import com.touchlock.presentation.theme.TouchLockShape

@Composable
internal fun IconWell(
    icon: ImageVector,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier,
    size: Dp = LayoutSize.statusIconContainer,
    contentDescription: String? = null,
) {
    Box(
        modifier.size(size).clip(TouchLockShape.pill).background(container),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = contentDescription,
            tint = content,
            modifier = Modifier.size(IconSize.medium),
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
    val glass = LocalGlassColors.current
    val background = if (selected) scheme.tertiaryContainer else glass.fill
    val content = if (selected) scheme.onTertiaryContainer else scheme.onSurface
    val border = if (selected) scheme.tertiary else glass.stroke
    val detailColor = if (selected) scheme.onTertiaryContainer else scheme.onSurfaceVariant
    Row(
        modifier
            .fillMaxWidth()
            .clip(TouchLockShape.md)
            .background(background)
            .border(Stroke.hairline, border, TouchLockShape.md)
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
                container = content.copy(alpha = Alpha.iconWell),
                content = content,
                size = LayoutSize.methodIconContainer,
            )
        }
        Column(Modifier.weight(LayoutFraction.fill)) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = content)
            if (detail != null) {
                Text(detail, style = MaterialTheme.typography.labelSmall, color = detailColor)
            }
        }
        Box(Modifier.size(IconSize.small), contentAlignment = Alignment.Center) {
            if (selected) {
                Icon(Icons.Default.Check, contentDescription = null, tint = content)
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
    showDivider: Boolean = false,
) {
    Column(modifier.fillMaxWidth()) {
        if (showDivider) {
            HorizontalDivider(
                thickness = Stroke.hairline,
                color = MaterialTheme.colorScheme.outlineVariant,
            )
        }
        Row(
            Modifier.fillMaxWidth()
                .defaultMinSize(minHeight = LayoutSize.minTouch)
                .clickable(onClick = onClick)
                .padding(horizontal = Spacing.large, vertical = Spacing.medium),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary,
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
                modifier = Modifier.size(IconSize.medium),
            )
        }
    }
}

@Composable
internal fun ToneBanner(
    text: String,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .fillMaxWidth()
            .clip(TouchLockShape.md)
            .background(container)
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
