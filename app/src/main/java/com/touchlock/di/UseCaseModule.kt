package com.touchlock.di

import com.touchlock.data.repository.PinRepository
import com.touchlock.domain.usecase.ValidatePinUseCase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object UseCaseModule {

    @Provides
    @Singleton
    fun provideValidatePinUseCase(repo: PinRepository): ValidatePinUseCase =
        ValidatePinUseCase(repo)
}
