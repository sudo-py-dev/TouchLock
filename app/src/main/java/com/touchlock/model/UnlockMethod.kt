package com.touchlock.model

/** How the lock is opened. The phone's own screen lock always wins when it exists. */
enum class UnlockMethod {
    /** The fingerprint, face, PIN, pattern, or password already set up on the phone. */
    PHONE_LOCK,

    /** TouchLock's own PIN, offered only on a phone without a screen lock. */
    PIN,

    /** Neither exists yet, so the lock must not turn on. */
    NONE,
}

internal fun unlockMethod(phoneSecure: Boolean, pinSaved: Boolean): UnlockMethod =
    when {
        phoneSecure -> UnlockMethod.PHONE_LOCK
        pinSaved -> UnlockMethod.PIN
        else -> UnlockMethod.NONE
    }

/** Result of a PIN attempt. */
data class PinValidationResult(
    val isValid: Boolean,
    val attemptsRemaining: Int,
    /** Null when not locked out; epoch-ms timestamp when lockout ends. */
    val cooldownUntilMs: Long?,
)
