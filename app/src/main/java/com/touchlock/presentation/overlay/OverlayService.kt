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
import android.graphics.Rect
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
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
import com.touchlock.data.security.DeviceCredentialChecker
import com.touchlock.domain.model.AuthMethod
import com.touchlock.domain.model.UnlockSecrets
import com.touchlock.domain.usecase.ValidatePinUseCase
import com.touchlock.presentation.recovery.RecoveryActivity
import com.touchlock.presentation.recovery.RecoveryBroker
import com.touchlock.presentation.setup.SetupActivity
import com.touchlock.presentation.theme.BlurCapability
import com.touchlock.presentation.theme.LayoutSize
import com.touchlock.presentation.theme.Spacing
import com.touchlock.presentation.theme.TouchLockTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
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

        /** Restores a shrunk shield if the credential screen disappears without a callback. */
        const val RECOVERY_TIMEOUT_MS = RecoveryBroker.LIFETIME_MS
    }

    @Inject lateinit var validatePinUseCase: ValidatePinUseCase

    @Inject lateinit var pinRepository: com.touchlock.data.repository.PinRepository

    @Inject lateinit var deviceCredentials: DeviceCredentialChecker

    @Inject lateinit var recoveryBroker: RecoveryBroker

    private lateinit var windowManager: WindowManager
    private var composeView: ComposeView? = null
    private val serviceScope = MainScope()

    // State machine
    private val isShieldActiveState = MutableStateFlow(false)
    private val isShowingPinDialogState = MutableStateFlow(false)
    private val authMethodState = MutableStateFlow(AuthMethod.PIN)
    private val unlockSecretsState =
        MutableStateFlow(UnlockSecrets(AuthMethod.PIN, pinSaved = false, patternSaved = false))
    private val volumeShortcutState = MutableStateFlow(false)
    private var recoveryToken = 0L
    private var recoveryTimeout: Job? = null
    private var suppressRecoveryResults = false
    private val recoveryBusy = MutableStateFlow(false)
    private val databaseUnreadable = MutableStateFlow(false)

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateRegistryController = SavedStateRegistryController.create(this)

    // Counts completed taps. Downs that start in a gesture band are ignored.
    private val secretTaps by lazy {
        SecretTapTracker(slopPx = LayoutSize.unlockTapSlop.value * resources.displayMetrics.density)
    }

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

                params.alpha = 1f
                // Focus only while the code screen is up, or when volume is an opted-in opener.
                val needsFocus = isShowingPinDialog || (isShieldActive && volumeShortcutState.value)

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
            view.post { applyGestureExclusion(view) }
        }
    }

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForegroundWithNotification()
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (!isRunning) {
            isShieldActiveState.value = true
            isRunning = true
            if (!showOverlay()) {
                isRunning = false
                isShieldActiveState.value = false
                stopSelf()
                return START_NOT_STICKY
            }
            observeLanguageChanges()
            observeAuthMethodChanges()
            observeVolumeShortcut()
            observeRecovery()
            serviceScope.launch { pinRepository.repairIfUnusable() }
            serviceScope.launch { applyPersistedShield() }
        }
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        return START_STICKY
    }

    private fun observeVolumeShortcut() {
        serviceScope.launch {
            pinRepository.volumeShortcutFlow.collect { enabled ->
                volumeShortcutState.value = enabled
                updateWindowLayout()
            }
        }
    }

    private fun observeRecovery() {
        serviceScope.launch {
            recoveryBroker.results.collect { outcome ->
                if (suppressRecoveryResults || outcome.token != recoveryToken) return@collect
                recoveryTimeout?.cancel()
                recoveryBusy.value = false
                if (outcome.success && isShowingPinDialogState.value) {
                    disarmShield()
                } else {
                    updateWindowLayout()
                }
            }
        }
    }

    private fun engageShield() {
        serviceScope.launch {
            if (!pinRepository.engagePersistedShield()) return@launch
            isShieldActiveState.value = true
            updateWindowLayout()
        }
    }

    private suspend fun applyPersistedShield() {
        val read =
            try {
                shieldBeforeFirstFrame { pinRepository.restoreShield() }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                ShieldRead.UNREADABLE
            }
        databaseUnreadable.value = read == ShieldRead.UNREADABLE
        if (read == ShieldRead.UNREADABLE) pinRepository.holdShieldInMemory()
        isShieldActiveState.value = read != ShieldRead.OFF
        updateWindowLayout()
    }

    private fun disarmShield() {
        serviceScope.launch {
            val persisted = runCatching { pinRepository.setShieldPersisted(false) }.isSuccess
            if (!persisted) pinRepository.clearShieldMemory()
            if (persisted || databaseUnreadable.value) {
                databaseUnreadable.value = false
                isShieldActiveState.value = false
                isShowingPinDialogState.value = false
                updateWindowLayout()
            }
        }
    }

    private fun beginRecovery() {
        if (recoveryBusy.value) return
        recoveryBusy.value = true
        recoveryTimeout?.cancel()
        suppressRecoveryResults = true
        val token = recoveryBroker.begin()
        recoveryToken = token
        suppressRecoveryResults = false
        composeView?.let { view ->
            val params = view.layoutParams as WindowManager.LayoutParams
            params.alpha = 0f
            params.width = 1
            params.height = 1
            params.flags = params.flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
            runCatching { windowManager.updateViewLayout(view, params) }
        }
        RecoveryActivity.start(this, token)
        recoveryTimeout = serviceScope.launch {
            delay(RECOVERY_TIMEOUT_MS)
            recoveryBroker.publish(token, false)
            updateWindowLayout()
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
            pinRepository.unlockSecretsFlow.collect { secrets ->
                unlockSecretsState.value = secrets
                authMethodState.value = secrets.active
                updateWindowLayout()
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun showOverlay(): Boolean {
        if (composeView != null) return true

        composeView =
            ComposeView(this).apply {
                setViewTreeLifecycleOwner(this@OverlayService)
                setViewTreeSavedStateRegistryOwner(this@OverlayService)

                setContent {
                    val shieldActive by isShieldActiveState.collectAsState()
                    val showingDialog by isShowingPinDialogState.collectAsState()
                    val authMethod by authMethodState.collectAsState()

                    val effectiveAuthMethod = authMethod

                    val shortcut by volumeShortcutState.collectAsState()
                    val lockoutUntil by pinRepository.lockoutUntilFlow.collectAsState(initial = 0L)
                    val unreadable by databaseUnreadable.collectAsState()
                    val recoveryInProgress by recoveryBusy.collectAsState()
                    val recoveryAvailable =
                        deviceCredentials.isDeviceSecure() &&
                            (unreadable || lockoutUntil <= System.currentTimeMillis())
                    val overlayView = androidx.compose.ui.platform.LocalView.current
                    LaunchedEffect(shieldActive, showingDialog, shortcut) {
                        if (showingDialog || (shieldActive && shortcut)) {
                            overlayView.requestFocus()
                        }
                    }
                    DisposableEffect(overlayView, shortcut) {
                        overlayView.setOnKeyListener { _, keyCode, event ->
                            val volumeDown =
                                shortcut &&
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

                        if (!showingDialog) {
                            if (!isSetupVisible || shieldActive) {
                                InvisibleOverlay(
                                    isShieldActive = shieldActive,
                                    onToggleShield = {
                                        if (shieldActive) {
                                            setShowingPinDialog(true)
                                        } else if (unlockSecretsState.value.isUsable()) {
                                            engageShield()
                                        }
                                    },
                                )
                            }
                        }

                        if (showingDialog) {
                            UnlockDialog(
                                authMethod =
                                    if (effectiveAuthMethod == AuthMethod.VOLUME_DOWN) {
                                        AuthMethod.PIN
                                    } else {
                                        effectiveAuthMethod
                                    },
                                recoveryAvailable = recoveryAvailable,
                                recoveryEnabled = !recoveryInProgress,
                                onUnlockSuccess = { disarmShield() },
                                onCancel = { setShowingPinDialog(false) },
                                onRecover = { beginRecovery() },
                                onValidatePin = { pin -> validatePinUseCase(pin) },
                            )
                        }
                    }
                }

                var buttonGesture = false
                addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ -> applyGestureExclusion(v) }
                setOnTouchListener { view, event ->
                    val shieldActive = isShieldActiveState.value
                    val showingDialog = isShowingPinDialogState.value
                    if (!shieldActive || showingDialog) {
                        buttonGesture = false
                        secretTaps.onCancel()
                        return@setOnTouchListener false
                    }
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            buttonGesture = overlayButtonContains(view, event.x, event.y)
                            if (!buttonGesture) {
                                val screen = readScreenObstacles(view)
                                val zone = placeZone(view, screen)
                                secretTaps.onDown(
                                    event.rawX,
                                    event.rawY,
                                    inZone = zone.bounds.contains(event.rawX, event.rawY),
                                    onGestureEdge =
                                        startsOnGestureEdge(event.rawX, event.rawY, screen),
                                )
                            }
                        }
                        MotionEvent.ACTION_MOVE -> {
                            if (!buttonGesture) secretTaps.onMove(event.rawX, event.rawY)
                        }
                        MotionEvent.ACTION_UP -> {
                            if (
                                !buttonGesture &&
                                    secretTaps.onUp(event.rawX, event.rawY, event.eventTime)
                            ) {
                                setShowingPinDialog(true)
                            }
                            buttonGesture = false
                        }
                        MotionEvent.ACTION_CANCEL -> {
                            secretTaps.onCancel()
                            buttonGesture = false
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

        return try {
            windowManager.addView(composeView, params)
            true
        } catch (error: SecurityException) {
            composeView = null
            false
        } catch (error: WindowManager.BadTokenException) {
            composeView = null
            false
        } catch (error: IllegalStateException) {
            composeView = null
            false
        }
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
        recoveryTimeout?.cancel()
        if (recoveryToken != 0L && ::recoveryBroker.isInitialized) {
            recoveryBroker.publish(recoveryToken, false)
        }
        if (::pinRepository.isInitialized) {
            pinRepository.clearShieldMemory()
        }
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
    private fun overlayButtonContains(view: View, x: Float, y: Float): Boolean {
        if (view.width <= 0) return false
        val density = view.resources.displayMetrics.density
        val margin = (Spacing.large.value * density).toInt()
        val (topPad, endPad) = overlayButtonPaddingPx(readScreenObstacles(view), margin)
        val slop = Spacing.xs.value * density
        val size = LayoutSize.overlayControl.value * density
        val left = view.width - endPad - size - slop
        val right = view.width - endPad + slop
        val top = topPad - slop
        val bottom = topPad + size + slop
        return x in left..right && y in top..bottom
    }

    private fun placeZone(view: View, screen: ScreenObstacles): UnlockZonePlacement {
        val density = view.resources.displayMetrics.density
        return placeUnlockZone(
            screen = screen,
            preferredSizePx = (LayoutSize.unlockTriggerZone.value * density).toInt(),
            minSizePx = (LayoutSize.unlockTriggerMin.value * density).toInt(),
            exclusionCapPx = (LayoutSize.gestureExclusionCap.value * density).toInt(),
            rtl = view.layoutDirection == View.LAYOUT_DIRECTION_RTL,
        )
    }

    /**
     * Best-effort exclusion for the secret zone. The system ignores exclusions outside the gesture
     * band and refuses more than 200dp of vertical exclusion per edge, so the zone is also placed
     * inward of the reported insets.
     */
    private fun applyGestureExclusion(view: View) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        if (!isShieldActiveState.value || view.width <= 0) {
            view.systemGestureExclusionRects = emptyList()
            return
        }
        val exclusion = placeZone(view, readScreenObstacles(view)).exclusion
        if (exclusion == null) {
            view.systemGestureExclusionRects = emptyList()
            return
        }
        val origin = IntArray(2)
        view.getLocationOnScreen(origin)
        val local =
            Rect(
                (exclusion.left - origin[0]).coerceIn(0, view.width),
                (exclusion.top - origin[1]).coerceIn(0, view.height),
                (exclusion.right - origin[0]).coerceIn(0, view.width),
                (exclusion.bottom - origin[1]).coerceIn(0, view.height),
            )
        view.systemGestureExclusionRects =
            if (local.width() > 0 && local.height() > 0) listOf(local) else emptyList()
    }

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry

    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry
}
