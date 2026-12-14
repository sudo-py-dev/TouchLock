package com.touchlock.presentation.recovery

/** What to do with the shrunk overlay when the recovery activity changes lifecycle state. */
internal enum class RecoveryStop {
    IGNORE,
    CANCEL,
}

/**
 * The system PIN screen covers this activity, so the first stop is the prompt itself. A stop before
 * that handoff, a return without a result, or destruction without a callback restores the shield.
 */
internal fun recoveryStopAction(
    awaitingSystemUi: Boolean,
    alreadyPublished: Boolean,
): RecoveryStop {
    if (alreadyPublished || awaitingSystemUi) return RecoveryStop.IGNORE
    return RecoveryStop.CANCEL
}

internal fun recoveryResumeAction(
    leftForSystemUi: Boolean,
    alreadyPublished: Boolean,
): RecoveryStop {
    if (alreadyPublished || !leftForSystemUi) return RecoveryStop.IGNORE
    return RecoveryStop.CANCEL
}

internal fun recoveryDestroyAction(
    alreadyPublished: Boolean,
    changingConfigurations: Boolean = false,
): RecoveryStop {
    if (alreadyPublished || changingConfigurations) return RecoveryStop.IGNORE
    return RecoveryStop.CANCEL
}
