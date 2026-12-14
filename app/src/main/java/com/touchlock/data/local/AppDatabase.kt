package com.touchlock.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.touchlock.data.local.dao.PinDao
import com.touchlock.data.local.entity.PinConfig

@Database(
    entities = [PinConfig::class],
    version = 8,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun pinDao(): PinDao

    companion object {
        const val DATABASE_NAME = "touchlock_overlay.db"

        val MIGRATION_1_2 =
            object : Migration(1, 2) {
                override fun migrate(database: SupportSQLiteDatabase) {
                    database.execSQL(
                        "ALTER TABLE pin_config ADD COLUMN authMethod TEXT NOT NULL DEFAULT 'PIN'"
                    )
                }
            }

        val MIGRATION_2_3 =
            object : Migration(2, 3) {
                override fun migrate(database: SupportSQLiteDatabase) {
                    database.execSQL(
                        "ALTER TABLE pin_config ADD COLUMN app_theme TEXT NOT NULL DEFAULT 'SYSTEM'"
                    )
                }
            }

        val MIGRATION_3_4 =
            object : Migration(3, 4) {
                override fun migrate(database: SupportSQLiteDatabase) {
                    database.execSQL(
                        "ALTER TABLE pin_config ADD COLUMN app_language TEXT NOT NULL DEFAULT 'SYSTEM'"
                    )
                }
            }

        val MIGRATION_4_5 =
            object : Migration(4, 5) {
                override fun migrate(database: SupportSQLiteDatabase) {
                    // Safely migrate any Biometric users to PIN
                    database.execSQL(
                        "UPDATE pin_config SET authMethod = 'PIN' WHERE authMethod = 'BIOMETRIC'"
                    )
                }
            }

        val MIGRATION_5_6 =
            object : Migration(5, 6) {
                override fun migrate(database: SupportSQLiteDatabase) {
                    database.execSQL(
                        "ALTER TABLE pin_config ADD COLUMN patternHash TEXT NOT NULL DEFAULT ''"
                    )
                    database.execSQL(
                        "ALTER TABLE pin_config ADD COLUMN isPatternSet INTEGER NOT NULL DEFAULT 0"
                    )
                    database.execSQL(
                        """
                        UPDATE pin_config
                        SET patternHash = pinHash,
                            isPatternSet = CASE WHEN isPinSet = 1 THEN 1 ELSE 0 END,
                            pinHash = '',
                            isPinSet = 0
                        WHERE authMethod = 'PATTERN'
                        """
                            .trimIndent()
                    )
                    database.execSQL(
                        """
                        UPDATE pin_config SET authMethod = 'VOLUME_DOWN'
                        WHERE (authMethod = 'PIN' AND isPinSet = 0)
                           OR (authMethod = 'PATTERN' AND isPatternSet = 0)
                        """
                            .trimIndent()
                    )
                }
            }

        val MIGRATION_6_7 =
            object : Migration(6, 7) {
                override fun migrate(database: SupportSQLiteDatabase) {
                    database.execSQL(
                        "ALTER TABLE pin_config ADD COLUMN shield_active INTEGER NOT NULL DEFAULT 0"
                    )
                    database.execSQL(
                        "ALTER TABLE pin_config ADD COLUMN volume_shortcut INTEGER NOT NULL DEFAULT 0"
                    )
                    database.execSQL(
                        """
                        UPDATE pin_config SET authMethod = 'PIN'
                        WHERE authMethod = 'VOLUME_DOWN' AND isPinSet = 1
                        """
                            .trimIndent()
                    )
                    database.execSQL(
                        """
                        UPDATE pin_config SET authMethod = 'PATTERN'
                        WHERE authMethod = 'VOLUME_DOWN' AND isPinSet = 0 AND isPatternSet = 1
                        """
                            .trimIndent()
                    )
                    database.execSQL(
                        """
                        UPDATE pin_config SET authMethod = 'PIN'
                        WHERE authMethod = 'VOLUME_DOWN'
                        """
                            .trimIndent()
                    )
                }
            }

        val MIGRATION_7_8 =
            object : Migration(7, 8) {
                override fun migrate(database: SupportSQLiteDatabase) {
                    database.execSQL(
                        "ALTER TABLE pin_config ADD COLUMN last_attempt_ms INTEGER NOT NULL DEFAULT 0"
                    )
                }
            }

        val migrations: Array<Migration> =
            arrayOf(
                MIGRATION_1_2,
                MIGRATION_2_3,
                MIGRATION_3_4,
                MIGRATION_4_5,
                MIGRATION_5_6,
                MIGRATION_6_7,
                MIGRATION_7_8,
            )
    }
}
