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
import com.touchlock.unlock.UnlockDialog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/** Everything the overlay window draws: the lock button, the shield, and the code screen. */
@Composable
internal fun OverlayContent(
    state: OverlayState,
    setupVisible: StateFlow<Boolean>,
    lockoutUntil: Flow<Long>,
    isDeviceSecure: () -> Boolean,
    onOpenDialog: () -> Unit,
    onCloseDialog: () -> Unit,
    onEngage: () -> Unit,
    onDisarm: () -> Unit,
    onRecover: () -> Unit,
    onValidatePin: suspend (String) -> PinValidationResult,
) {
    val shieldActive by state.shieldActive.collectAsState()
    val showingDialog by state.dialogOpen.collectAsState()
    val secrets by state.unlockSecrets.collectAsState()
    val shortcut by state.volumeShortcut.collectAsState()
    val unreadable by state.databaseUnreadable.collectAsState()
    val recoveryInProgress by state.recoveryBusy.collectAsState()
    val lockedUntil by lockoutUntil.collectAsState(initial = 0L)
    val recoveryAvailable =
        isDeviceSecure() && (unreadable || lockedUntil <= System.currentTimeMillis())

    OverlayKeys(state, shieldActive, showingDialog, shortcut, onOpenDialog)

    TouchLockTheme {
        val isSetupVisible by setupVisible.collectAsState()
        if (showingDialog) {
            UnlockDialog(
                authMethod = secrets.active,
                recoveryAvailable = recoveryAvailable,
                recoveryEnabled = !recoveryInProgress,
                onUnlockSuccess = onDisarm,
                onCancel = onCloseDialog,
                onRecover = onRecover,
                onValidatePin = onValidatePin,
            )
        } else if (!isSetupVisible || shieldActive) {
            InvisibleOverlay(
                isShieldActive = shieldActive,
                onToggleShield = {
                    if (shieldActive) {
                        onOpenDialog()
                    } else if (state.unlockSecrets.value.isUsable()) {
                        onEngage()
                    }
                },
            )
        }
    }
}

/** Takes focus when keys matter, and lets volume down open the code screen if opted in. */
@Composable
private fun OverlayKeys(
    state: OverlayState,
    shieldActive: Boolean,
    showingDialog: Boolean,
    shortcut: Boolean,
    onOpenDialog: () -> Unit,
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
                onOpenDialog()
                true
            } else {
                false
            }
        }
        onDispose { view.setOnKeyListener(null) }
    }
}
