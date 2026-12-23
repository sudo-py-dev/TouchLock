package com.touchlock.lock.overlay

import android.view.KeyEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalView
import com.touchlock.model.PinValidationResult
import com.touchlock.ui.theme.TouchLockTheme
import com.touchlock.unlock.pin.PinUnlockDialog
import kotlinx.coroutines.flow.StateFlow

/** Everything the overlay window draws: the lock button, the shield, and the PIN screen. */
@Composable
internal fun OverlayContent(
    state: OverlayState,
    setupVisible: StateFlow<Boolean>,
    onUnlock: () -> Unit,
    onCloseDialog: () -> Unit,
    onEngage: () -> Unit,
    onDisarm: () -> Unit,
    onValidatePin: suspend (String) -> PinValidationResult,
) {
    val shieldActive by state.shieldActive.collectAsState()
    val showingDialog by state.dialogOpen.collectAsState()
    val shortcut by state.volumeShortcut.collectAsState()

    OverlayKeys(state, shieldActive, showingDialog, shortcut, onUnlock)

    TouchLockTheme {
        val isSetupVisible by setupVisible.collectAsState()
        if (showingDialog) {
            PinUnlockDialog(
                onUnlockSuccess = onDisarm,
                onCancel = onCloseDialog,
                onValidatePin = onValidatePin,
            )
        } else if (!isSetupVisible || shieldActive) {
            InvisibleOverlay(
                isShieldActive = shieldActive,
                onToggleShield = { if (shieldActive) onUnlock() else onEngage() },
            )
        }
    }
}

/** Takes focus when keys matter, and lets volume down open the unlock screen if opted in. */
@Composable
private fun OverlayKeys(
    state: OverlayState,
    shieldActive: Boolean,
    showingDialog: Boolean,
    shortcut: Boolean,
    onUnlock: () -> Unit,
) {
    val view = LocalView.current
    LaunchedEffect(shieldActive, showingDialog, shortcut) {
        if (showingDialog || (shieldActive && shortcut)) {
            view.requestFocus()
        }
    }
    DisposableEffect(view, shortcut) {
        view.setOnKeyListener { _, keyCode, event ->
            val volumeDown =
                shortcut &&
                    keyCode == KeyEvent.KEYCODE_VOLUME_DOWN &&
                    event.action == KeyEvent.ACTION_DOWN
            if (volumeDown && state.shieldActive.value && !state.dialogOpen.value) {
                onUnlock()
                true
            } else {
                false
            }
        }
        onDispose { view.setOnKeyListener(null) }
    }
}
