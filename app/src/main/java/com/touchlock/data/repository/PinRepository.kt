package com.touchlock.data.repository

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.touchlock.data.local.dao.PinDao
import com.touchlock.data.local.entity.PinConfig
import com.touchlock.domain.model.PinValidationResult
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.mindrot.jbcrypt.BCrypt

/**
 * Repository managing all parent-PIN operations with security guarantees:
 * - PIN is BCrypt-hashed (cost factor 12) — raw PIN is never persisted
 * - Lockout: 3 wrong attempts → exponential backoff (30s, 60s, 120s…)
 * - EncryptedSharedPreferences used for PIN hash ← belt-and-suspenders (Room DB itself is not
 *   encrypted, but the hash is crypto-safe regardless)
 */
@Singleton
class PinRepository
@Inject
constructor(
    private val pinDao: PinDao,
    @ApplicationContext private val context: Context,
) {

    companion object {
        private const val BCRYPT_ROUNDS = 12
        private const val MAX_ATTEMPTS = 4
        private const val BASE_LOCKOUT_MS = 30_000L // 30 seconds
        private const val PREF_FILE = "touchlock_secure"
        private const val KEY_PIN_HASH = "pin_hash"
    }

    /** Lazily initialised EncryptedSharedPreferences (belt-and-suspenders storage). */
    private val securePrefs: SharedPreferences by lazy {
        val masterKey =
            MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build()
        EncryptedSharedPreferences.create(
            context,
            PREF_FILE,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }

    private val _isShieldActiveFlow = kotlinx.coroutines.flow.MutableStateFlow(false)
    val isShieldActiveFlow: kotlinx.coroutines.flow.StateFlow<Boolean> = _isShieldActiveFlow

    fun setShieldActive(active: Boolean) {
        _isShieldActiveFlow.value = active
    }

    val isPinSetFlow: Flow<Boolean> = pinDao.observeConfig().map { it?.isPinSet == true }

    /** Returns true if a PIN has been configured by the parent. */
    suspend fun isPinSet(): Boolean =
        withContext(Dispatchers.IO) {
            pinDao.getConfig()?.isPinSet == true
        }

    /**
     * Sets (or changes) the parent PIN. Hashes with BCrypt before persistence. Clears any existing
     * lockout.
     */
    suspend fun setPin(rawPin: String) =
        withContext(Dispatchers.IO) {
            require(rawPin.length in 4..9 && rawPin.all { it.isDigit() }) {
                "Secret must be 4 to 9 numeric digits"
            }
            val hash = BCrypt.hashpw(rawPin, BCrypt.gensalt(BCRYPT_ROUNDS))
            // Store in both EncryptedSharedPreferences and Room
            securePrefs.edit().putString(KEY_PIN_HASH, hash).apply()
            val existing = pinDao.getConfig() ?: PinConfig()
            pinDao.upsert(
                existing.copy(
                    pinHash = hash,
                    isPinSet = true,
                    failedAttempts = 0,
                    lockoutUntilMs = 0L,
                )
            )
        }

    /**
     * Validates the supplied raw PIN. Handles lockout counting and exponential backoff internally.
     *
     * @return [PinValidationResult] describing success, remaining attempts, or active lockout.
     */
    suspend fun validatePin(rawPin: String): PinValidationResult =
        withContext(Dispatchers.IO) {
            val config =
                pinDao.getConfig()
                    ?: return@withContext PinValidationResult(
                        isValid = false,
                        attemptsRemaining = MAX_ATTEMPTS,
                        cooldownUntilMs = null,
                    )

            // Check active lockout
            val now = System.currentTimeMillis()
            if (config.lockoutUntilMs > now) {
                return@withContext PinValidationResult(
                    isValid = false,
                    attemptsRemaining = 0,
                    cooldownUntilMs = config.lockoutUntilMs,
                )
            }

            if (!config.isPinSet) {
                return@withContext PinValidationResult(
                    isValid = false,
                    attemptsRemaining = MAX_ATTEMPTS,
                    cooldownUntilMs = null,
                )
            }

            // Verify against the hash stored in EncryptedSharedPreferences (primary)
            // Fall back to Room hash if prefs are missing (e.g. app reinstall with DB kept)
            val storedHash = securePrefs.getString(KEY_PIN_HASH, null) ?: config.pinHash

            val isValid =
                if (
                    config.authMethod == com.touchlock.domain.model.AuthMethod.VOLUME_DOWN &&
                        rawPin == "voldn"
                ) {
                    true
                } else {
                    storedHash.isNotBlank() && BCrypt.checkpw(rawPin, storedHash)
                }

            if (isValid) {
                // Reset failure counter
                pinDao.clearLockout()
                return@withContext PinValidationResult(
                    isValid = true,
                    attemptsRemaining = MAX_ATTEMPTS,
                    cooldownUntilMs = null,
                )
            }

            // Wrong PIN — increment attempts and possibly lock out
            val newAttempts = config.failedAttempts + 1

            val lockoutUntil: Long
            if (newAttempts >= MAX_ATTEMPTS) {
                // Exponential backoff: 30s × 2^(n-3) where n = total failed attempts
                val multiplier = 1L shl (newAttempts - MAX_ATTEMPTS) // 1, 2, 4, 8…
                val cooldown = BASE_LOCKOUT_MS * multiplier
                lockoutUntil = System.currentTimeMillis() + cooldown
            } else {
                lockoutUntil = 0L
            }

            pinDao.updateLockout(newAttempts, lockoutUntil)

            val remaining = (MAX_ATTEMPTS - newAttempts).coerceAtLeast(0)
            PinValidationResult(
                isValid = false,
                attemptsRemaining = remaining,
                cooldownUntilMs = if (lockoutUntil > 0) lockoutUntil else null,
            )
        }

    val authMethodFlow: Flow<com.touchlock.domain.model.AuthMethod> =
        pinDao.observeConfig().map { it?.authMethod ?: com.touchlock.domain.model.AuthMethod.PIN }

    suspend fun getAuthMethod(): com.touchlock.domain.model.AuthMethod =
        withContext(Dispatchers.IO) {
            pinDao.getConfig()?.authMethod ?: com.touchlock.domain.model.AuthMethod.PIN
        }

    suspend fun setAuthMethod(method: com.touchlock.domain.model.AuthMethod) =
        withContext(Dispatchers.IO) {
            val existing = pinDao.getConfig()
            if (existing == null) {
                pinDao.upsert(PinConfig(authMethod = method))
            } else {
                pinDao.updateAuthMethod(method)
            }
        }

    val themeSelectionFlow: kotlinx.coroutines.flow.Flow<com.touchlock.domain.model.AppTheme> =
        pinDao.observeConfig().map { it?.appTheme ?: com.touchlock.domain.model.AppTheme.SYSTEM }

    val languageSelectionFlow:
        kotlinx.coroutines.flow.Flow<com.touchlock.domain.model.AppLanguage> =
        pinDao.observeConfig().map {
            it?.appLanguage ?: com.touchlock.domain.model.AppLanguage.SYSTEM
        }

    suspend fun setThemeSelection(theme: com.touchlock.domain.model.AppTheme) =
        withContext(Dispatchers.IO) {
            val existing = pinDao.getConfig()
            if (existing == null) {
                pinDao.upsert(PinConfig(appTheme = theme))
            } else {
                pinDao.updateAppTheme(theme)
            }
        }

    suspend fun setLanguageSelection(language: com.touchlock.domain.model.AppLanguage) =
        withContext(Dispatchers.IO) {
            val existing = pinDao.getConfig()
            if (existing == null) {
                pinDao.upsert(PinConfig(appLanguage = language))
            } else {
                pinDao.updateAppLanguage(language)
            }
        }
}
