package com.touchlock.data

import com.touchlock.model.AppLanguage
import com.touchlock.model.AppTheme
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
        dao.row = PinConfig(pinHash = "h:1234")
        val repository = repository(dao)
        val wrong = repository.validatePin("0000")
        assertFalse(wrong.isValid)
        assertEquals(1, dao.row?.failedAttempts)
        val right = repository.validatePin("1234")
        assertTrue(right.isValid)
        assertEquals(0, dao.row?.failedAttempts)
    }

    @Test
    fun parallelFailuresEachCountAndTheLockoutCannotBeOutrun() = runTest {
        val dao = FakePinDao()
        dao.row = PinConfig(pinHash = "h:9999")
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
    fun savingAPinKeepsTheOtherSettings() = runTest {
        val dao = FakePinDao()
        val before =
            PinConfig(
                appTheme = AppTheme.DARK,
                appLanguage = AppLanguage.HE,
                shieldActive = true,
                failedAttempts = 2,
                lockoutUntilMs = 50L,
                volumeShortcut = true,
            )
        dao.row = before
        repository(dao).savePin("1234")
        assertEquals(
            before.copy(pinHash = "h:1234", failedAttempts = 0, lockoutUntilMs = 0L),
            dao.row,
        )
        assertEquals(0, dao.inserts)
    }

    @Test
    fun aPinOutsideTheRulesIsRefused() = runTest {
        val dao = FakePinDao()
        for (bad in listOf("123", "1234567", "12a4")) {
            assertTrue(runCatching { repository(dao).savePin(bad) }.isFailure)
        }
        assertEquals(null, dao.row)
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
            dao.beforeInsert = { dao.row = PinConfig(pinHash = "h:1234") }
            save(repository(dao))
            assertEquals("h:1234", dao.row?.pinHash)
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
    fun lockoutShiftIsCapped() = runTest {
        val dao = FakePinDao()
        val clock = MutableClock(10_000L)
        dao.row =
            PinConfig(
                pinHash = "h:9999",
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
    fun lockTurnsOnOnlyWhenItCanBeOpenedAgain() = runTest {
        val nothing = FakePinDao()
        assertFalse(repository(nothing, FakeCredentials(false)).engagePersistedShield())
        assertFalse(nothing.row?.shieldActive == true)

        val pinOnly = FakePinDao()
        pinOnly.row = PinConfig(pinHash = "h:1234")
        assertTrue(repository(pinOnly, FakeCredentials(false)).engagePersistedShield())
        assertTrue(pinOnly.row?.shieldActive == true)

        // A phone lock is enough on a fresh install with no row and no PIN.
        val phoneLock = FakePinDao()
        assertTrue(repository(phoneLock, FakeCredentials(true)).engagePersistedShield())
        assertTrue(phoneLock.row?.shieldActive == true)
    }

    @Test
    fun clockSetBackKeepsTheLockout() = runTest {
        val dao = FakePinDao()
        val clock = MutableClock(1_000L)
        dao.row =
            PinConfig(
                pinHash = "h:1234",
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

    override suspend fun updateAppTheme(theme: AppTheme) {
        row = row?.copy(appTheme = theme)
    }

    override suspend fun updateAppLanguage(language: AppLanguage) {
        row = row?.copy(appLanguage = language)
    }
}
