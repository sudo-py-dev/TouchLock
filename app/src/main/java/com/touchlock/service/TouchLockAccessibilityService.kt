package com.touchlock.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import com.touchlock.data.repository.PinRepository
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

        // Detect if notification shade or recent apps are opened
        if (
            event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ||
                event.eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED
        ) {
            val packageName = event.packageName?.toString() ?: ""
            if (packageName == "com.android.systemui") {
                // If it's system UI (shade, recents, etc), we try to close it
                performGlobalAction(GLOBAL_ACTION_BACK)
                // For some devices, multiple backs are needed or a home action
                // performGlobalAction(GLOBAL_ACTION_HOME) // Optional: might be too intrusive
            }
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
