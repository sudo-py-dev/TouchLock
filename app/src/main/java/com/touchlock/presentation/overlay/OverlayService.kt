package com.touchlock.presentation.overlay

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.WindowManager
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.touchlock.data.repository.PinRepository
import com.touchlock.data.security.DeviceCredentialChecker
import com.touchlock.domain.usecase.ValidatePinUseCase
import com.touchlock.presentation.recovery.RecoveryActivity
import com.touchlock.presentation.recovery.RecoveryBroker
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

@AndroidEntryPoint
class OverlayService : Service(), LifecycleOwner, SavedStateRegistryOwner {

    companion object {
        var isRunning = false
            private set

        private val isSetupVisible = MutableStateFlow(false)

        fun setSetupVisible(visible: Boolean) {
            isSetupVisible.value = visible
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

    @Inject lateinit var pinRepository: PinRepository

    @Inject lateinit var deviceCredentials: DeviceCredentialChecker

    @Inject lateinit var recoveryBroker: RecoveryBroker

    private lateinit var window: OverlayWindow
    private val serviceScope = MainScope()

    private val state = OverlayState()
    private var recoveryToken = 0L
    private var recoveryTimeout: Job? = null
    private var suppressRecoveryResults = false

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateRegistryController = SavedStateRegistryController.create(this)

    private fun setShowingPinDialog(showing: Boolean) {
        state.dialogOpen.value = showing
        window.update()
    }

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        window = OverlayWindow(getSystemService(WINDOW_SERVICE) as WindowManager, state)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForegroundWithNotification()
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (!isRunning) {
            state.shieldActive.value = true
            isRunning = true
            if (!showOverlay()) {
                isRunning = false
                state.shieldActive.value = false
                stopSelf()
                return START_NOT_STICKY
            }
            observeLanguageChanges()
            observeUnlockSecrets()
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
                state.volumeShortcut.value = enabled
                window.update()
            }
        }
    }

    private fun observeRecovery() {
        serviceScope.launch {
            recoveryBroker.results.collect { outcome ->
                if (suppressRecoveryResults || outcome.token != recoveryToken) return@collect
                recoveryTimeout?.cancel()
                state.recoveryBusy.value = false
                if (outcome.success && state.dialogOpen.value) {
                    disarmShield()
                } else {
                    window.update()
                }
            }
        }
    }

    private fun engageShield() {
        serviceScope.launch {
            if (!pinRepository.engagePersistedShield()) return@launch
            state.shieldActive.value = true
            window.update()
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
        state.databaseUnreadable.value = read == ShieldRead.UNREADABLE
        if (read == ShieldRead.UNREADABLE) pinRepository.holdShieldInMemory()
        state.shieldActive.value = read != ShieldRead.OFF
        window.update()
    }

    private fun disarmShield() {
        serviceScope.launch {
            val persisted = runCatching { pinRepository.setShieldPersisted(false) }.isSuccess
            if (!persisted) pinRepository.clearShieldMemory()
            if (persisted || state.databaseUnreadable.value) {
                state.databaseUnreadable.value = false
                state.shieldActive.value = false
                state.dialogOpen.value = false
                window.update()
            }
        }
    }

    private fun beginRecovery() {
        if (state.recoveryBusy.value) return
        state.recoveryBusy.value = true
        recoveryTimeout?.cancel()
        suppressRecoveryResults = true
        val token = recoveryBroker.begin()
        recoveryToken = token
        suppressRecoveryResults = false
        window.shrinkForRecovery()
        RecoveryActivity.start(this, token)
        recoveryTimeout = serviceScope.launch {
            delay(RECOVERY_TIMEOUT_MS)
            recoveryBroker.publish(token, false)
            window.update()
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

    private fun observeUnlockSecrets() {
        serviceScope.launch {
            pinRepository.unlockSecretsFlow.collect { secrets ->
                state.unlockSecrets.value = secrets
                window.update()
            }
        }
    }

    private fun showOverlay(): Boolean {
        if (window.isAdded) return true
        val view =
            ComposeView(this).apply {
                setViewTreeLifecycleOwner(this@OverlayService)
                setViewTreeSavedStateRegistryOwner(this@OverlayService)
                setContent {
                    OverlayContent(
                        state = state,
                        setupVisible = isSetupVisible,
                        lockoutUntil = pinRepository.lockoutUntilFlow,
                        isDeviceSecure = deviceCredentials::isDeviceSecure,
                        onOpenDialog = { setShowingPinDialog(true) },
                        onCloseDialog = { setShowingPinDialog(false) },
                        onEngage = ::engageShield,
                        onDisarm = ::disarmShield,
                        onRecover = ::beginRecovery,
                        onValidatePin = { pin -> validatePinUseCase(pin) },
                    )
                }
                addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ ->
                    applyGestureExclusion(v, state.shieldActive.value)
                }
                setOnTouchListener(
                    ShieldTouchListener(resources, state) { setShowingPinDialog(true) }
                )
            }
        return window.add(view)
    }

    private fun startForegroundWithNotification() {
        val notification = overlayNotification(this)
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
        if (::window.isInitialized) window.remove()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry

    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry
}
