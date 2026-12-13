package com.touchlock.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.touchlock.data.local.dao.PinDao
import com.touchlock.data.local.entity.PinConfig

@Database(
    entities = [PinConfig::class],
    version = 5,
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

        val migrations: Array<Migration> =
            arrayOf(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
    }
}
