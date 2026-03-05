package com.touchlock.presentation.overlay

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UnlockTriggerDetectorTest {

    @Test
    fun `three rapid taps trigger unlock`() {
        val detector = UnlockTriggerDetector(maxDelayBetweenTapsMs = 1000L, requiredTaps = 3)
        var time = 1000L
        
        assertFalse(detector.onZoneTapped(time))
        time += 500L
        assertFalse(detector.onZoneTapped(time))
        time += 500L
        assertTrue(detector.onZoneTapped(time))
    }

    @Test
    fun `slow taps do not trigger unlock`() {
        val detector = UnlockTriggerDetector(maxDelayBetweenTapsMs = 1000L, requiredTaps = 3)
        var time = 1000L
        
        assertFalse(detector.onZoneTapped(time))
        time += 1500L // Exceeds 1000ms delay between taps
        assertFalse(detector.onZoneTapped(time))
        time += 500L
        assertFalse(detector.onZoneTapped(time))
    }

    @Test
    fun `multiple rapid taps trigger multiple unlocks`() {
        val detector = UnlockTriggerDetector(maxDelayBetweenTapsMs = 1000L, requiredTaps = 3)
        var time = 1000L
        
        assertFalse(detector.onZoneTapped(time))
        assertFalse(detector.onZoneTapped(time + 10))
        assertTrue(detector.onZoneTapped(time + 20))
        
        assertFalse(detector.onZoneTapped(time + 30))
        assertFalse(detector.onZoneTapped(time + 40))
        assertTrue(detector.onZoneTapped(time + 50))
    }
}
