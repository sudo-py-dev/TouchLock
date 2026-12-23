package com.touchlock.data.local.dao

import androidx.room.*
import com.touchlock.data.local.entity.PinConfig
import com.touchlock.domain.model.AppLanguage
import com.touchlock.domain.model.AppTheme
import com.touchlock.domain.model.AuthMethod
import kotlinx.coroutines.flow.Flow

@Dao
interface PinDao {

    @Query("SELECT * FROM pin_config WHERE id = 1 LIMIT 1") fun observeConfig(): Flow<PinConfig?>

    @Query("SELECT * FROM pin_config WHERE id = 1 LIMIT 1") suspend fun getConfig(): PinConfig?

    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(config: PinConfig)

    @Query("UPDATE pin_config SET pinHash = :hash, isPinSet = 1 WHERE id = 1")
    suspend fun updatePinHash(hash: String)

    @Query(
        "UPDATE pin_config SET pinHash = :hash, isPinSet = 1, failedAttempts = 0, lockoutUntilMs = 0, last_attempt_ms = 0 WHERE id = 1"
    )
    suspend fun writePinHash(hash: String)

    @Query(
        "UPDATE pin_config SET patternHash = :hash, isPatternSet = 1, failedAttempts = 0, lockoutUntilMs = 0, last_attempt_ms = 0 WHERE id = 1"
    )
    suspend fun writePatternHash(hash: String)

    @Query("UPDATE pin_config SET failedAttempts = failedAttempts + 1 WHERE id = 1")
    suspend fun incrementFailedAttempts()

    @Query("UPDATE pin_config SET shield_active = :active WHERE id = 1")
    suspend fun updateShieldActive(active: Boolean)

    @Query("UPDATE pin_config SET volume_shortcut = :enabled WHERE id = 1")
    suspend fun updateVolumeShortcut(enabled: Boolean)

    /**
     * One transaction. Targeted column updates so a theme, language, or shield write is not
     * replaced by a stale copy of the row.
     */
    @Transaction
    suspend fun saveSecretHash(method: AuthMethod, hash: String, activate: Boolean) {
        if (getConfig() == null) {
            upsert(PinConfig())
        }
        when (method) {
            AuthMethod.PIN -> writePinHash(hash)
            AuthMethod.PATTERN -> writePatternHash(hash)
            AuthMethod.VOLUME_DOWN -> throw IllegalArgumentException("Volume is not a secret")
        }
        if (activate) {
            updateAuthMethod(method)
        }
    }

    @Query(
        "UPDATE pin_config SET failedAttempts = :attempts, lockoutUntilMs = :lockoutUntilMs, last_attempt_ms = :lastAttemptMs WHERE id = 1"
    )
    suspend fun updateLockout(attempts: Int, lockoutUntilMs: Long, lastAttemptMs: Long)

    @Query(
        "UPDATE pin_config SET failedAttempts = 0, lockoutUntilMs = 0, last_attempt_ms = 0 WHERE id = 1"
    )
    suspend fun clearLockout()

    @Query("UPDATE pin_config SET authMethod = :method WHERE id = 1")
    suspend fun updateAuthMethod(method: AuthMethod)

    @Query("UPDATE pin_config SET app_theme = :theme") suspend fun updateAppTheme(theme: AppTheme)

    @Query("UPDATE pin_config SET app_language = :language")
    suspend fun updateAppLanguage(language: AppLanguage)
}
