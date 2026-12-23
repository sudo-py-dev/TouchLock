package com.touchlock.data

import com.touchlock.model.AppLanguage
import com.touchlock.model.AppTheme
import com.touchlock.model.PinRules
import com.touchlock.model.PinValidationResult
import com.touchlock.model.UnlockMethod
import com.touchlock.model.unlockMethod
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
 * Settings, the lock flag, and the fallback PIN. The PIN lives only as a BCrypt hash. One mutex
 * wraps each check so a slow hash cannot be outrun, and failed attempts are incremented in SQL
 * rather than read-modify-write.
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

    val pinSavedFlow: Flow<Boolean> = pinDao.observeConfig().map { it?.hasPin == true }

    val volumeShortcutFlow: Flow<Boolean> =
        pinDao.observeConfig().map { it?.volumeShortcut == true }

    val themeSelectionFlow: Flow<AppTheme> =
        pinDao.observeConfig().map { it?.appTheme ?: AppTheme.SYSTEM }

    val languageSelectionFlow: Flow<AppLanguage> =
        pinDao.observeConfig().map {
            it?.appLanguage ?: AppLanguage.SYSTEM
        }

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

    /** Turns the lock on only when there is a way to open it again. Otherwise writes nothing. */
    suspend fun engagePersistedShield(): Boolean =
        withContext(Dispatchers.IO) {
            val pinSaved = pinDao.getConfig()?.hasPin == true
            val method = unlockMethod(deviceCredentials.isDeviceSecure(), pinSaved)
            if (method == UnlockMethod.NONE) return@withContext false
            setShieldPersisted(true)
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

    suspend fun savePin(rawPin: String) = authMutex.withLock {
        withContext(Dispatchers.IO) {
            require(rawPin.length in PinRules.length && rawPin.all { it.isDigit() }) {
                "PIN does not match the rules"
            }
            pinDao.savePinHash(hasher.hash(rawPin))
        }
    }

    suspend fun setVolumeShortcut(enabled: Boolean) =
        withContext(Dispatchers.IO) {
            ensureRow()
            pinDao.updateVolumeShortcut(enabled)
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

    suspend fun setThemeSelection(theme: AppTheme) =
        withContext(Dispatchers.IO) {
            ensureRow()
            pinDao.updateAppTheme(theme)
        }

    suspend fun setLanguageSelection(language: AppLanguage) =
        withContext(Dispatchers.IO) {
            ensureRow()
            pinDao.updateAppLanguage(language)
        }

    private suspend fun validateBody(rawPin: String): PinValidationResult {
        val config = pinDao.getConfig() ?: return refused()
        val now = clock.nowMs()
        if (lockoutStillHeld(now, config.lockoutUntilMs, config.lastAttemptMs)) {
            return heldLockout(config.lockoutUntilMs, config.lastAttemptMs)
        }
        if (!config.hasPin) return refused()
        if (hasher.matches(rawPin, config.pinHash)) {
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

    private suspend fun ensureRow() = pinDao.insertIfMissing(PinConfig())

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
