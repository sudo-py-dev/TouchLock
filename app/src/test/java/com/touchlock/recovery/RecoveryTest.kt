package com.touchlock.recovery

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecoveryTest {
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
}
