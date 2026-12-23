package com.touchlock.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.touchlock.data.local.dao.PinDao
import com.touchlock.data.local.entity.PinConfig

@Database(entities = [PinConfig::class], version = 1, exportSchema = true)
abstract class AppDatabase : RoomDatabase() {

    abstract fun pinDao(): PinDao

    companion object {
        const val DATABASE_NAME = "touchlock.db"
    }
}
