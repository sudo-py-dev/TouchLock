package com.touchlock.lock.guard

import android.accessibilityservice.AccessibilityService
import android.os.Build
import android.view.accessibility.AccessibilityEvent
import com.touchlock.data.PinRepository
import com.touchlock.unlock.phone.PhoneUnlockBroker
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Optional service that closes the notification shade while the lock is on. */
@AndroidEntryPoint
class TouchLockAccessibilityService : AccessibilityService() {

    @Inject lateinit var pinRepository: PinRepository

    @Inject lateinit var phoneUnlockBroker: PhoneUnlockBroker

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var isShieldActive = false

    override fun onCreate() {
        super.onCreate()
        serviceScope.launch {
            pinRepository.isShieldActiveFlow.collect { active ->
                isShieldActive = active
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (!isShieldActive) return

        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        when (
            shadeAction(
                Build.VERSION.SDK_INT,
                event.packageName,
                event.className,
                phoneUnlockBroker.inProgress,
            )
        ) {
            ShadeAction.NONE -> Unit
            ShadeAction.DISMISS_SHADE ->
                performGlobalAction(GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE)
            ShadeAction.BACK -> performGlobalAction(GLOBAL_ACTION_BACK)
        }
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}
