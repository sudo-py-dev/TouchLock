package com.touchlock

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.touchlock.data.local.AppDatabase
import com.touchlock.domain.model.AppLanguage
import com.touchlock.domain.model.AppTheme
import com.touchlock.domain.model.AuthMethod
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], application = android.app.Application::class)
class Migration6To7Test {

    @Test
    fun volumeWithAPinBecomesPinAndNewColumnsDefaultOff() {
        val saved = migrate("pin.db", authMethod = "VOLUME_DOWN", pinSet = 1, patternSet = 0)
        assertEquals(AuthMethod.PIN, saved.authMethod)
        assertEquals("pin-hash", saved.pinHash)
        assertEquals(true, saved.isPinSet)
        assertEquals(AppTheme.DARK, saved.appTheme)
        assertEquals(AppLanguage.HE, saved.appLanguage)
        assertFalse(saved.shieldActive)
        assertFalse(saved.volumeShortcut)
        assertEquals(0L, saved.lastAttemptMs)
        assertEquals(3, saved.failedAttempts)
    }

    @Test
    fun volumeWithOnlyAPatternBecomesPattern() {
        val saved = migrate("pattern.db", authMethod = "VOLUME_DOWN", pinSet = 0, patternSet = 1)
        assertEquals(AuthMethod.PATTERN, saved.authMethod)
        assertEquals(true, saved.isPatternSet)
        assertFalse(saved.shieldActive)
    }

    @Test
    fun pinStaysPin() {
        val saved = migrate("pin-active.db", authMethod = "PIN", pinSet = 1, patternSet = 0)
        assertEquals(AuthMethod.PIN, saved.authMethod)
        assertEquals(true, saved.isPinSet)
        assertFalse(saved.isPatternSet)
        assertFalse(saved.shieldActive)
        assertFalse(saved.volumeShortcut)
    }

    @Test
    fun patternStaysPattern() {
        val saved = migrate("pattern-active.db", authMethod = "PATTERN", pinSet = 0, patternSet = 1)
        assertEquals(AuthMethod.PATTERN, saved.authMethod)
        assertEquals(true, saved.isPatternSet)
        assertFalse(saved.isPinSet)
        assertFalse(saved.shieldActive)
        assertFalse(saved.volumeShortcut)
    }

    @Test
    fun volumeWithNoSecretBecomesAnUnusablePin() {
        val saved = migrate("empty.db", authMethod = "VOLUME_DOWN", pinSet = 0, patternSet = 0)
        assertEquals(AuthMethod.PIN, saved.authMethod)
        assertFalse(saved.isPinSet)
        assertFalse(saved.isPatternSet)
    }

    private fun migrate(
        name: String,
        authMethod: String,
        pinSet: Int,
        patternSet: Int,
    ): com.touchlock.data.local.entity.PinConfig {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.deleteDatabase(name)
        val helper =
            FrameworkSQLiteOpenHelperFactory()
                .create(
                    SupportSQLiteOpenHelper.Configuration.builder(context)
                        .name(name)
                        .callback(
                            object : SupportSQLiteOpenHelper.Callback(6) {
                                override fun onCreate(db: SupportSQLiteDatabase) {
                                    db.execSQL(V6_TABLE)
                                }

                                override fun onUpgrade(
                                    db: SupportSQLiteDatabase,
                                    oldVersion: Int,
                                    newVersion: Int,
                                ) = Unit
                            }
                        )
                        .build()
                )
        helper.writableDatabase.use { db ->
            db.execSQL(
                """
                INSERT INTO pin_config (
                    id, pinHash, isPinSet, patternHash, isPatternSet, failedAttempts,
                    lockoutUntilMs, authMethod, app_theme, app_language
                ) VALUES (
                    1, 'pin-hash', $pinSet, 'pattern-hash', $patternSet, 3, 99,
                    '$authMethod', 'DARK', 'HE'
                )
                """
                    .trimIndent()
            )
        }
        helper.close()
        val database =
            Room.databaseBuilder(context, AppDatabase::class.java, name)
                .addMigrations(*AppDatabase.migrations)
                .build()
        val saved = runBlocking { database.pinDao().getConfig()!! }
        database.close()
        return saved
    }

    private companion object {
        const val V6_TABLE =
            """
            CREATE TABLE IF NOT EXISTS `pin_config` (
                `id` INTEGER NOT NULL,
                `pinHash` TEXT NOT NULL,
                `isPinSet` INTEGER NOT NULL,
                `patternHash` TEXT NOT NULL,
                `isPatternSet` INTEGER NOT NULL,
                `failedAttempts` INTEGER NOT NULL,
                `lockoutUntilMs` INTEGER NOT NULL,
                `authMethod` TEXT NOT NULL,
                `app_theme` TEXT NOT NULL,
                `app_language` TEXT NOT NULL,
                PRIMARY KEY(`id`)
            )
            """
    }
}
