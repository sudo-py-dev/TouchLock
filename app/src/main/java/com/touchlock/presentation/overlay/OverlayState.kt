package com.touchlock.presentation.overlay

import com.touchlock.domain.model.AuthMethod
import com.touchlock.domain.model.UnlockSecrets
import kotlinx.coroutines.flow.MutableStateFlow

/** What the overlay is showing. The service writes it; the window, touches, and UI read it. */
internal class OverlayState {
    val shieldActive = MutableStateFlow(false)
    val dialogOpen = MutableStateFlow(false)
    val unlockSecrets =
        MutableStateFlow(UnlockSecrets(AuthMethod.PIN, pinSaved = false, patternSaved = false))
    val volumeShortcut = MutableStateFlow(false)
    val recoveryBusy = MutableStateFlow(false)
    val databaseUnreadable = MutableStateFlow(false)
}
