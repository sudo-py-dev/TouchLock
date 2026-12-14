package com.touchlock.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.touchlock.data.repository.PinRepository
import com.touchlock.presentation.overlay.OverlayService
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Restarts the overlay after a normal boot only when the lock was still on. QUICKBOOT_POWERON is
 * not a protected broadcast, so it is ignored. The app is not direct-boot aware, so locked-boot is
 * ignored too.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repository =
                    EntryPointAccessors.fromApplication(
                            context.applicationContext,
                            BootEntryPoint::class.java,
                        )
                        .pinRepository()
                restoreOverlayAfterBoot(
                    readShield = { repository.isShieldPersisted() },
                    canDrawOverlays = { Settings.canDrawOverlays(context) },
                    startOverlay = { OverlayService.start(context) },
                )
            } finally {
                pending.finish()
            }
        }
    }
}

@dagger.hilt.EntryPoint
@dagger.hilt.InstallIn(dagger.hilt.components.SingletonComponent::class)
interface BootEntryPoint {
    fun pinRepository(): PinRepository
}
