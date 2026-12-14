package com.touchlock.presentation.overlay

/**
 * The overlay must not be added until this returns. A failed read fails closed: the service is only
 * started when the lock should already be on.
 */
internal fun shieldBeforeFirstFrame(read: () -> Boolean): Boolean =
    try {
        read()
    } catch (_: Exception) {
        true
    }
