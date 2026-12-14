package com.touchlock

import com.touchlock.presentation.overlay.shieldBeforeFirstFrame
import com.touchlock.presentation.recovery.RecoveryBroker
import com.touchlock.presentation.recovery.RecoveryStop
import com.touchlock.presentation.recovery.recoveryDestroyAction
import com.touchlock.presentation.recovery.recoveryResumeAction
import com.touchlock.presentation.recovery.recoveryStopAction
import com.touchlock.receiver.restoreOverlayAfterBoot
import com.touchlock.service.ShadeAction
import com.touchlock.service.shadeAction
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RescanLogicTest {

    @Test
    fun modernShadeDismissesWithoutBackAndOlderVersionsPressBack() {
        assertEquals(ShadeAction.DISMISS_SHADE, shadeAction(31, "NotificationShade", false))
        assertEquals(ShadeAction.DISMISS_SHADE, shadeAction(36, null, false))
        assertEquals(ShadeAction.BACK, shadeAction(30, "StatusBar", false))
        assertEquals(ShadeAction.BACK, shadeAction(26, null, false))
    }

    @Test
    fun recoveryAndVolumePanelProduceNoAccessibilityAction() {
        assertEquals(ShadeAction.NONE, shadeAction(31, "NotificationShade", true))
        assertEquals(ShadeAction.NONE, shadeAction(26, "StatusBar", true))
        assertEquals(
            ShadeAction.NONE,
            shadeAction(30, "com.android.systemui.volume.VolumeDialogImpl", false),
        )
        assertEquals(ShadeAction.NONE, shadeAction(33, "VolumePanel", false))
    }

    @Test
    fun credentialHandoffDoesNotCountAsLeaving() {
        assertEquals(
            RecoveryStop.IGNORE,
            recoveryStopAction(awaitingSystemUi = true, alreadyPublished = false),
        )
        assertEquals(
            RecoveryStop.CANCEL,
            recoveryStopAction(awaitingSystemUi = false, alreadyPublished = false),
        )
        assertEquals(
            RecoveryStop.IGNORE,
            recoveryStopAction(awaitingSystemUi = false, alreadyPublished = true),
        )
        assertEquals(
            RecoveryStop.CANCEL,
            recoveryResumeAction(leftForSystemUi = true, alreadyPublished = false),
        )
        assertEquals(
            RecoveryStop.IGNORE,
            recoveryResumeAction(leftForSystemUi = false, alreadyPublished = false),
        )
        assertEquals(RecoveryStop.CANCEL, recoveryDestroyAction(alreadyPublished = false))
        assertEquals(RecoveryStop.IGNORE, recoveryDestroyAction(alreadyPublished = true))
    }

    @Test
    fun recoveryResultsStayOnTheRequestingToken() {
        val broker = RecoveryBroker()
        val overlay = broker.begin()
        val setup = broker.begin()
        assertTrue(broker.inProgress)
        assertTrue(broker.publish(overlay, true))
        assertFalse(broker.isActive(overlay))
        assertTrue(broker.isActive(setup))
        assertFalse(broker.publish(overlay, false))
        assertTrue(broker.publish(setup, false))
        assertFalse(broker.inProgress)
    }

    @Test
    fun failedShieldReadFailsClosed() {
        assertTrue(shieldBeforeFirstFrame { true })
        assertFalse(shieldBeforeFirstFrame { false })
        assertTrue(shieldBeforeFirstFrame { throw IllegalStateException("room") })
    }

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

        val exhausted =
            restoreOverlayAfterBoot(
                pause = {},
                readShield = { throw IllegalStateException("locked") },
                canDrawOverlays = { true },
                startOverlay = {},
            )
        assertFalse(exhausted)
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
