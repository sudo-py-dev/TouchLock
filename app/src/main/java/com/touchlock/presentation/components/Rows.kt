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
import com.touchlock.presentation.theme.Alpha
import com.touchlock.presentation.theme.IconSize
import com.touchlock.presentation.theme.LayoutFraction
import com.touchlock.presentation.theme.LayoutSize
import com.touchlock.presentation.theme.LocalTextColors
import com.touchlock.presentation.theme.Motion
import com.touchlock.presentation.theme.Spacing
import com.touchlock.presentation.theme.TouchLockColor
import com.touchlock.presentation.theme.TouchLockShape

@Composable
internal fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier.fillMaxWidth(),
        style = MaterialTheme.typography.titleLarge,
        color = LocalTextColors.current.primary,
    )
}

/** Title with an optional caption under it, as used inside settings rows. */
@Composable
internal fun TitleDetail(title: String, detail: String?, modifier: Modifier = Modifier) {
    val text = LocalTextColors.current
    Column(modifier) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = text.primary)
        if (detail != null) {
            Text(detail, style = MaterialTheme.typography.labelMedium, color = text.secondary)
        }
    }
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
    val text = LocalTextColors.current
    Row(
        modifier
            .fillMaxWidth()
            .clip(TouchLockShape.md)
            .background(if (selected) scheme.surfaceContainerHigh else TouchLockColor.clear)
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .minimumInteractiveComponentSize()
            .defaultMinSize(minHeight = LayoutSize.minTouch)
            .padding(horizontal = Spacing.medium, vertical = Spacing.small),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
    ) {
        if (icon != null) {
            Icon(
                icon,
                contentDescription = null,
                tint = text.primary,
                modifier = Modifier.size(IconSize.large),
            )
        }
        TitleDetail(label, detail, Modifier.weight(LayoutFraction.fill))
        Box(Modifier.size(IconSize.large), contentAlignment = Alignment.Center) {
            if (selected) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = null,
                    tint = text.accent,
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
            .padding(horizontal = Spacing.large, vertical = Spacing.small),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
    ) {
        val text = LocalTextColors.current
        Icon(
            icon,
            contentDescription = null,
            tint = text.primary,
            modifier = Modifier.size(IconSize.large),
        )
        Text(
            title,
            modifier = Modifier.weight(LayoutFraction.fill),
            style = MaterialTheme.typography.labelLarge,
            color = text.primary,
        )
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = text.secondary,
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
                rim = content.copy(alpha = Alpha.chromeRim),
                floating = false,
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
    val text = LocalTextColors.current
    Row(
        modifier.fillMaxWidth().heightIn(min = LayoutSize.pinIndicatorHeight),
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count) { index ->
            val target =
                when {
                    isError -> text.error
                    index < filled -> text.accent
                    else -> text.disabled
                }
            val color by animateColorAsState(target, Motion.quick(), label = "pin-dot")
            Box(Modifier.size(LayoutSize.pinDot).clip(TouchLockShape.pill).background(color))
        }
    }
}
