package com.touchlock.presentation.overlay

/**
 * Detects the "Corner tap ×3" secret unlock gesture.
 * The required pattern is 3 taps within a localized zone (e.g. top-right corner)
 * within a 2000ms timespan.
 */
class UnlockTriggerDetector(
    private val maxDelayBetweenTapsMs: Long = 1000L,
    private val requiredTaps: Int = 3
) {
    private var tapTimes = mutableListOf<Long>()

    /**
     * Call this when a tap is detected in the hidden trigger zone.
     * @return true if the unlock gesture was successfully completed.
     */
    fun onZoneTapped(currentTimeMs: Long): Boolean {
        // Remove taps that are too old
        tapTimes.removeAll { currentTimeMs - it > maxDelayBetweenTapsMs }
        
        tapTimes.add(currentTimeMs)
        
        if (tapTimes.size >= requiredTaps) {
            tapTimes.clear()
            return true
        }
        return false
    }
}
