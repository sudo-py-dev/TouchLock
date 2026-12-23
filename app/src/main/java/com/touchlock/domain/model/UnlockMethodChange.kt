package com.touchlock.domain.model

/**
 * Which secrets are saved and which one is active. A method is usable only when its own secret is
 * saved, so an unfinished setup can never become the live lock.
 *
 * A method change in progress lives only in memory. If the app stops mid-setup, the database and
 * the running overlay keep the previous method.
 */
data class UnlockSecrets(
    val active: AuthMethod,
    val pinSaved: Boolean,
    val patternSaved: Boolean,
) {
    fun hasSecret(method: AuthMethod): Boolean =
        when (method) {
            AuthMethod.PIN -> pinSaved
            AuthMethod.PATTERN -> patternSaved
        }

    /** The lock can turn on only when this is true. */
    fun isUsable(): Boolean = hasSecret(active)

    fun hasAnySecret(): Boolean = pinSaved || patternSaved
}

sealed interface UnlockRequest {
    data class Select(val method: AuthMethod) : UnlockRequest

    data object ReplaceSecret : UnlockRequest
}

/** Next step of a method change. Only [UnlockChange.Commit] and a finished setup write the row. */
sealed interface UnlockChange {
    data object Idle : UnlockChange

    data class Verify(val method: AuthMethod, val next: UnlockChange) : UnlockChange

    data class Setup(val method: AuthMethod, val activate: Boolean) : UnlockChange

    data class Commit(val method: AuthMethod) : UnlockChange
}

fun planUnlockChange(state: UnlockSecrets, request: UnlockRequest): UnlockChange =
    when (request) {
        UnlockRequest.ReplaceSecret -> replaceSecret(state)
        is UnlockRequest.Select -> selectMethod(state, request.method)
    }

/** Verification succeeded. Setup and commit stay put until the caller finishes them. */
fun advanceUnlockChange(session: UnlockChange): UnlockChange =
    when (session) {
        is UnlockChange.Verify -> session.next
        else -> session
    }

private fun replaceSecret(current: UnlockSecrets): UnlockChange {
    if (!current.hasSecret(current.active)) {
        return UnlockChange.Setup(current.active, activate = true)
    }
    return UnlockChange.Verify(
        method = current.active,
        next = UnlockChange.Setup(current.active, activate = false),
    )
}

private fun selectMethod(current: UnlockSecrets, target: AuthMethod): UnlockChange {
    if (target == current.active) return UnlockChange.Idle
    val next =
        if (current.hasSecret(target)) UnlockChange.Commit(target)
        else UnlockChange.Setup(target, activate = true)
    return if (current.hasSecret(current.active)) {
        UnlockChange.Verify(current.active, next)
    } else {
        next
    }
}
