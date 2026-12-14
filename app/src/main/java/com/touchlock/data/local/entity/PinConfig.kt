package com.touchlock.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.touchlock.domain.model.AuthMethod

/**
 * Stores the parent PIN configuration and lockout state. There is always exactly one row (id = 1).
 * The PIN hash is a jBCrypt hash — never the raw PIN.
 */
@Entity(tableName = "pin_config")
data class PinConfig(
    @PrimaryKey val id: Int = 1,
    /** BCrypt hash of the PIN. Empty until a PIN has been saved. */
    val pinHash: String = "",
    /** Whether [pinHash] is a real PIN. Independent of the active method. */
    val isPinSet: Boolean = false,
    /** BCrypt hash of the pattern sequence. Empty until a pattern has been saved. */
    val patternHash: String = "",
    /** Whether [patternHash] is a real pattern. Independent of the active method. */
    val isPatternSet: Boolean = false,
    /** Number of consecutive wrong attempts since last success */
    val failedAttempts: Int = 0,
    /** Epoch ms when lockout expires (0 = not locked out) */
    val lockoutUntilMs: Long = 0L,
    /** Active method. Volume is the usable default until a secret method is committed. */
    val authMethod: AuthMethod = AuthMethod.VOLUME_DOWN,
    /** The user-selected app theme */
    @ColumnInfo(name = "app_theme")
    val appTheme: com.touchlock.domain.model.AppTheme = com.touchlock.domain.model.AppTheme.SYSTEM,
    /** The user-selected app language */
    @ColumnInfo(name = "app_language")
    val appLanguage: com.touchlock.domain.model.AppLanguage =
        com.touchlock.domain.model.AppLanguage.SYSTEM,
)
