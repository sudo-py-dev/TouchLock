package com.touchlock.presentation.setup

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.touchlock.data.repository.PinRepository
import com.touchlock.domain.model.AuthMethod
import com.touchlock.domain.model.PinValidationResult
import com.touchlock.domain.usecase.ValidatePinUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SetupUiState(
    val isOverlayPermissionGranted: Boolean = false,
    val isAccessibilityEnabled: Boolean = false,
    val isOverlayActive: Boolean = false,
)

@HiltViewModel
class SetupViewModel
@Inject
constructor(
    private val pinRepository: PinRepository,
    private val validatePinUseCase: ValidatePinUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SetupUiState())
    val uiState = _uiState.asStateFlow()

    val isPinSet =
        pinRepository.isPinSetFlow.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false,
        )

    val authMethod =
        pinRepository.authMethodFlow.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AuthMethod.PIN,
        )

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
        _uiState.value =
            _uiState.value.copy(
                isOverlayPermissionGranted =
                    android.provider.Settings.canDrawOverlays(com.touchlock.TouchLockApp.instance),
                isAccessibilityEnabled =
                    isAccessibilityServiceEnabled(com.touchlock.TouchLockApp.instance),
            )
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

    fun setPin(pin: String) {
        viewModelScope.launch {
            pinRepository.setPin(pin)
        }
    }

    fun setAuthMethod(method: AuthMethod) {
        viewModelScope.launch {
            pinRepository.setAuthMethod(method)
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
