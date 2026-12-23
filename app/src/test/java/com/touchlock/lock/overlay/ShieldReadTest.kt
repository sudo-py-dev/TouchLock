package com.touchlock.lock.overlay

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ShieldReadTest {
    @Test
    fun failedShieldReadFailsClosed() = runTest {
        assertEquals(ShieldRead.ON, shieldBeforeFirstFrame { true })
        assertEquals(ShieldRead.OFF, shieldBeforeFirstFrame { false })
        assertEquals(
            ShieldRead.UNREADABLE,
            shieldBeforeFirstFrame { throw IllegalStateException("room") },
        )
    }
}
