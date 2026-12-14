package com.touchlock.presentation.overlay

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UnlockZoneTest {
    private val phone = 1080 to 2400

    @Test
    fun threeButtonNavUsesTheCornerBelowTheStatusBar() {
        val screen = obstacles(statusTop = 80)
        val zone = place(screen)
        assertEquals(PxRect(980, 80, 1080, 180), zone.bounds)
        assertFalse(zone.bounds.contains(1070f, 40f))
        assertTrue(zone.bounds.contains(1000f, 100f))
    }

    @Test
    fun gestureNavInsetsTheZonePastBackAndTopSwipes() {
        val screen =
            obstacles(
                statusTop = 60,
                system = PxInsets(left = 48, top = 120, right = 48, bottom = 80),
                mandatory = PxInsets(top = 48, bottom = 64),
            )
        val zone = place(screen)
        assertEquals(1032, zone.bounds.right)
        assertEquals(120, zone.bounds.top)
        assertEquals(100, zone.bounds.width)
        assertFalse(startsOnGestureEdge(zone.bounds.left + 1f, zone.bounds.top + 1f, screen))
        assertTrue(startsOnGestureEdge(1070f, 200f, screen))
        assertTrue(startsOnGestureEdge(500f, 10f, screen))
    }

    @Test
    fun mandatoryInsetsWinWhenTheyAreLarger() {
        val screen =
            obstacles(
                system = PxInsets(right = 24, top = 20),
                mandatory = PxInsets(right = 72, top = 96),
            )
        val zone = place(screen)
        assertEquals(1080 - 72, zone.bounds.right)
        assertEquals(96, zone.bounds.top)
    }

    @Test
    fun cutoutInTheCornerPushesTheZoneFurtherInward() {
        val screen =
            obstacles(
                statusTop = 40,
                system = PxInsets(right = 20),
                cutouts = listOf(PxRect(1000, 0, 1080, 90)),
            )
        val zone = place(screen)
        assertTrue(zone.bounds.top >= 90)
        assertTrue(zone.bounds.right <= 1000)
        assertFalse(zone.bounds.contains(1040f, 40f))
    }

    @Test
    fun rtlKeepsThePhysicalTopRight() {
        val screen = obstacles(statusTop = 40, system = PxInsets(left = 64, right = 32))
        assertEquals(place(screen, rtl = false).bounds, place(screen, rtl = true).bounds)
        assertTrue(place(screen, rtl = true).bounds.right > phone.first / 2)
    }

    @Test
    fun rotationRecomputesAgainstTheNewEdges() {
        val portrait =
            place(
                obstacles(
                    width = 1080,
                    height = 2400,
                    system = PxInsets(top = 100, right = 40),
                )
            )
        val landscape =
            place(
                obstacles(
                    width = 2400,
                    height = 1080,
                    system = PxInsets(top = 40, right = 100),
                )
            )
        assertEquals(1080 - 40, portrait.bounds.right)
        assertEquals(2400 - 100, landscape.bounds.right)
        assertEquals(100, portrait.bounds.top)
        assertEquals(40, landscape.bounds.top)
    }

    @Test
    fun higherDensityScalesTheZoneWithoutEnteringTheBand() {
        val density = 3.5f
        val screen =
            obstacles(
                width = (360 * density).toInt(),
                height = (800 * density).toInt(),
                statusTop = (24 * density).toInt(),
                system = PxInsets(right = (24 * density).toInt(), top = (48 * density).toInt()),
            )
        val zone = place(screen, preferred = (100 * density).toInt())
        assertEquals((100 * density).toInt(), zone.bounds.width)
        assertTrue(zone.bounds.right <= screen.widthPx - (24 * density).toInt())
        assertTrue(zone.bounds.top >= (48 * density).toInt())
    }

    @Test
    fun tightInsetsShrinkTheZoneInsteadOfOverlappingGestures() {
        val screen =
            obstacles(
                width = 200,
                height = 200,
                system = PxInsets(left = 80, top = 80, right = 80, bottom = 80),
            )
        val zone = place(screen, preferred = 100, min = 48)
        assertTrue(zone.bounds.width < 48)
        assertFalse(startsOnGestureEdge(zone.bounds.left + 1f, zone.bounds.top + 1f, screen))
    }

    @Test
    fun exclusionStaysWithinTheVerticalCap() {
        val tall = place(obstacles(), preferred = 400, cap = 200)
        assertEquals(200, tall.exclusion?.bottom)
        assertTrue((tall.exclusion?.height ?: 0) <= 200)
        val low = place(obstacles(statusTop = 240), cap = 200)
        assertNull(low.exclusion)
    }

    @Test
    fun buttonPaddingClearsTheSameBands() {
        val screen = obstacles(statusTop = 50, system = PxInsets(top = 80, right = 64))
        val (top, end) = overlayButtonPaddingPx(screen, marginPx = 16)
        assertEquals(80 + 16, top)
        assertEquals(64, end)
        val plain = overlayButtonPaddingPx(obstacles(statusTop = 40), marginPx = 16)
        assertEquals(40 + 16, plain.first)
        assertEquals(16, plain.second)
    }

    private fun obstacles(
        width: Int = phone.first,
        height: Int = phone.second,
        statusTop: Int = 0,
        system: PxInsets = PxInsets(),
        mandatory: PxInsets = PxInsets(),
        cutouts: List<PxRect> = emptyList(),
    ) =
        ScreenObstacles(
            widthPx = width,
            heightPx = height,
            statusTopPx = statusTop,
            system = system,
            mandatory = mandatory,
            cutouts = cutouts,
        )

    private fun place(
        screen: ScreenObstacles,
        preferred: Int = 100,
        min: Int = 48,
        cap: Int = 200,
        rtl: Boolean = false,
    ) = placeUnlockZone(screen, preferred, min, cap, rtl)
}

class SecretTapTrackerTest {
    private val tracker = SecretTapTracker(slopPx = 16f, windowMs = 1000L, requiredTaps = 3)

    @Test
    fun threeTapsInsideTheSlopUnlock() {
        assertFalse(press(0L))
        assertFalse(press(200L))
        assertTrue(press(400L))
    }

    @Test
    fun aSwipeDoesNotCount() {
        tracker.onDown(0f, 0f, inZone = true, onGestureEdge = false)
        tracker.onMove(40f, 0f)
        assertFalse(tracker.onUp(40f, 0f, 100L))
        assertFalse(tap(0f, 0f, 200L))
        assertFalse(tap(0f, 0f, 300L))
    }

    @Test
    fun anEdgeSwipeStartIsIgnored() {
        tracker.onDown(0f, 0f, inZone = true, onGestureEdge = true)
        assertFalse(tracker.onUp(1f, 1f, 50L))
    }

    @Test
    fun tapsOutsideTheWindowDoNotAccumulate() {
        assertFalse(tap(0f, 0f, 0L))
        assertFalse(tap(0f, 0f, 1500L))
        assertFalse(tap(0f, 0f, 1600L))
    }

    @Test
    fun aPointOutsideTheZoneDoesNotCount() {
        tracker.onDown(0f, 0f, inZone = false, onGestureEdge = false)
        assertFalse(tracker.onUp(0f, 0f, 10L))
    }

    private fun press(time: Long): Boolean {
        tracker.onDown(0f, 0f, inZone = true, onGestureEdge = false)
        tracker.onMove(3f, 1f)
        return tracker.onUp(3f, 1f, time)
    }

    private fun tap(x: Float, y: Float, time: Long): Boolean {
        tracker.onDown(x, y, inZone = true, onGestureEdge = false)
        return tracker.onUp(x, y, time)
    }
}
