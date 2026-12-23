package com.touchlock.lock.overlay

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
import com.touchlock.data.DeviceCredentialChecker
import com.touchlock.data.PinRepository
import com.touchlock.lock.touch.ShieldTouchListener
import com.touchlock.lock.touch.applyGestureExclusion
import com.touchlock.model.UnlockMethod
import com.touchlock.model.unlockMethod
import com.touchlock.unlock.phone.PhoneUnlockActivity
import com.touchlock.unlock.phone.PhoneUnlockBroker
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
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
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, OverlayService::class.java)
            context.stopService(intent)
        }

        /** Restores a shrunk shield if the credential screen disappears without a callback. */
        const val PHONE_UNLOCK_TIMEOUT_MS = PhoneUnlockBroker.LIFETIME_MS
    }

    @Inject lateinit var pinRepository: PinRepository

    @Inject lateinit var deviceCredentials: DeviceCredentialChecker

    @Inject lateinit var phoneUnlockBroker: PhoneUnlockBroker

    private lateinit var window: OverlayWindow
    private val serviceScope = MainScope()

    private val state = OverlayState()
    private var phoneUnlockToken = 0L
    private var phoneUnlockTimeout: Job? = null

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
            observeNotificationText()
            observePin()
            observeVolumeShortcut()
            observePhoneUnlock()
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

    private fun observePhoneUnlock() {
        serviceScope.launch {
            phoneUnlockBroker.results.collect { outcome ->
                if (outcome.token != phoneUnlockToken) return@collect
                phoneUnlockTimeout?.cancel()
                state.phoneUnlockBusy.value = false
                if (outcome.success) {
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

    /** Opens the phone's own screen lock, or the PIN screen when the phone has none. */
    private fun requestUnlock() {
        // An unread database counts as "PIN saved", so it can never open the lock by itself.
        val pinSaved = state.pinSaved.value ?: true
        when (unlockMethod(deviceCredentials.isDeviceSecure(), pinSaved)) {
            UnlockMethod.PHONE_LOCK -> beginPhoneUnlock()
            UnlockMethod.PIN -> setShowingPinDialog(true)
            // Removing the phone lock already needed the phone's code. Do not trap its owner.
            UnlockMethod.NONE -> disarmShield()
        }
    }

    private fun beginPhoneUnlock() {
        if (state.phoneUnlockBusy.value) return
        state.phoneUnlockBusy.value = true
        phoneUnlockTimeout?.cancel()
        val token = phoneUnlockBroker.begin()
        phoneUnlockToken = token
        // Start while the overlay is still visible: Android limits starts from the background.
        PhoneUnlockActivity.start(this, token)
        window.shrinkForPhoneUnlock()
        phoneUnlockTimeout = serviceScope.launch {
            delay(PHONE_UNLOCK_TIMEOUT_MS)
            phoneUnlockBroker.publish(token, false)
            window.update()
        }
    }

    private fun observeNotificationText() {
        serviceScope.launch {
            combine(pinRepository.languageSelectionFlow, state.shieldActive, ::Pair).collect {
                startForegroundWithNotification()
            }
        }
    }

    private fun observePin() {
        serviceScope.launch {
            pinRepository.pinSavedFlow.collect { state.pinSaved.value = it }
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
                        onUnlock = ::requestUnlock,
                        onCloseDialog = { setShowingPinDialog(false) },
                        onEngage = ::engageShield,
                        onDisarm = ::disarmShield,
                        onValidatePin = { pin -> pinRepository.validatePin(pin) },
                    )
                }
                addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ ->
                    applyGestureExclusion(v, state.shieldActive.value)
                }
                setOnTouchListener(ShieldTouchListener(resources, state) { requestUnlock() })
            }
        return window.add(view)
    }

    private fun startForegroundWithNotification() {
        val notification = overlayNotification(this, locked = state.shieldActive.value)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(1, notification)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        phoneUnlockTimeout?.cancel()
        if (phoneUnlockToken != 0L && ::phoneUnlockBroker.isInitialized) {
            phoneUnlockBroker.publish(phoneUnlockToken, false)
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
