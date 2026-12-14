package com.touchlock.presentation.setup

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.touchlock.data.repository.PinRepository
import com.touchlock.data.security.DeviceCredentialChecker
import com.touchlock.domain.model.AuthMethod
import com.touchlock.domain.model.PinValidationResult
import com.touchlock.domain.model.UnlockChange
import com.touchlock.domain.model.UnlockRequest
import com.touchlock.domain.model.UnlockSecrets
import com.touchlock.domain.model.advanceUnlockChange
import com.touchlock.domain.model.planUnlockChange
import com.touchlock.domain.usecase.ValidatePinUseCase
import com.touchlock.presentation.recovery.RecoveryBroker
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SetupUiState(
    val isOverlayPermissionGranted: Boolean = false,
    val isAccessibilityEnabled: Boolean = false,
    val isOverlayActive: Boolean = false,
    val notificationsGranted: Boolean = true,
)

@HiltViewModel
class SetupViewModel
@Inject
constructor(
    private val pinRepository: PinRepository,
    private val validatePinUseCase: ValidatePinUseCase,
    private val deviceCredentials: DeviceCredentialChecker,
    private val recoveryBroker: RecoveryBroker,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SetupUiState())
    val uiState = _uiState.asStateFlow()

    /** Null until the database has emitted. Callers must not guess a method before that. */
    val unlockSecrets: kotlinx.coroutines.flow.StateFlow<UnlockSecrets?> =
        pinRepository.unlockSecretsFlow
            .map { it.repaired() }
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _changeSession = MutableStateFlow<UnlockChange>(UnlockChange.Idle)
    val changeSession = _changeSession.asStateFlow()

    val recoveryResults = recoveryBroker.results

    fun beginRecovery(): Long = recoveryBroker.begin()

    val lockoutUntil =
        pinRepository.lockoutUntilFlow.stateIn(viewModelScope, SharingStarted.Eagerly, 0L)

    val volumeShortcut =
        pinRepository.volumeShortcutFlow.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val _deviceSecure = MutableStateFlow(false)
    val deviceSecure = _deviceSecure.asStateFlow()

    private var savingSecret = false
    private var committing = false

    init {
        viewModelScope.launch { pinRepository.repairIfUnusable() }
    }

    val appTheme =
        pinRepository.themeSelectionFlow.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = com.touchlock.domain.model.AppTheme.SYSTEM,
        )

    val appLanguage =
        pinRepository.languageSelectionFlow.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = com.touchlock.domain.model.AppLanguage.SYSTEM,
        )

    fun onOverlayPermissionGranted(granted: Boolean) {
        _uiState.value = _uiState.value.copy(isOverlayPermissionGranted = granted)
    }

    fun onOverlayActiveStatusChanged(active: Boolean) {
        _uiState.value = _uiState.value.copy(isOverlayActive = active)
    }

    fun refreshPermissions() {
        _deviceSecure.value = deviceCredentials.isDeviceSecure()
        _uiState.value =
            _uiState.value.copy(
                isOverlayPermissionGranted = android.provider.Settings.canDrawOverlays(context),
                isAccessibilityEnabled = isAccessibilityServiceEnabled(context),
                notificationsGranted = notificationsGranted(context),
            )
    }

    fun onNotificationPermission(granted: Boolean) {
        _uiState.value = _uiState.value.copy(notificationsGranted = granted)
    }

    /** Writes the lock flag before the caller starts the overlay, and only when a secret exists. */
    fun engageShield(onReady: () -> Unit) {
        viewModelScope.launch {
            if (!pinRepository.engagePersistedShield()) return@launch
            onReady()
        }
    }

    fun disarmShield(onReady: () -> Unit) {
        viewModelScope.launch {
            pinRepository.setShieldPersisted(false)
            onReady()
        }
    }

    fun setVolumeShortcut(enabled: Boolean) {
        viewModelScope.launch { pinRepository.setVolumeShortcut(enabled) }
    }

    private fun isAccessibilityServiceEnabled(context: android.content.Context): Boolean {
        val expectedComponentName =
            android.content.ComponentName(
                context,
                com.touchlock.service.TouchLockAccessibilityService::class.java,
            )
        val enabledServices =
            android.provider.Settings.Secure.getString(
                context.contentResolver,
                android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            )
        return enabledServices?.contains(expectedComponentName.flattenToString()) == true
    }

    private fun notificationsGranted(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    }

    fun requestSelect(method: AuthMethod) {
        if (_changeSession.value != UnlockChange.Idle || savingSecret || committing) return
        val secrets = unlockSecrets.value ?: return
        apply(planUnlockChange(secrets, UnlockRequest.Select(method)))
    }

    fun requestReplaceSecret() {
        if (_changeSession.value != UnlockChange.Idle || savingSecret || committing) return
        val secrets = unlockSecrets.value ?: return
        apply(planUnlockChange(secrets, UnlockRequest.ReplaceSecret))
    }

    fun onChangeVerified() {
        if (savingSecret) return
        apply(advanceUnlockChange(_changeSession.value))
    }

    fun onSecretChosen(secret: String) {
        val setup = _changeSession.value as? UnlockChange.Setup ?: return
        if (savingSecret) return
        savingSecret = true
        viewModelScope.launch {
            try {
                pinRepository.saveSecret(setup.method, secret, setup.activate)
                _changeSession.value = UnlockChange.Idle
            } finally {
                savingSecret = false
            }
        }
    }

    fun cancelChange() {
        if (savingSecret) return
        _changeSession.value = UnlockChange.Idle
    }

    private fun apply(change: UnlockChange) {
        when (change) {
            UnlockChange.Idle -> _changeSession.value = UnlockChange.Idle
            is UnlockChange.Commit -> {
                if (committing) return
                committing = true
                _changeSession.value = UnlockChange.Idle
                viewModelScope.launch {
                    try {
                        pinRepository.activate(change.method)
                    } finally {
                        committing = false
                    }
                }
            }
            else -> _changeSession.value = change
        }
    }

    fun toggleTheme() {
        viewModelScope.launch {
            val current = appTheme.value
            val next =
                when (current) {
                    com.touchlock.domain.model.AppTheme.SYSTEM ->
                        com.touchlock.domain.model.AppTheme.LIGHT
                    com.touchlock.domain.model.AppTheme.LIGHT ->
                        com.touchlock.domain.model.AppTheme.DARK
                    com.touchlock.domain.model.AppTheme.DARK ->
                        com.touchlock.domain.model.AppTheme.SYSTEM
                }
            pinRepository.setThemeSelection(next)
        }
    }

    fun setLanguage(language: com.touchlock.domain.model.AppLanguage) {
        viewModelScope.launch {
            pinRepository.setLanguageSelection(language)
            val langTag =
                when (language) {
                    com.touchlock.domain.model.AppLanguage.SYSTEM -> ""
                    com.touchlock.domain.model.AppLanguage.EN -> "en"
                    com.touchlock.domain.model.AppLanguage.HE ->
                        "iw" // Standard Android tag for Hebrew
                    com.touchlock.domain.model.AppLanguage.RU -> "ru"
                    com.touchlock.domain.model.AppLanguage.HI -> "hi"
                }
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(langTag))
        }
    }

    suspend fun validatePin(pin: String): PinValidationResult {
        return validatePinUseCase(pin)
    }
}
