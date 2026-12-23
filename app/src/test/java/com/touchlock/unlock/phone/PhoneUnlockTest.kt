package com.touchlock.unlock.phone

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneUnlockTest {
    @Test
    fun credentialHandoffDoesNotCountAsLeaving() {
        assertEquals(
            PromptExit.IGNORE,
            promptStopAction(awaitingSystemUi = true, alreadyPublished = false),
        )
        assertEquals(
            PromptExit.CANCEL,
            promptStopAction(awaitingSystemUi = false, alreadyPublished = false),
        )
        assertEquals(
            PromptExit.IGNORE,
            promptStopAction(awaitingSystemUi = false, alreadyPublished = true),
        )
        assertEquals(
            PromptExit.CANCEL,
            promptResumeAction(leftForSystemUi = true, alreadyPublished = false),
        )
        assertEquals(
            PromptExit.IGNORE,
            promptResumeAction(leftForSystemUi = false, alreadyPublished = false),
        )
        assertEquals(PromptExit.CANCEL, promptDestroyAction(alreadyPublished = false))
        assertEquals(PromptExit.IGNORE, promptDestroyAction(alreadyPublished = true))
        assertEquals(
            PromptExit.IGNORE,
            promptDestroyAction(alreadyPublished = false, changingConfigurations = true),
        )
    }

    @Test
    fun aSecondPromptRetiresTheOutstandingToken() {
        val broker = PhoneUnlockBroker()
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
    fun promptTokensExpire() {
        val broker = PhoneUnlockBroker()
        val token = broker.begin(nowMs = 5_000L)
        assertTrue(broker.isActive(token, nowMs = 5_000L + PhoneUnlockBroker.LIFETIME_MS - 1))
        assertFalse(broker.isActive(token, nowMs = 5_000L + PhoneUnlockBroker.LIFETIME_MS))
        assertFalse(broker.inProgress(5_000L + PhoneUnlockBroker.LIFETIME_MS))
        assertFalse(broker.publish(token, true))
    }
}
