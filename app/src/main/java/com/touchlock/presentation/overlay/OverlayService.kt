package com.touchlock.presentation.overlay

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.core.app.NotificationCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.touchlock.R
import com.touchlock.domain.usecase.ValidatePinUseCase
import com.touchlock.presentation.setup.SetupActivity
import com.touchlock.presentation.theme.BlurCapability
import com.touchlock.presentation.theme.LayoutSize
import com.touchlock.presentation.theme.Spacing
import com.touchlock.presentation.theme.TouchLockTheme
import com.touchlock.presentation.theme.ViewContextWrapper
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@AndroidEntryPoint
class OverlayService : Service(), LifecycleOwner, SavedStateRegistryOwner {

    companion object {
        var isRunning = false
            private set

        private var _isSetupVisible = MutableStateFlow(false)
        val isSetupVisible = _isSetupVisible

        fun setSetupVisible(visible: Boolean) {
            _isSetupVisible.value = visible
        }

        fun start(context: Context) {
            val intent = Intent(context, OverlayService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, OverlayService::class.java)
            context.stopService(intent)
        }
    }

    @Inject lateinit var validatePinUseCase: ValidatePinUseCase

    @Inject lateinit var pinRepository: com.touchlock.data.repository.PinRepository

    private lateinit var windowManager: WindowManager
    private var composeView: ComposeView? = null
    private val serviceScope = MainScope()

    // State machine
    private val isShieldActiveState = MutableStateFlow(false)
    private val isShowingPinDialogState = MutableStateFlow(false)
    private val authMethodState = MutableStateFlow(com.touchlock.domain.model.AuthMethod.PIN)

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateRegistryController = SavedStateRegistryController.create(this)

    // Core logic components
    private val triggerDetector = UnlockTriggerDetector()

    private fun setShieldActive(active: Boolean) {
        isShieldActiveState.value = active
        updateWindowLayout()
    }

    private fun setShowingPinDialog(showing: Boolean) {
        isShowingPinDialogState.value = showing
        updateWindowLayout()
    }

    private fun updateWindowLayout() {
        composeView?.let { view ->
            val params = view.layoutParams as WindowManager.LayoutParams
            val isShieldActive = isShieldActiveState.value
            val isShowingPinDialog = isShowingPinDialogState.value
            if (isShieldActive || isShowingPinDialog) {
                params.width = WindowManager.LayoutParams.MATCH_PARENT
                params.height = WindowManager.LayoutParams.MATCH_PARENT
                params.flags = params.flags or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                params.flags = params.flags or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN

                // Overlay needs focus to capture hardware keys (Volume Down)
                val needsFocus =
                    isShowingPinDialog ||
                        (isShieldActive &&
                            authMethodState.value ==
                                com.touchlock.domain.model.AuthMethod.VOLUME_DOWN)

                if (needsFocus) {
                    params.flags =
                        params.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()
                } else {
                    params.flags = params.flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                }
            } else {
                // Allow the window to wrap the button + padding to avoid clipping
                params.width = WindowManager.LayoutParams.WRAP_CONTENT
                params.height = WindowManager.LayoutParams.WRAP_CONTENT
                params.flags = params.flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                params.flags = params.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
                params.flags =
                    params.flags and WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS.inv()
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                params.blurBehindRadius =
                    if (isShowingPinDialog && windowManager.isCrossWindowBlurEnabled) {
                        BlurCapability.radiusPx(resources.displayMetrics.density)
                    } else {
                        0
                    }
            }
            windowManager.updateViewLayout(view, params)
        }
    }

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!isRunning) {
            isRunning = true
            startForegroundWithNotification()

            showOverlay()
            observeLanguageChanges()
            observeAuthMethodChanges()
            observeShieldStateChanges()
        }
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        return START_STICKY
    }

    private fun observeShieldStateChanges() {
        serviceScope.launch {
            isShieldActiveState.collect { active ->
                pinRepository.setShieldActive(active)
                updateWindowLayout()
            }
        }
    }

    private fun observeLanguageChanges() {
        serviceScope.launch {
            pinRepository.languageSelectionFlow.collect {
                // Refresh notification with new language
                startForegroundWithNotification()
            }
        }
    }

    private fun observeAuthMethodChanges() {
        serviceScope.launch {
            pinRepository.authMethodFlow.collect { method ->
                authMethodState.value = method
                updateWindowLayout()
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun showOverlay() {
        if (composeView != null) return

        composeView =
            ComposeView(this).apply {
                setViewTreeLifecycleOwner(this@OverlayService)
                setViewTreeSavedStateRegistryOwner(this@OverlayService)

                setContent {
                    val shieldActive by isShieldActiveState.collectAsState()
                    val showingDialog by isShowingPinDialogState.collectAsState()
                    val authMethod by authMethodState.collectAsState()

                    val effectiveAuthMethod = authMethod

                    val overlayView = androidx.compose.ui.platform.LocalView.current
                    LaunchedEffect(shieldActive, showingDialog, effectiveAuthMethod) {
                        if (
                            showingDialog ||
                                (shieldActive &&
                                    effectiveAuthMethod ==
                                        com.touchlock.domain.model.AuthMethod.VOLUME_DOWN)
                        ) {
                            overlayView.requestFocus()
                        }
                    }
                    DisposableEffect(overlayView, effectiveAuthMethod) {
                        overlayView.setOnKeyListener { _, keyCode, event ->
                            val volumeDown =
                                effectiveAuthMethod ==
                                    com.touchlock.domain.model.AuthMethod.VOLUME_DOWN &&
                                    keyCode == android.view.KeyEvent.KEYCODE_VOLUME_DOWN &&
                                    event.action == android.view.KeyEvent.ACTION_DOWN
                            if (
                                volumeDown &&
                                    isShieldActiveState.value &&
                                    !isShowingPinDialogState.value
                            ) {
                                setShowingPinDialog(true)
                                true
                            } else {
                                false
                            }
                        }
                        onDispose { overlayView.setOnKeyListener(null) }
                    }

                    TouchLockTheme {
                        val isSetupVisible by _isSetupVisible.collectAsState()
                        val insets = ViewContextWrapper.getWindowInsets(this@apply)

                        if (!showingDialog) {
                            if (!isSetupVisible || shieldActive) {
                                InvisibleOverlay(
                                    isShieldActive = shieldActive,
                                    topSafeArea = insets.top,
                                    onToggleShield = {
                                        if (shieldActive) {
                                            setShowingPinDialog(true)
                                        } else {
                                            setShieldActive(true)
                                        }
                                    },
                                )
                            }
                        }

                        if (showingDialog) {
                            UnlockDialog(
                                authMethod = effectiveAuthMethod,
                                onUnlockSuccess = {
                                    isShieldActiveState.value = false
                                    isShowingPinDialogState.value = false
                                    updateWindowLayout()
                                },
                                onCancel = {
                                    setShowingPinDialog(false)
                                },
                                onValidatePin = { pin -> validatePinUseCase(pin) },
                            )
                        }
                    }
                }

                var buttonGesture = false
                setOnTouchListener { view, event ->
                    val shieldActive = isShieldActiveState.value
                    val showingDialog = isShowingPinDialogState.value
                    if (!shieldActive || showingDialog) {
                        buttonGesture = false
                        return@setOnTouchListener false
                    }
                    if (event.action == MotionEvent.ACTION_DOWN) {
                        buttonGesture = overlayButtonContains(view, event.x, event.y)
                        if (!buttonGesture && unlockZoneContains(view, event.rawX, event.rawY)) {
                            if (triggerDetector.onZoneTapped(System.currentTimeMillis())) {
                                setShowingPinDialog(true)
                            }
                        }
                    }
                    if (buttonGesture) false else true
                }
            }

        val params =
            WindowManager.LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    PixelFormat.TRANSLUCENT,
                )
                .apply {
                    gravity = Gravity.TOP or Gravity.END
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        layoutInDisplayCutoutMode =
                            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    }
                }

        windowManager.addView(composeView, params)
    }

    private fun startForegroundWithNotification() {
        val channelId = "touch_lock_overlay"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel =
                NotificationChannel(
                    channelId,
                    getString(R.string.notification_channel_name),
                    NotificationManager.IMPORTANCE_LOW,
                )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }

        val pendingIntent =
            PendingIntent.getActivity(
                this,
                0,
                Intent(this, SetupActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE,
            )

        val notification =
            NotificationCompat.Builder(this, channelId)
                .setContentTitle(getString(R.string.kids_mode_active_emoji))
                .setContentText(getString(R.string.touch_disabled))
                .setSmallIcon(R.mipmap.ic_launcher_round)
                .setContentIntent(pendingIntent)
                .setOngoing(true)
                .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(1, notification)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
        isRunning = false
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        composeView?.let {
            if (it.isAttachedToWindow) {
                windowManager.removeView(it)
            }
        }
        composeView = null
    }

    override fun onBind(intent: Intent?): IBinder? = null

    /** Lets the visible control receive the tap while the rest of the shield swallows touches. */
    private fun overlayButtonContains(view: android.view.View, x: Float, y: Float): Boolean {
        if (view.width <= 0) return false
        val density = view.resources.displayMetrics.density
        val margin = Spacing.large.value * density
        val slop = Spacing.xs.value * density
        val topInset = ViewContextWrapper.getWindowInsets(view).top.value * density
        val size = LayoutSize.overlayControl.value * density
        val left = view.width - margin - size - slop
        val right = view.width - margin + slop
        val top = topInset + margin - slop
        val bottom = topInset + margin + size + slop
        return x in left..right && y in top..bottom
    }

    private fun unlockZoneContains(view: android.view.View, rawX: Float, rawY: Float): Boolean {
        val zone = LayoutSize.unlockTriggerZone.value * view.resources.displayMetrics.density
        val screenWidth = view.resources.displayMetrics.widthPixels
        return rawX > screenWidth - zone && rawY < zone
    }

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry

    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry
}
