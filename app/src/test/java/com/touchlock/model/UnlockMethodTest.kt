package com.touchlock.model

import org.junit.Assert.assertEquals
import org.junit.Test

class UnlockMethodTest {

    @Test
    fun thePhoneLockAlwaysWinsWhenItExists() {
        assertEquals(UnlockMethod.PHONE_LOCK, unlockMethod(phoneSecure = true, pinSaved = false))
        assertEquals(UnlockMethod.PHONE_LOCK, unlockMethod(phoneSecure = true, pinSaved = true))
    }

    @Test
    fun thePinIsOnlyTheFallback() {
        assertEquals(UnlockMethod.PIN, unlockMethod(phoneSecure = false, pinSaved = true))
        assertEquals(UnlockMethod.NONE, unlockMethod(phoneSecure = false, pinSaved = false))
    }
}
