package com.touchlock.unlock.phone

/** What to do with the shrunk overlay when the phone unlock activity changes lifecycle state. */
internal enum class PromptExit {
    IGNORE,
    CANCEL,
}

/**
 * The system PIN screen covers this activity, so the first stop is the prompt itself. A stop before
 * that handoff, a return without a result, or destruction without a callback restores the shield.
 */
internal fun promptStopAction(
    awaitingSystemUi: Boolean,
    alreadyPublished: Boolean,
): PromptExit {
    if (alreadyPublished || awaitingSystemUi) return PromptExit.IGNORE
    return PromptExit.CANCEL
}

internal fun promptResumeAction(
    leftForSystemUi: Boolean,
    alreadyPublished: Boolean,
): PromptExit {
    if (alreadyPublished || !leftForSystemUi) return PromptExit.IGNORE
    return PromptExit.CANCEL
}

internal fun promptDestroyAction(
    alreadyPublished: Boolean,
    changingConfigurations: Boolean = false,
): PromptExit {
    if (alreadyPublished || changingConfigurations) return PromptExit.IGNORE
    return PromptExit.CANCEL
}
