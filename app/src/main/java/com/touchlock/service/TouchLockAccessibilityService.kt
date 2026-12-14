package com.touchlock.service

import android.accessibilityservice.AccessibilityService
import android.os.Build
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import com.touchlock.data.repository.PinRepository
import com.touchlock.presentation.recovery.RecoveryBroker
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

@AndroidEntryPoint
class TouchLockAccessibilityService : AccessibilityService() {

    @Inject lateinit var pinRepository: PinRepository

    @Inject lateinit var recoveryBroker: RecoveryBroker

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
        val packageName = event.packageName?.toString() ?: return
        if (packageName != "com.android.systemui") return
        when (
            shadeAction(
                Build.VERSION.SDK_INT,
                event.packageName,
                event.className,
                recoveryBroker.inProgress,
            )
        ) {
            ShadeAction.NONE -> Unit
            ShadeAction.DISMISS_SHADE ->
                performGlobalAction(GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE)
            ShadeAction.BACK -> performGlobalAction(GLOBAL_ACTION_BACK)
        }
    }

    override fun onInterrupt() {
        // Handle interruption
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.d("TouchLockAccessibility", "Service Connected")
    }
}
