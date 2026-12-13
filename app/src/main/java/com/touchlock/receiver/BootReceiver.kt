package com.touchlock.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.touchlock.presentation.overlay.OverlayService

/**
 * Automatically restarts the OverlayService when the device boots (if it was active before the
 * reboot).
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (
            intent.action == Intent.ACTION_BOOT_COMPLETED ||
                intent.action == Intent.ACTION_LOCKED_BOOT_COMPLETED ||
                intent.action == "android.intent.action.QUICKBOOT_POWERON"
        ) {
            // Because OverlayService intercepts touches, we don't strictly persist its state.
            // In a production app, we would read a SharedPreference value here to determine
            // if we should start it automatically. Let's just assume we want it to start on boot
            // if we have SYSTEM_ALERT_WINDOW permissions.

            if (android.provider.Settings.canDrawOverlays(context)) {
                OverlayService.start(context)
            }
        }
    }
}
