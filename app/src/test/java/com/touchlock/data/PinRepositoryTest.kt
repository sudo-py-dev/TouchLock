package com.touchlock.data

import com.touchlock.model.AppLanguage
import com.touchlock.model.AppTheme
import com.touchlock.model.AuthMethod
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PinRepositoryTest {

    @Test
    fun noUnlockWithoutASecret() = runTest {
        val dao = FakePinDao()
        val repository = repository(dao)
        assertFalse(repository.validatePin("1234").isValid)
        assertEquals(0, dao.row?.failedAttempts ?: 0)

        dao.row = PinConfig()
        assertFalse(repository.validatePin("1234").isValid)
        assertEquals(0, dao.row?.failedAttempts)
    }

    @Test
    fun wrongPinCountsAndRightPinClearsTheCount() = runTest {
        val dao = FakePinDao()
        dao.row =
            PinConfig(
                authMethod = AuthMethod.PIN,
                pinHash = "h:1234",
                isPinSet = true,
            )
        val repository = repository(dao)
        val wrong = repository.validatePin("0000")
        assertFalse(wrong.isValid)
        assertEquals(1, dao.row?.failedAttempts)
        val right = repository.validatePin("1234")
        assertTrue(right.isValid)
        assertEquals(0, dao.row?.failedAttempts)
    }

    @Test
    fun recoveryRequiresADeviceCredentialAndTheSameLockout() = runTest {
        val dao = FakePinDao()
        val credentials = FakeCredentials(secure = false)
        val repository = repository(dao, credentials)
        dao.row = PinConfig(pinHash = "h:1234", isPinSet = true, authMethod = AuthMethod.PIN)
        assertFalse(repository.confirmDeviceRecovery().isValid)

        credentials.secure = true
        assertTrue(repository.confirmDeviceRecovery().isValid)

        dao.row = dao.row?.copy(lockoutUntilMs = 5_000L)
        val clock = MutableClock(1_000L)
        val locked = repository(dao, credentials, clock = clock)
        val refused = locked.confirmDeviceRecovery()
        assertFalse(refused.isValid)
        assertEquals(5_000L, refused.cooldownUntilMs)
        assertEquals(5_000L, dao.row?.lockoutUntilMs)

        dao.row = PinConfig()
        credentials.secure = true
        assertFalse(repository.confirmDeviceRecovery().isValid)
    }

    @Test
    fun parallelFailuresEachCountAndTheLockoutCannotBeOutrun() = runTest {
        val dao = FakePinDao()
        dao.row = PinConfig(pinHash = "h:9999", isPinSet = true, authMethod = AuthMethod.PIN)
        val repository = repository(dao, hasher = PlainHasher(delayMs = 40))
        val results = (1..3).map { async { repository.validatePin("0000") } }.awaitAll()
        assertTrue(results.all { !it.isValid })
        assertEquals(3, dao.row?.failedAttempts)
        assertEquals(0L, dao.row?.lockoutUntilMs)

        dao.row = dao.row?.copy(failedAttempts = 3, lockoutUntilMs = 0L)
        val raced =
            listOf(
                    async { repository.validatePin("0000") },
                    async { repository.validatePin("1111") },
                )
                .awaitAll()
        assertTrue(raced.all { !it.isValid })
        assertEquals(4, dao.row?.failedAttempts)
        assertTrue((dao.row?.lockoutUntilMs ?: 0L) > 0L)
    }

    @Test
    fun changingThePinIsOneTargetedWrite() = runTest {
        val dao = FakePinDao()
        dao.row =
            PinConfig(
                patternHash = "h:0123",
                isPatternSet = true,
                authMethod = AuthMethod.PATTERN,
                appTheme = AppTheme.DARK,
                appLanguage = AppLanguage.HE,
                shieldActive = true,
                failedAttempts = 2,
                lockoutUntilMs = 50L,
                volumeShortcut = true,
            )
        val repository = repository(dao)
        repository.saveSecret(AuthMethod.PIN, "1234", activate = true)
        val saved = dao.row!!
        assertEquals("h:1234", saved.pinHash)
        assertTrue(saved.isPinSet)
        assertEquals("h:0123", saved.patternHash)
        assertTrue(saved.isPatternSet)
        assertEquals(AuthMethod.PIN, saved.authMethod)
        assertEquals(AppTheme.DARK, saved.appTheme)
        assertEquals(AppLanguage.HE, saved.appLanguage)
        assertTrue(saved.shieldActive)
        assertTrue(saved.volumeShortcut)
        assertEquals(0, saved.failedAttempts)
        assertEquals(0L, saved.lockoutUntilMs)
        assertEquals(0, dao.inserts)
    }

    @Test
    fun firstPreferenceSaveKeepsAPinSavedAtTheSameTime() = runTest {
        val saves: List<suspend (PinRepository) -> Unit> =
            listOf(
                { it.setThemeSelection(AppTheme.DARK) },
                { it.setLanguageSelection(AppLanguage.HE) },
                { it.setShieldPersisted(true) },
            )
        for (save in saves) {
            val dao = FakePinDao()
            dao.beforeInsert = { dao.row = PinConfig(pinHash = "h:1234", isPinSet = true) }
            save(repository(dao))
            assertEquals("h:1234", dao.row?.pinHash)
            assertTrue(dao.row?.isPinSet == true)
        }
    }

    @Test
    fun shieldFlagSurvivesMemoryClearAndRestores() = runTest {
        val dao = FakePinDao()
        val first = repository(dao)
        first.setShieldPersisted(true)
        assertTrue(dao.row?.shieldActive == true)
        val restored = repository(dao)
        assertTrue(restored.restoreShield())
        assertTrue(restored.isShieldActiveFlow.value)
        restored.clearShieldMemory()
        assertFalse(restored.isShieldActiveFlow.value)
        assertTrue(dao.row?.shieldActive == true)
        assertTrue(restored.restoreShield())
        restored.setShieldPersisted(false)
        assertFalse(repository(dao).restoreShield())
    }

    @Test
    fun volumeShortcutStaysOffUntilASecretExists() = runTest {
        val dao = FakePinDao()
        dao.row = PinConfig()
        val repository = repository(dao)
        repository.setVolumeShortcut(true)
        assertFalse(dao.row?.volumeShortcut == true)
        dao.row = dao.row?.copy(pinHash = "h:1234", isPinSet = true)
        repository.setVolumeShortcut(true)
        assertTrue(dao.row?.volumeShortcut == true)
    }

    @Test
    fun lockoutShiftIsCapped() = runTest {
        val dao = FakePinDao()
        val clock = MutableClock(10_000L)
        dao.row =
            PinConfig(
                pinHash = "h:9999",
                isPinSet = true,
                authMethod = AuthMethod.PIN,
                failedAttempts = 100,
            )
        val repository = repository(dao, clock = clock)
        val result = repository.validatePin("0000")
        assertFalse(result.isValid)
        assertEquals(101, dao.row?.failedAttempts)
        assertEquals(10_000L + 30_000L * (1L shl 10), result.cooldownUntilMs)
        assertEquals(10_000L, dao.row?.lastAttemptMs)
    }

    @Test
    fun engageRefusesWhenNoSecretExists() = runTest {
        val dao = FakePinDao()
        dao.row = PinConfig(authMethod = AuthMethod.PIN)
        val repository = repository(dao)
        assertFalse(repository.engagePersistedShield())
        assertFalse(dao.row?.shieldActive == true)
        dao.row = dao.row?.copy(pinHash = "h:1234", isPinSet = true)
        assertTrue(repository.engagePersistedShield())
        assertTrue(dao.row?.shieldActive == true)
    }

    @Test
    fun clockSetBackKeepsTheLockout() = runTest {
        val dao = FakePinDao()
        val clock = MutableClock(1_000L)
        dao.row =
            PinConfig(
                pinHash = "h:1234",
                isPinSet = true,
                authMethod = AuthMethod.PIN,
                failedAttempts = 4,
                lockoutUntilMs = 20_000L,
                lastAttemptMs = 40_000L,
            )
        val repository = repository(dao, clock = clock)
        val result = repository.validatePin("1234")
        assertFalse(result.isValid)
        assertEquals(0, result.attemptsRemaining)
        assertEquals(40_000L, result.cooldownUntilMs)
        assertEquals(4, dao.row?.failedAttempts)
        assertTrue(lockoutStillHeld(1_000L, 0L, 40_000L))
        assertFalse(lockoutStillHeld(40_000L, 0L, 40_000L))
    }

    @Test
    fun unreadableDatabaseAcceptsDeviceCredential() = runTest {
        val dao = FakePinDao()
        dao.failReads = true
        val open = repository(dao, credentials = FakeCredentials(true))
        assertTrue(open.confirmDeviceRecovery().isValid)
        val lockedPhone = repository(dao, credentials = FakeCredentials(false))
        assertFalse(lockedPhone.confirmDeviceRecovery().isValid)
    }
}

private fun repository(
    dao: PinDao,
    credentials: DeviceCredentialChecker = FakeCredentials(false),
    hasher: SecretHasher = PlainHasher(),
    clock: TimeSource = MutableClock(),
) = PinRepository(dao, credentials, hasher, clock)

private class MutableClock(var now: Long = 1_000_000L) : TimeSource {
    override fun nowMs(): Long = now
}

private class FakeCredentials(var secure: Boolean) : DeviceCredentialChecker {
    override fun isDeviceSecure(): Boolean = secure
}

private class PlainHasher(private val delayMs: Long = 0) : SecretHasher {
    override fun hash(raw: String): String = "h:$raw"

    override fun matches(raw: String, hash: String): Boolean {
        if (delayMs > 0) Thread.sleep(delayMs)
        return hash == "h:$raw"
    }
}

private class FakePinDao : PinDao {
    var row: PinConfig? = null
    var inserts: Int = 0
    var failReads: Boolean = false
    var beforeInsert: () -> Unit = {}
    private val observed = MutableStateFlow<PinConfig?>(null)

    override fun observeConfig(): Flow<PinConfig?> = observed

    override suspend fun getConfig(): PinConfig? {
        if (failReads) throw IllegalStateException("unreadable")
        return row
    }

    override suspend fun insertIfMissing(config: PinConfig) {
        beforeInsert()
        if (row != null) return
        inserts += 1
        row = config
        observed.value = config
    }

    override suspend fun writePinHash(hash: String) {
        row =
            row?.copy(
                pinHash = hash,
                isPinSet = true,
                failedAttempts = 0,
                lockoutUntilMs = 0L,
                lastAttemptMs = 0L,
            )
    }

    override suspend fun writePatternHash(hash: String) {
        row =
            row?.copy(
                patternHash = hash,
                isPatternSet = true,
                failedAttempts = 0,
                lockoutUntilMs = 0L,
                lastAttemptMs = 0L,
            )
    }

    override suspend fun incrementFailedAttempts() {
        row = row?.copy(failedAttempts = (row?.failedAttempts ?: 0) + 1)
    }

    override suspend fun updateShieldActive(active: Boolean) {
        row = row?.copy(shieldActive = active)
    }

    override suspend fun updateVolumeShortcut(enabled: Boolean) {
        row = row?.copy(volumeShortcut = enabled)
    }

    override suspend fun updateLockout(attempts: Int, lockoutUntilMs: Long, lastAttemptMs: Long) {
        row =
            row?.copy(
                failedAttempts = attempts,
                lockoutUntilMs = lockoutUntilMs,
                lastAttemptMs = lastAttemptMs,
            )
    }

    override suspend fun clearLockout() {
        row = row?.copy(failedAttempts = 0, lockoutUntilMs = 0L, lastAttemptMs = 0L)
    }

    override suspend fun updateAuthMethod(method: AuthMethod) {
        row = row?.copy(authMethod = method)
    }

    override suspend fun updateAppTheme(theme: AppTheme) {
        row = row?.copy(appTheme = theme)
    }

    override suspend fun updateAppLanguage(language: AppLanguage) {
        row = row?.copy(appLanguage = language)
    }
}
