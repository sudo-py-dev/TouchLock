package com.touchlock.data

import androidx.room.*
import com.touchlock.model.AppLanguage
import com.touchlock.model.AppTheme
import kotlinx.coroutines.flow.Flow

@Dao
interface PinDao {

    @Query("SELECT * FROM pin_config WHERE id = 1 LIMIT 1") fun observeConfig(): Flow<PinConfig?>

    @Query("SELECT * FROM pin_config WHERE id = 1 LIMIT 1") suspend fun getConfig(): PinConfig?

    /** Creates the row once. It never replaces a row that another write has already created. */
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertIfMissing(config: PinConfig)

    @Query(
        "UPDATE pin_config SET pinHash = :hash, failedAttempts = 0, lockoutUntilMs = 0, last_attempt_ms = 0 WHERE id = 1"
    )
    suspend fun writePinHash(hash: String)

    @Query("UPDATE pin_config SET failedAttempts = failedAttempts + 1 WHERE id = 1")
    suspend fun incrementFailedAttempts()

    @Query("UPDATE pin_config SET shield_active = :active WHERE id = 1")
    suspend fun updateShieldActive(active: Boolean)

    @Query("UPDATE pin_config SET volume_shortcut = :enabled WHERE id = 1")
    suspend fun updateVolumeShortcut(enabled: Boolean)

    @Transaction
    suspend fun savePinHash(hash: String) {
        insertIfMissing(PinConfig())
        writePinHash(hash)
    }

    @Query(
        "UPDATE pin_config SET failedAttempts = :attempts, lockoutUntilMs = :lockoutUntilMs, last_attempt_ms = :lastAttemptMs WHERE id = 1"
    )
    suspend fun updateLockout(attempts: Int, lockoutUntilMs: Long, lastAttemptMs: Long)

    @Query(
        "UPDATE pin_config SET failedAttempts = 0, lockoutUntilMs = 0, last_attempt_ms = 0 WHERE id = 1"
    )
    suspend fun clearLockout()

    @Query("UPDATE pin_config SET app_theme = :theme") suspend fun updateAppTheme(theme: AppTheme)

    @Query("UPDATE pin_config SET app_language = :language")
    suspend fun updateAppLanguage(language: AppLanguage)
}
