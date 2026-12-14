package com.touchlock

import com.touchlock.presentation.overlay.ShieldRead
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

    private companion object {
        const val SYSTEM_UI = "com.android.systemui"
    }

    @Test
    fun modernShadeDismissesWithoutBackAndOlderVersionsPressBack() {
        assertEquals(
            ShadeAction.DISMISS_SHADE,
            shadeAction(31, SYSTEM_UI, "NotificationShade", false),
        )
        assertEquals(ShadeAction.DISMISS_SHADE, shadeAction(36, SYSTEM_UI, null, false))
        assertEquals(ShadeAction.BACK, shadeAction(30, SYSTEM_UI, "StatusBar", false))
        assertEquals(ShadeAction.BACK, shadeAction(26, SYSTEM_UI, null, false))
        assertEquals(ShadeAction.NONE, shadeAction(31, "com.android.settings", "StatusBar", false))
    }

    @Test
    fun recoveryAndVolumePanelProduceNoAccessibilityAction() {
        assertEquals(ShadeAction.NONE, shadeAction(31, SYSTEM_UI, "NotificationShade", true))
        assertEquals(ShadeAction.NONE, shadeAction(26, SYSTEM_UI, "StatusBar", true))
        assertEquals(
            ShadeAction.NONE,
            shadeAction(30, SYSTEM_UI, "com.android.systemui.volume.VolumeDialogImpl", false),
        )
        assertEquals(ShadeAction.NONE, shadeAction(33, SYSTEM_UI, "VolumePanel", false))
        assertEquals(ShadeAction.NONE, shadeAction(28, SYSTEM_UI, "VOLUME_DIALOG", false))
        assertTrue(com.touchlock.service.isVolumePanel("com.android.systemui.volume.VolumeDialog"))
        assertFalse(com.touchlock.service.isVolumePanel(null))
        assertFalse(com.touchlock.service.isVolumePanel("NotificationShade"))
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
        assertEquals(
            RecoveryStop.IGNORE,
            recoveryDestroyAction(alreadyPublished = false, changingConfigurations = true),
        )
    }

    @Test
    fun aSecondRecoveryRetiresTheOutstandingToken() {
        val broker = RecoveryBroker()
        val first = broker.begin(nowMs = 1_000L)
        val second = broker.begin(nowMs = 1_000L)
        assertFalse(broker.isActive(first, nowMs = 1_000L))
        assertFalse(broker.publish(first, true))
        assertTrue(broker.isActive(second, nowMs = 1_000L))
        assertTrue(broker.inProgress(1_000L))
        assertTrue(broker.publish(second, false))
        assertFalse(broker.inProgress(1_000L))
    }

    @Test
    fun recoveryTokensExpire() {
        val broker = RecoveryBroker()
        val token = broker.begin(nowMs = 5_000L)
        assertTrue(broker.isActive(token, nowMs = 5_000L + RecoveryBroker.LIFETIME_MS - 1))
        assertFalse(broker.isActive(token, nowMs = 5_000L + RecoveryBroker.LIFETIME_MS))
        assertFalse(broker.inProgress(5_000L + RecoveryBroker.LIFETIME_MS))
        assertFalse(broker.publish(token, true))
    }

    @Test
    fun failedShieldReadFailsClosed() = runTest {
        assertEquals(ShieldRead.ON, shieldBeforeFirstFrame { true })
        assertEquals(ShieldRead.OFF, shieldBeforeFirstFrame { false })
        assertEquals(
            ShieldRead.UNREADABLE,
            shieldBeforeFirstFrame { throw IllegalStateException("room") },
        )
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
