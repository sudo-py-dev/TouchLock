package com.touchlock.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.touchlock.model.AppLanguage
import com.touchlock.model.AppTheme

/** The app's settings and lock state. There is always exactly one row (id = 1). */
@Entity(tableName = "pin_config")
data class PinConfig(
    @PrimaryKey val id: Int = 1,
    /** BCrypt hash of the PIN, never the raw PIN. Empty until one has been saved. */
    val pinHash: String = "",
    /** Number of consecutive wrong attempts since last success */
    val failedAttempts: Int = 0,
    /** Epoch ms when lockout expires (0 = not locked out) */
    val lockoutUntilMs: Long = 0L,
    /** The user-selected app theme */
    @ColumnInfo(name = "app_theme") val appTheme: AppTheme = AppTheme.SYSTEM,
    /** The user-selected app language */
    @ColumnInfo(name = "app_language") val appLanguage: AppLanguage = AppLanguage.SYSTEM,
    /** True only after a successful engage, cleared only after a successful unlock. */
    @ColumnInfo(name = "shield_active") val shieldActive: Boolean = false,
    /** Opt-in. Volume down opens the unlock screen. It never unlocks by itself. */
    @ColumnInfo(name = "volume_shortcut") val volumeShortcut: Boolean = false,
    /** Epoch ms of the latest failed attempt. 0 when the lockout counter is clear. */
    @ColumnInfo(name = "last_attempt_ms") val lastAttemptMs: Long = 0L,
) {
    val hasPin: Boolean
        get() = pinHash.isNotBlank()
}
