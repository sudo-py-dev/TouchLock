package com.touchlock.domain.model

/**
 * Persisted unlock capability. A secret method is usable only when its own secret is saved. Volume
 * is not a lock. [repaired] is what the UI and the overlay must follow so a half-finished change
 * can never become the live lock.
 *
 * The in-memory change session is not persisted. Process death mid-setup drops the session and
 * leaves the previous method in the database. The running overlay reads the same persisted
 * snapshot, so it keeps the old method until a commit lands.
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
            AuthMethod.VOLUME_DOWN -> false
        }

    /** Volume is never a lock by itself. A PIN or pattern must already be saved. */
    fun isUsable(): Boolean = hasSecret(active)

    fun hasAnySecret(): Boolean = pinSaved || patternSaved

    /**
     * A method with no saved secret falls back to a method that has one. It never falls back to
     * volume, which has no secret.
     */
    fun repaired(): UnlockSecrets {
        if (hasSecret(active)) return this
        return when {
            pinSaved -> copy(active = AuthMethod.PIN)
            patternSaved -> copy(active = AuthMethod.PATTERN)
            else -> copy(active = AuthMethod.PIN)
        }
    }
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

fun planUnlockChange(state: UnlockSecrets, request: UnlockRequest): UnlockChange {
    val current = state.repaired()
    return when (request) {
        UnlockRequest.ReplaceSecret -> replaceSecret(current)
        is UnlockRequest.Select -> selectMethod(current, request.method)
    }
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
    if (target == AuthMethod.VOLUME_DOWN) return UnlockChange.Idle
    if (target == current.active) return UnlockChange.Idle
    val next =
        when (target) {
            AuthMethod.VOLUME_DOWN -> UnlockChange.Idle
            AuthMethod.PIN ->
                if (current.pinSaved) UnlockChange.Commit(target)
                else UnlockChange.Setup(target, activate = true)
            AuthMethod.PATTERN ->
                if (current.patternSaved) UnlockChange.Commit(target)
                else UnlockChange.Setup(target, activate = true)
        }
    return if (current.hasSecret(current.active)) {
        UnlockChange.Verify(current.active, next)
    } else {
        next
    }
}
