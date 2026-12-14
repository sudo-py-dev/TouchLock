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
 *
 * A second [begin] retires every token still waiting, so a repeated tap cannot leave the
 * accessibility guard off. A token also expires, so a prompt that never calls back does not stay
 * active.
 */
@Singleton
class RecoveryBroker @Inject constructor() {
    private val resultsFlow = MutableSharedFlow<RecoveryOutcome>(extraBufferCapacity = 8)
    val results: SharedFlow<RecoveryOutcome> = resultsFlow.asSharedFlow()

    private val tokens = AtomicLong(0)
    private val active = ConcurrentHashMap<Long, Long>()

    /** True while any unexpired screen is waiting on the phone PIN, pattern, or password. */
    val inProgress: Boolean
        get() = inProgress(System.currentTimeMillis())

    fun begin(): Long = begin(System.currentTimeMillis())

    fun isActive(token: Long): Boolean = isActive(token, System.currentTimeMillis())

    /** Drops a late or duplicate callback for a token that is no longer waiting. */
    fun publish(token: Long, success: Boolean): Boolean {
        if (active.remove(token) == null) return false
        resultsFlow.tryEmit(RecoveryOutcome(token, success))
        return true
    }

    internal fun begin(nowMs: Long): Long {
        retireExpired(nowMs)
        val superseded = active.keys.toList()
        val token = tokens.incrementAndGet()
        active[token] = nowMs + LIFETIME_MS
        superseded.forEach { publish(it, false) }
        return token
    }

    internal fun isActive(token: Long, nowMs: Long): Boolean {
        retireExpired(nowMs)
        return active.containsKey(token)
    }

    internal fun inProgress(nowMs: Long): Boolean {
        retireExpired(nowMs)
        return active.isNotEmpty()
    }

    private fun retireExpired(nowMs: Long) {
        val expired = active.filterValues { it <= nowMs }.keys.toList()
        expired.forEach { publish(it, false) }
    }

    companion object {
        const val LIFETIME_MS = 60_000L
    }
}
