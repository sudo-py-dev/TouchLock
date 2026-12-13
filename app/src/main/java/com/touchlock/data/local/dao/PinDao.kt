package com.touchlock.data.local.dao

import androidx.room.*
import com.touchlock.data.local.entity.PinConfig
import kotlinx.coroutines.flow.Flow

@Dao
interface PinDao {

    @Query("SELECT * FROM pin_config WHERE id = 1 LIMIT 1") fun observeConfig(): Flow<PinConfig?>

    @Query("SELECT * FROM pin_config WHERE id = 1 LIMIT 1") suspend fun getConfig(): PinConfig?

    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(config: PinConfig)

    @Query("UPDATE pin_config SET pinHash = :hash, isPinSet = 1 WHERE id = 1")
    suspend fun updatePinHash(hash: String)

    @Query(
        "UPDATE pin_config SET failedAttempts = :attempts, lockoutUntilMs = :lockoutUntilMs WHERE id = 1"
    )
    suspend fun updateLockout(attempts: Int, lockoutUntilMs: Long)

    @Query("UPDATE pin_config SET failedAttempts = 0, lockoutUntilMs = 0 WHERE id = 1")
    suspend fun clearLockout()

    @Query("UPDATE pin_config SET authMethod = :method WHERE id = 1")
    suspend fun updateAuthMethod(method: com.touchlock.domain.model.AuthMethod)

    @Query("UPDATE pin_config SET app_theme = :theme")
    suspend fun updateAppTheme(theme: com.touchlock.domain.model.AppTheme)

    @Query("UPDATE pin_config SET app_language = :language")
    suspend fun updateAppLanguage(language: com.touchlock.domain.model.AppLanguage)
}
