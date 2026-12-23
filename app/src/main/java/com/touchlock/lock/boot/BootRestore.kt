package com.touchlock.lock.boot

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

/**
 * Reads the persisted shield and starts the overlay. A Room failure is retried. A clear "off"
 * result is not an error and does not start the overlay. If every read fails, the overlay still
 * starts so a locked phone does not come back unlocked.
 */
internal suspend fun restoreOverlayAfterBoot(
    attempts: Int = 3,
    backoffMs: Long = 200L,
    pause: suspend (Long) -> Unit = { delay(it) },
    readShield: suspend () -> Boolean,
    canDrawOverlays: () -> Boolean,
    startOverlay: () -> Unit,
): Boolean {
    repeat(attempts) { index ->
        try {
            if (readShield() && canDrawOverlays()) startOverlay()
            return true
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            if (index == attempts - 1) {
                if (canDrawOverlays()) startOverlay()
                return false
            }
            pause(backoffMs * (index + 1))
        }
    }
    return false
}
