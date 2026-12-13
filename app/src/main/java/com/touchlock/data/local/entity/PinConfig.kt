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
    /** BCrypt hash of the 4-6 digit parent PIN, or the pattern sequence */
    val pinHash: String = "",
    /** Whether the parent has set a PIN/Pattern yet */
    val isPinSet: Boolean = false,
    /** Number of consecutive wrong PIN attempts since last success */
    val failedAttempts: Int = 0,
    /** Epoch ms when lockout expires (0 = not locked out) */
    val lockoutUntilMs: Long = 0L,
    /** The selected authentication method */
    val authMethod: AuthMethod = AuthMethod.PIN,
    /** The user-selected app theme */
    @ColumnInfo(name = "app_theme")
    val appTheme: com.touchlock.domain.model.AppTheme = com.touchlock.domain.model.AppTheme.SYSTEM,
    /** The user-selected app language */
    @ColumnInfo(name = "app_language")
    val appLanguage: com.touchlock.domain.model.AppLanguage =
        com.touchlock.domain.model.AppLanguage.SYSTEM,
)
