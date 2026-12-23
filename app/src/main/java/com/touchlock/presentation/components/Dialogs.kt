package com.touchlock.presentation.components

import android.os.Build
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.touchlock.presentation.theme.Alpha
import com.touchlock.presentation.theme.Blur
import com.touchlock.presentation.theme.BlurCapability
import com.touchlock.presentation.theme.IconSize
import com.touchlock.presentation.theme.LayoutSize
import com.touchlock.presentation.theme.LocalGlassColors
import com.touchlock.presentation.theme.LocalTextColors
import com.touchlock.presentation.theme.Motion
import com.touchlock.presentation.theme.Spacing
import com.touchlock.presentation.theme.TouchLockShape

@Composable
internal fun GlassDialog(
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val visible = remember { MutableTransitionState(false) }
    var closing by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible.targetState = true }
    LaunchedEffect(closing) {
        if (closing) visible.targetState = false
    }
    LaunchedEffect(visible.currentState, visible.targetState, closing) {
        if (closing && !visible.currentState && !visible.targetState) {
            onDismissRequest()
        }
    }
    Dialog(
        onDismissRequest = { closing = true },
        properties =
            DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
                dismissOnClickOutside = false,
            ),
    ) {
        val view = LocalView.current
        val blurPx = with(LocalDensity.current) { Blur.radius.roundToPx() }
        SideEffect {
            val window = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
            window.setDimAmount(Alpha.none)
            val manager = window.windowManager
            if (
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    manager != null &&
                    BlurCapability.crossWindowBlurEnabled(manager)
            ) {
                window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                val params = window.attributes
                params.blurBehindRadius = blurPx
                window.attributes = params
            }
        }
        val glass = LocalGlassColors.current
        Box(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier.matchParentSize().background(glass.scrim).pointerInput(Unit) {
                    detectTapGestures { closing = true }
                }
            )
            AnimatedVisibility(
                visibleState = visible,
                enter =
                    fadeIn(Motion.gentle()) +
                        scaleIn(Motion.gentle(), initialScale = Motion.enterScale),
                exit =
                    fadeOut(Motion.exit()) +
                        scaleOut(Motion.exit(), targetScale = Motion.enterScale),
            ) {
                DialogPanel(content = content)
            }
        }
    }
}

/** The one dialog body: width, scrolling, glass, padding, and spacing. */
@Composable
internal fun DialogPanel(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .padding(Spacing.screen)
            .widthIn(max = LayoutSize.dialogMaxWidth)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
    ) {
        GlassSurface(
            modifier = Modifier.fillMaxWidth(),
            tone = GlassTone.Dialog,
            shape = TouchLockShape.xl,
        ) {
            Column(
                Modifier.padding(Spacing.large),
                verticalArrangement = Arrangement.spacedBy(Spacing.large),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = content,
            )
        }
    }
}

/** Error line shown under a PIN or pattern entry. */
@Composable
internal fun DialogError(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = LocalTextColors.current.error,
        textAlign = TextAlign.Center,
    )
}

@Composable
internal fun DialogHeading(title: String, detail: String? = null, icon: ImageVector? = null) {
    val text = LocalTextColors.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
    ) {
        if (icon != null) {
            Icon(
                icon,
                contentDescription = null,
                tint = text.primary,
                modifier = Modifier.size(IconSize.large),
            )
        }
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            color = text.primary,
            textAlign = TextAlign.Center,
        )
        if (detail != null) {
            Text(
                detail,
                style = MaterialTheme.typography.bodyMedium,
                color = text.secondary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DialogActions(content: @Composable () -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.small, Alignment.End),
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
    ) {
        content()
    }
}
