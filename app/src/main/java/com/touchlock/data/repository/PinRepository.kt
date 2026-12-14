package com.touchlock.data.repository

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.touchlock.data.local.dao.PinDao
import com.touchlock.data.local.entity.PinConfig
import com.touchlock.domain.model.AuthMethod
import com.touchlock.domain.model.PinValidationResult
import com.touchlock.domain.model.UnlockSecrets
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
        private const val KEY_PATTERN_HASH = "pattern_hash"
        private const val VOLUME_CODE = "voldn"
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

    val unlockSecretsFlow: Flow<UnlockSecrets> =
        pinDao.observeConfig().map { it.toSecrets().repaired() }

    val isPinSetFlow: Flow<Boolean> = pinDao.observeConfig().map { it?.isPinSet == true }

    /** Returns true if a PIN has been configured by the parent. */
    suspend fun isPinSet(): Boolean =
        withContext(Dispatchers.IO) {
            pinDao.getConfig()?.isPinSet == true
        }

    /**
     * Saves a PIN or pattern and, when [activate] is true, makes that method current in the same
     * write. Cancelling setup never calls this, so the previous method stays active.
     */
    suspend fun saveSecret(method: AuthMethod, rawSecret: String, activate: Boolean) =
        withContext(Dispatchers.IO) {
            require(method == AuthMethod.PIN || method == AuthMethod.PATTERN) {
                "Volume has no secret"
            }
            require(acceptableSecret(method, rawSecret)) { "Secret does not match the method" }
            val hash = BCrypt.hashpw(rawSecret, BCrypt.gensalt(BCRYPT_ROUNDS))
            val existing = pinDao.getConfig() ?: PinConfig()
            val keptMethod = if (activate) method else existing.toSecrets().repaired().active
            val updated =
                when (method) {
                    AuthMethod.PIN ->
                        existing.copy(
                            pinHash = hash,
                            isPinSet = true,
                            failedAttempts = 0,
                            lockoutUntilMs = 0L,
                            authMethod = keptMethod,
                        )
                    else ->
                        existing.copy(
                            patternHash = hash,
                            isPatternSet = true,
                            failedAttempts = 0,
                            lockoutUntilMs = 0L,
                            authMethod = keptMethod,
                        )
                }
            pinDao.upsert(updated)
            val key = if (method == AuthMethod.PIN) KEY_PIN_HASH else KEY_PATTERN_HASH
            securePrefs.edit().putString(key, hash).apply()
        }

    /**
     * Switches to a method that is already usable. Refuses a secret method with no saved secret.
     */
    suspend fun activate(method: AuthMethod) =
        withContext(Dispatchers.IO) {
            val existing = pinDao.getConfig()
            val secrets =
                existing?.toSecrets() ?: UnlockSecrets(AuthMethod.VOLUME_DOWN, false, false)
            val allowed = method == AuthMethod.VOLUME_DOWN || secrets.hasSecret(method)
            if (!allowed) return@withContext
            if (existing == null) {
                pinDao.upsert(PinConfig(authMethod = method))
            } else if (existing.authMethod != method) {
                pinDao.updateAuthMethod(method)
            }
        }

    /** Rewrites a stored method that has no secret so restart cannot lock with it. */
    suspend fun repairIfUnusable() =
        withContext(Dispatchers.IO) {
            val existing = pinDao.getConfig() ?: return@withContext
            val repaired = existing.toSecrets().repaired()
            if (repaired.active != existing.authMethod) {
                pinDao.updateAuthMethod(repaired.active)
            }
        }

    /**
     * Validates the supplied raw PIN. Handles lockout counting and exponential backoff internally.
     *
     * @return [PinValidationResult] describing success, remaining attempts, or active lockout.
     */
    suspend fun validatePin(rawPin: String): PinValidationResult =
        withContext(Dispatchers.IO) {
            val config = pinDao.getConfig()
            if (config == null) {
                return@withContext if (rawPin == VOLUME_CODE) {
                    PinValidationResult(
                        isValid = true,
                        attemptsRemaining = MAX_ATTEMPTS,
                        cooldownUntilMs = null,
                    )
                } else {
                    PinValidationResult(
                        isValid = false,
                        attemptsRemaining = MAX_ATTEMPTS,
                        cooldownUntilMs = null,
                    )
                }
            }

            // Check active lockout
            val now = System.currentTimeMillis()
            if (config.lockoutUntilMs > now) {
                return@withContext PinValidationResult(
                    isValid = false,
                    attemptsRemaining = 0,
                    cooldownUntilMs = config.lockoutUntilMs,
                )
            }

            val method = config.toSecrets().repaired().active
            if (method == AuthMethod.VOLUME_DOWN) {
                if (rawPin == VOLUME_CODE) {
                    pinDao.clearLockout()
                    return@withContext PinValidationResult(
                        isValid = true,
                        attemptsRemaining = MAX_ATTEMPTS,
                        cooldownUntilMs = null,
                    )
                }
                return@withContext recordFailure(config)
            }

            val saved =
                method == AuthMethod.PIN && config.isPinSet ||
                    method == AuthMethod.PATTERN && config.isPatternSet
            if (!saved) {
                return@withContext PinValidationResult(
                    isValid = false,
                    attemptsRemaining = MAX_ATTEMPTS,
                    cooldownUntilMs = null,
                )
            }

            val prefKey = if (method == AuthMethod.PIN) KEY_PIN_HASH else KEY_PATTERN_HASH
            val roomHash = if (method == AuthMethod.PIN) config.pinHash else config.patternHash
            val storedHash = securePrefs.getString(prefKey, null) ?: roomHash
            val isValid =
                storedHash.isNotBlank() &&
                    runCatching { BCrypt.checkpw(rawPin, storedHash) }.getOrDefault(false)

            if (isValid) {
                // Reset failure counter
                pinDao.clearLockout()
                return@withContext PinValidationResult(
                    isValid = true,
                    attemptsRemaining = MAX_ATTEMPTS,
                    cooldownUntilMs = null,
                )
            }

            recordFailure(config)
        }

    val authMethodFlow: Flow<AuthMethod> = unlockSecretsFlow.map { it.active }

    suspend fun getAuthMethod(): AuthMethod =
        withContext(Dispatchers.IO) {
            pinDao.getConfig()?.toSecrets()?.repaired()?.active ?: AuthMethod.VOLUME_DOWN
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

    private suspend fun recordFailure(config: PinConfig): PinValidationResult {
        val newAttempts = config.failedAttempts + 1
        val lockoutUntil =
            if (newAttempts >= MAX_ATTEMPTS) {
                val multiplier = 1L shl (newAttempts - MAX_ATTEMPTS)
                System.currentTimeMillis() + BASE_LOCKOUT_MS * multiplier
            } else {
                0L
            }
        pinDao.updateLockout(newAttempts, lockoutUntil)
        return PinValidationResult(
            isValid = false,
            attemptsRemaining = (MAX_ATTEMPTS - newAttempts).coerceAtLeast(0),
            cooldownUntilMs = if (lockoutUntil > 0) lockoutUntil else null,
        )
    }
}

private fun acceptableSecret(method: AuthMethod, raw: String): Boolean =
    when (method) {
        AuthMethod.PIN -> raw.length in 4..6 && raw.all { it.isDigit() }
        AuthMethod.PATTERN -> raw.length in 4..9 && raw.all { it in '0'..'8' }
        AuthMethod.VOLUME_DOWN -> false
    }

private fun PinConfig?.toSecrets(): UnlockSecrets =
    if (this == null) {
        UnlockSecrets(AuthMethod.VOLUME_DOWN, pinSaved = false, patternSaved = false)
    } else {
        UnlockSecrets(
            active = authMethod,
            pinSaved = isPinSet && pinHash.isNotBlank(),
            patternSaved = isPatternSet && patternHash.isNotBlank(),
        )
    }
