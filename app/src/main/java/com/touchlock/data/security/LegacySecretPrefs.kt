package com.touchlock.data.security

import android.content.Context

/** The pre-1.0.1 encrypted prefs file. It can still hold a PIN hash after the Room-only move. */
internal object LegacySecretPrefs {
    const val NAME = "touchlock_secure"

    fun delete(context: Context) {
        context.deleteSharedPreferences(NAME)
    }
}
