package com.touchlock.domain.model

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
    VOLUME_DOWN,
}

/** Supported app themes. */
enum class AppTheme {
    SYSTEM,
    LIGHT,
    DARK,
}

/** Supported app languages. */
enum class AppLanguage {
    SYSTEM,
    EN,
    HE,
    RU,
    HI,
}
