package com.touchlock.model

/** Result of a PIN validation attempt. */
data class PinValidationResult(
    val isValid: Boolean,
    val attemptsRemaining: Int,
    /** Null when not locked out; epoch-ms timestamp when lockout ends. */
    val cooldownUntilMs: Long?,
)

/** Authentication methods available for parents to unlock the child-lock. */
enum class AuthMethod {
    PIN,
    PATTERN,
}
