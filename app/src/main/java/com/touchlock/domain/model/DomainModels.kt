package com.touchlock.domain.model

/**
 * Domain representation of an installed app (decoupled from Room entity).
 */
data class AppInfo(
    val packageName: String,
    val appName: String,
    val isApproved: Boolean,
)

/**
 * Result of a PIN validation attempt.
 */
data class PinValidationResult(
    val isValid: Boolean,
    val attemptsRemaining: Int,
    /** Null when not locked out; epoch-ms timestamp when lockout ends. */
    val cooldownUntilMs: Long?,
)

/**
 * Parent-configurable session and security settings.
 */
data class ParentSettings(
    val sessionLimitMinutes: Int = 60,
    val sessionTimerEnabled: Boolean = true,
    val bedtimeEnabled: Boolean = false,
    val bedtimeHour: Int = 21,
    val bedtimeMinute: Int = 0,
)

/**
 * High-level lock state of the device.
 */
sealed class DeviceLockState {
    /** Lock screen visible; child has not unlocked. */
    object Locked : DeviceLockState()
    /** Child has completed the unlock sequence; launcher is active. */
    object ChildSession : DeviceLockState()
    /** Parent has entered the PIN; parent dashboard is visible. */
    object ParentSession : DeviceLockState()
}

/**
 * Authentication methods available for parents to unlock the child-lock.
 */
enum class AuthMethod {
    PIN,
    PATTERN,
    VOLUME_DOWN
}

/**
 * Supported app themes.
 */
enum class AppTheme {
    SYSTEM,
    LIGHT,
    DARK
}

/**
 * Supported app languages.
 */
enum class AppLanguage {
    SYSTEM,
    EN,
    HE,
    RU,
    HI
}
