package com.touchlock.presentation.recovery

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * In-process result of a device-credential prompt. The activity is not exported, and nothing is
 * written to an intent extra that another app could forge.
 */
@Singleton
class RecoveryBroker @Inject constructor() {
    private val resultsFlow = MutableSharedFlow<Boolean>(extraBufferCapacity = 1)
    val results: SharedFlow<Boolean> = resultsFlow.asSharedFlow()

    fun publish(success: Boolean) {
        resultsFlow.tryEmit(success)
    }
}
