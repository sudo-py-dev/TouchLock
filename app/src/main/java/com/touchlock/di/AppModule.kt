package com.touchlock.di

import android.content.Context
import androidx.room.Room
import com.touchlock.data.local.AppDatabase
import com.touchlock.data.local.dao.PinDao
import com.touchlock.data.security.BcryptSecretHasher
import com.touchlock.data.security.DeviceCredentialChecker
import com.touchlock.data.security.KeyguardDeviceCredentialChecker
import com.touchlock.data.security.SecretHasher
import com.touchlock.data.security.SystemTimeSource
import com.touchlock.data.security.TimeSource
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Singleton
    @Provides
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(
                context,
                AppDatabase::class.java,
                AppDatabase.DATABASE_NAME,
            )
            .addMigrations(*AppDatabase.migrations)
            .fallbackToDestructiveMigrationOnDowngrade()
            .build()

    @Provides fun providePinDao(db: AppDatabase): PinDao = db.pinDao()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class SecurityModule {
    @Binds
    abstract fun deviceCredentials(impl: KeyguardDeviceCredentialChecker): DeviceCredentialChecker

    @Binds abstract fun secretHasher(impl: BcryptSecretHasher): SecretHasher

    @Binds abstract fun timeSource(impl: SystemTimeSource): TimeSource
}
