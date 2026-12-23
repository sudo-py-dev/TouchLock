package com.touchlock.lock.guard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShadeGuardTest {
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
    fun phoneUnlockAndVolumePanelProduceNoAccessibilityAction() {
        assertEquals(ShadeAction.NONE, shadeAction(31, SYSTEM_UI, "NotificationShade", true))
        assertEquals(ShadeAction.NONE, shadeAction(26, SYSTEM_UI, "StatusBar", true))
        assertEquals(
            ShadeAction.NONE,
            shadeAction(30, SYSTEM_UI, "com.android.systemui.volume.VolumeDialogImpl", false),
        )
        assertEquals(ShadeAction.NONE, shadeAction(33, SYSTEM_UI, "VolumePanel", false))
        assertEquals(ShadeAction.NONE, shadeAction(28, SYSTEM_UI, "VOLUME_DIALOG", false))
        assertTrue(isVolumePanel("com.android.systemui.volume.VolumeDialog"))
        assertFalse(isVolumePanel(null))
        assertFalse(isVolumePanel("NotificationShade"))
    }
}
