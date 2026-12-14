package com.touchlock.presentation.recovery

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/** Result of one in-process device-credential prompt. [token] selects the screen that asked. */
data class RecoveryOutcome(val token: Long, val success: Boolean)

/**
 * In-process result of a device-credential prompt. The activity is not exported, and nothing is
 * written to an intent extra that another app could forge. Each caller keeps the token from [begin]
 * and ignores outcomes for any other token.
 */
@Singleton
class RecoveryBroker @Inject constructor() {
    private val resultsFlow = MutableSharedFlow<RecoveryOutcome>(extraBufferCapacity = 4)
    val results: SharedFlow<RecoveryOutcome> = resultsFlow.asSharedFlow()

    private val tokens = AtomicLong(0)
    private val active = ConcurrentHashMap.newKeySet<Long>()

    /** True while any screen is waiting on the phone's own PIN, pattern, or password. */
    val inProgress: Boolean
        get() = active.isNotEmpty()

    fun begin(): Long {
        val token = tokens.incrementAndGet()
        active.add(token)
        return token
    }

    fun isActive(token: Long): Boolean = active.contains(token)

    /** Drops a late or duplicate callback for a token that is no longer waiting. */
    fun publish(token: Long, success: Boolean): Boolean {
        if (!active.remove(token)) return false
        resultsFlow.tryEmit(RecoveryOutcome(token, success))
        return true
    }
}
