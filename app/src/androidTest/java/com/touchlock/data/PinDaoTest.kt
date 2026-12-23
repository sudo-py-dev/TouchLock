package com.touchlock.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.touchlock.model.AppLanguage
import com.touchlock.model.AppTheme
import com.touchlock.model.AuthMethod
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PinDaoTest {
    private lateinit var database: AppDatabase

    @Before
    fun setUp() {
        database =
            Room.inMemoryDatabaseBuilder(
                    ApplicationProvider.getApplicationContext(),
                    AppDatabase::class.java,
                )
                .build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun storesAndReadsUpdatedPreferences() = runTest {
        val dao = database.pinDao()
        dao.insertIfMissing(PinConfig())
        dao.updateAuthMethod(AuthMethod.PATTERN)
        dao.updateAppTheme(AppTheme.DARK)
        dao.updateAppLanguage(AppLanguage.HE)

        assertEquals(
            PinConfig(
                authMethod = AuthMethod.PATTERN,
                appTheme = AppTheme.DARK,
                appLanguage = AppLanguage.HE,
            ),
            dao.observeConfig().first(),
        )
    }

    @Test
    fun insertIfMissingKeepsTheExistingRow() = runTest {
        val dao = database.pinDao()
        dao.saveSecretHash(AuthMethod.PIN, "hash", activate = true)
        val saved = dao.getConfig()
        dao.insertIfMissing(PinConfig())
        assertEquals(saved, dao.getConfig())
        assertEquals("hash", saved?.pinHash)
    }

    @Test
    fun clearingLockoutPreservesPreferences() = runTest {
        val dao = database.pinDao()
        val config = PinConfig(appTheme = AppTheme.DARK, appLanguage = AppLanguage.HE)
        dao.insertIfMissing(config)
        dao.updateLockout(4, 20_000L, 1_000L)
        assertEquals(
            config.copy(failedAttempts = 4, lockoutUntilMs = 20_000L, lastAttemptMs = 1_000L),
            dao.getConfig(),
        )
        dao.clearLockout()
        assertEquals(config, dao.getConfig())
    }
}
