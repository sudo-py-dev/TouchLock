package com.touchlock.data

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [PinConfig::class], version = 2, exportSchema = true)
abstract class AppDatabase : RoomDatabase() {

    abstract fun pinDao(): PinDao

    companion object {
        const val DATABASE_NAME = "touchlock.db"
    }
}
