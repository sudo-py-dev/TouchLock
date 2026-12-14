package com.touchlock.presentation.overlay

import kotlinx.coroutines.CancellationException

/** What the database said about the shield before the overlay is corrected. */
internal enum class ShieldRead {
    ON,
    OFF,
    UNREADABLE,
}

/**
 * The first overlay frame is the full shield. This read then runs off the main thread. A failed
 * read stays [ShieldRead.UNREADABLE] so the shield remains up until the phone PIN, pattern, or
 * password dismisses it.
 */
internal suspend fun shieldBeforeFirstFrame(read: suspend () -> Boolean): ShieldRead =
    try {
        if (read()) ShieldRead.ON else ShieldRead.OFF
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        ShieldRead.UNREADABLE
    }
