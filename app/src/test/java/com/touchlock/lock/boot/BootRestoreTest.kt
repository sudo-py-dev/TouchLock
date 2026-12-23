package com.touchlock.lock.boot

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BootRestoreTest {
    @Test
    fun bootRestoreRetriesRoomErrorsAndDoesNotStartWhenTheShieldIsOff() = runTest {
        var reads = 0
        var starts = 0
        val recovered =
            restoreOverlayAfterBoot(
                pause = {},
                readShield = {
                    reads += 1
                    if (reads < 3) throw IllegalStateException("locked")
                    true
                },
                canDrawOverlays = { true },
                startOverlay = { starts += 1 },
            )
        assertTrue(recovered)
        assertEquals(3, reads)
        assertEquals(1, starts)

        var offStarts = 0
        val off =
            restoreOverlayAfterBoot(
                pause = {},
                readShield = { false },
                canDrawOverlays = { true },
                startOverlay = { offStarts += 1 },
            )
        assertTrue(off)
        assertEquals(0, offStarts)

        var exhaustedStarts = 0
        val exhausted =
            restoreOverlayAfterBoot(
                pause = {},
                readShield = { throw IllegalStateException("locked") },
                canDrawOverlays = { true },
                startOverlay = { exhaustedStarts += 1 },
            )
        assertFalse(exhausted)
        assertEquals(1, exhaustedStarts)
    }

    @Test
    fun bootRestoreDoesNotSwallowCancellation() = runTest {
        var cancelled = false
        try {
            restoreOverlayAfterBoot(
                pause = {},
                readShield = { throw CancellationException("stopped") },
                canDrawOverlays = { true },
                startOverlay = {},
            )
        } catch (_: CancellationException) {
            cancelled = true
        }
        assertTrue(cancelled)
    }
}
