package com.touchlock.data.repository

import com.touchlock.data.local.dao.PinDao
import com.touchlock.data.local.entity.PinConfig
import com.touchlock.data.security.DeviceCredentialChecker
import com.touchlock.data.security.SecretHasher
import com.touchlock.data.security.TimeSource
import com.touchlock.domain.model.AppLanguage
import com.touchlock.domain.model.AppTheme
import com.touchlock.domain.model.AuthMethod
import com.touchlock.domain.model.PinValidationResult
import com.touchlock.domain.model.SecretRules
import com.touchlock.domain.model.UnlockSecrets
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Parent secrets live only as BCrypt hashes in Room. One mutex wraps each check so a slow hash
 * cannot be outrun, and failed attempts are incremented in SQL rather than read-modify-write.
 */
@Singleton
class PinRepository
@Inject
constructor(
    private val pinDao: PinDao,
    private val deviceCredentials: DeviceCredentialChecker,
    private val hasher: SecretHasher,
    private val clock: TimeSource,
) {

    private val authMutex = Mutex()

    private val shieldMemory = MutableStateFlow(false)
    val isShieldActiveFlow: StateFlow<Boolean> = shieldMemory

    val unlockSecretsFlow: Flow<UnlockSecrets> =
        pinDao.observeConfig().map { it.toSecrets().repaired() }

    val isPinSetFlow: Flow<Boolean> = pinDao.observeConfig().map { it?.isPinSet == true }

    val lockoutUntilFlow: Flow<Long> = pinDao.observeConfig().map { it?.lockoutUntilMs ?: 0L }

    val volumeShortcutFlow: Flow<Boolean> =
        pinDao.observeConfig().map { it?.volumeShortcut == true }

    val authMethodFlow: Flow<AuthMethod> = unlockSecretsFlow.map { it.active }

    val themeSelectionFlow: Flow<AppTheme> =
        pinDao.observeConfig().map { it?.appTheme ?: AppTheme.SYSTEM }

    val languageSelectionFlow: Flow<AppLanguage> =
        pinDao.observeConfig().map {
            it?.appLanguage ?: AppLanguage.SYSTEM
        }

    /**
     * Forgot-code is offered only when the phone has its own screen lock and we are not locked out.
     */
    fun recoveryOffered(lockoutUntilMs: Long, nowMs: Long = clock.nowMs()): Boolean =
        deviceCredentials.isDeviceSecure() && lockoutUntilMs <= nowMs

    suspend fun isPinSet(): Boolean =
        withContext(Dispatchers.IO) { pinDao.getConfig()?.isPinSet == true }

    suspend fun isShieldPersisted(): Boolean =
        withContext(Dispatchers.IO) { pinDao.getConfig()?.shieldActive == true }

    /**
     * Writes the shield flag before the overlay is shown. Clearing memory in [clearShieldMemory]
     * does not touch this flag, so process death does not turn the lock off.
     */
    suspend fun setShieldPersisted(active: Boolean) =
        withContext(Dispatchers.IO) {
            ensureRow()
            pinDao.updateShieldActive(active)
            shieldMemory.value = active
        }

    /**
     * Turns the persisted shield on only when a PIN or pattern is already saved. Returns false
     * without writing when there is nothing to unlock with.
     */
    suspend fun engagePersistedShield(): Boolean =
        withContext(Dispatchers.IO) {
            val existing = pinDao.getConfig()?.toSecrets()?.repaired() ?: return@withContext false
            if (!existing.isUsable()) return@withContext false
            pinDao.updateShieldActive(true)
            shieldMemory.value = true
            true
        }

    suspend fun restoreShield(): Boolean =
        withContext(Dispatchers.IO) {
            val active = pinDao.getConfig()?.shieldActive == true
            shieldMemory.value = active
            active
        }

    /** Stops the accessibility guard when the service dies without treating that as an unlock. */
    fun clearShieldMemory() {
        shieldMemory.value = false
    }

    /** Keeps the shade guard up when the database cannot be read. */
    fun holdShieldInMemory() {
        shieldMemory.value = true
    }

    /**
     * Saves a PIN or pattern and, when [activate] is true, makes that method current in the same
     * transaction. Cancelling setup never calls this, so the previous method stays active.
     */
    suspend fun saveSecret(method: AuthMethod, rawSecret: String, activate: Boolean) =
        authMutex.withLock {
            withContext(Dispatchers.IO) {
                require(method == AuthMethod.PIN || method == AuthMethod.PATTERN) {
                    "Volume has no secret"
                }
                require(acceptableSecret(method, rawSecret)) { "Secret does not match the method" }
                pinDao.saveSecretHash(method, hasher.hash(rawSecret), activate)
            }
        }

    /** Switches to a secret method that is already saved. Volume cannot be the lock. */
    suspend fun activate(method: AuthMethod) =
        withContext(Dispatchers.IO) {
            if (method == AuthMethod.VOLUME_DOWN) return@withContext
            val existing = pinDao.getConfig() ?: return@withContext
            if (!existing.toSecrets().hasSecret(method)) return@withContext
            if (existing.authMethod != method) {
                pinDao.updateAuthMethod(method)
            }
        }

    /** Volume down may open the code screen only after a PIN or pattern exists. */
    suspend fun setVolumeShortcut(enabled: Boolean) =
        withContext(Dispatchers.IO) {
            val existing = pinDao.getConfig() ?: return@withContext
            val allowed = existing.toSecrets().hasAnySecret()
            pinDao.updateVolumeShortcut(enabled && allowed)
        }

    /** Rewrites a stored method that has no secret so restart cannot lock with it. */
    suspend fun repairIfUnusable() =
        withContext(Dispatchers.IO) {
            val existing = pinDao.getConfig() ?: return@withContext
            val secrets = existing.toSecrets()
            val repaired = secrets.repaired()
            if (repaired.active != existing.authMethod) {
                pinDao.updateAuthMethod(repaired.active)
            }
            if (existing.volumeShortcut && !secrets.hasAnySecret()) {
                pinDao.updateVolumeShortcut(false)
            }
        }

    suspend fun validatePin(rawPin: String): PinValidationResult = authMutex.withLock {
        withContext(Dispatchers.IO) {
            runCatching { validateBody(rawPin) }
                .getOrElse {
                    runCatching { recordFailure() }
                        .getOrElse {
                            PinValidationResult(
                                isValid = false,
                                attemptsRemaining = 0,
                                cooldownUntilMs = null,
                            )
                        }
                }
        }
    }

    /**
     * Device-credential recovery. Refuses when the phone has no screen lock, when no TouchLock
     * secret exists, or while the same lockout as a wrong PIN is active. If the database cannot be
     * read and the phone has a screen lock, this is the escape from the fail-closed shield.
     */
    suspend fun confirmDeviceRecovery(): PinValidationResult = authMutex.withLock {
        withContext(Dispatchers.IO) {
            if (!deviceCredentials.isDeviceSecure()) {
                return@withContext refused()
            }
            val config =
                try {
                    pinDao.getConfig()
                } catch (cancelled: kotlinx.coroutines.CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    return@withContext deviceCredentialEscape()
                } ?: return@withContext refused()
            val now = clock.nowMs()
            if (lockoutStillHeld(now, config.lockoutUntilMs, config.lastAttemptMs)) {
                return@withContext heldLockout(config.lockoutUntilMs, config.lastAttemptMs)
            }
            if (!config.toSecrets().hasAnySecret()) {
                return@withContext refused()
            }
            pinDao.clearLockout()
            PinValidationResult(
                isValid = true,
                attemptsRemaining = MAX_ATTEMPTS,
                cooldownUntilMs = null,
            )
        }
    }

    suspend fun getAuthMethod(): AuthMethod =
        withContext(Dispatchers.IO) {
            pinDao.getConfig()?.toSecrets()?.repaired()?.active ?: AuthMethod.PIN
        }

    suspend fun setThemeSelection(theme: AppTheme) =
        withContext(Dispatchers.IO) {
            val existing = pinDao.getConfig()
            if (existing == null) {
                pinDao.upsert(PinConfig(appTheme = theme))
            } else {
                pinDao.updateAppTheme(theme)
            }
        }

    suspend fun setLanguageSelection(language: AppLanguage) =
        withContext(Dispatchers.IO) {
            val existing = pinDao.getConfig()
            if (existing == null) {
                pinDao.upsert(PinConfig(appLanguage = language))
            } else {
                pinDao.updateAppLanguage(language)
            }
        }

    private suspend fun validateBody(rawPin: String): PinValidationResult {
        val config = pinDao.getConfig() ?: return refused()
        val now = clock.nowMs()
        if (lockoutStillHeld(now, config.lockoutUntilMs, config.lastAttemptMs)) {
            return heldLockout(config.lockoutUntilMs, config.lastAttemptMs)
        }
        val method = config.toSecrets().repaired().active
        val saved =
            method == AuthMethod.PIN && config.isPinSet ||
                method == AuthMethod.PATTERN && config.isPatternSet
        if (!saved) return refused()
        val storedHash = if (method == AuthMethod.PIN) config.pinHash else config.patternHash
        if (hasher.matches(rawPin, storedHash)) {
            pinDao.clearLockout()
            return PinValidationResult(
                isValid = true,
                attemptsRemaining = MAX_ATTEMPTS,
                cooldownUntilMs = null,
            )
        }
        return recordFailure()
    }

    private suspend fun recordFailure(): PinValidationResult {
        pinDao.incrementFailedAttempts()
        val updated = pinDao.getConfig() ?: return refused()
        val attempts = updated.failedAttempts
        val now = clock.nowMs()
        val lockoutUntil =
            if (attempts >= MAX_ATTEMPTS) {
                val shift = (attempts - MAX_ATTEMPTS).coerceIn(0, MAX_LOCKOUT_SHIFT)
                now + BASE_LOCKOUT_MS * (1L shl shift)
            } else {
                0L
            }
        pinDao.updateLockout(attempts, lockoutUntil, now)
        return PinValidationResult(
            isValid = false,
            attemptsRemaining = (MAX_ATTEMPTS - attempts).coerceAtLeast(0),
            cooldownUntilMs = if (lockoutUntil > 0L) lockoutUntil else null,
        )
    }

    private suspend fun ensureRow() {
        if (pinDao.getConfig() == null) {
            pinDao.upsert(PinConfig())
        }
    }

    private fun deviceCredentialEscape(): PinValidationResult =
        PinValidationResult(
            isValid = true,
            attemptsRemaining = MAX_ATTEMPTS,
            cooldownUntilMs = null,
        )

    private fun refused(): PinValidationResult =
        PinValidationResult(
            isValid = false,
            attemptsRemaining = MAX_ATTEMPTS,
            cooldownUntilMs = null,
        )

    private companion object {
        const val MAX_ATTEMPTS = 4
        const val MAX_LOCKOUT_SHIFT = 10
        const val BASE_LOCKOUT_MS = 30_000L
    }
}

/** A clock set earlier than the last wrong attempt must not make the wait shorter. */
internal fun lockoutStillHeld(nowMs: Long, lockoutUntilMs: Long, lastAttemptMs: Long): Boolean =
    lockoutUntilMs > nowMs || nowMs < lastAttemptMs

private fun heldLockout(lockoutUntilMs: Long, lastAttemptMs: Long): PinValidationResult =
    PinValidationResult(
        isValid = false,
        attemptsRemaining = 0,
        cooldownUntilMs = maxOf(lockoutUntilMs, lastAttemptMs),
    )

private fun acceptableSecret(method: AuthMethod, raw: String): Boolean =
    when (method) {
        AuthMethod.PIN -> raw.length in SecretRules.pinLength && raw.all { it.isDigit() }
        AuthMethod.PATTERN -> raw.length in SecretRules.patternLength && raw.all { it in '0'..'8' }
        AuthMethod.VOLUME_DOWN -> false
    }

private fun PinConfig?.toSecrets(): UnlockSecrets =
    if (this == null) {
        UnlockSecrets(AuthMethod.PIN, pinSaved = false, patternSaved = false)
    } else {
        UnlockSecrets(
            active = authMethod,
            pinSaved = isPinSet && pinHash.isNotBlank(),
            patternSaved = isPatternSet && patternHash.isNotBlank(),
        )
    }
