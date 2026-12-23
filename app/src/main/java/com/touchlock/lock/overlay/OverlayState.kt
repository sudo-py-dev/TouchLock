package com.touchlock.lock.overlay

import kotlinx.coroutines.flow.MutableStateFlow

/** What the overlay is showing. The service writes it; the window, touches, and UI read it. */
internal class OverlayState {
    val shieldActive = MutableStateFlow(false)
    val dialogOpen = MutableStateFlow(false)
    /** Null until the database has answered. */
    val pinSaved = MutableStateFlow<Boolean?>(null)
    val volumeShortcut = MutableStateFlow(false)
    val phoneUnlockBusy = MutableStateFlow(false)
    val databaseUnreadable = MutableStateFlow(false)
}
