package com.touchlock.setup

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import com.touchlock.BuildConfig
import com.touchlock.lock.overlay.OverlayService
import com.touchlock.model.UnlockMethod
import com.touchlock.ui.theme.Motion
import com.touchlock.unlock.phone.PhoneUnlockActivity
import com.touchlock.unlock.pin.PinSetupDialog
import com.touchlock.unlock.pin.PinUnlockDialog

@Composable
fun SetupScreen(viewModel: SetupViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val unlockMethod by viewModel.unlockMethod.collectAsState()
    val pinStep by viewModel.pinStep.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    val currentTheme by viewModel.appTheme.collectAsState()
    val currentLanguage by viewModel.appLanguage.collectAsState()
    var showPinDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showAboutScreen by remember { mutableStateOf(false) }
    var showAccessibilityDisclosure by remember { mutableStateOf(false) }
    val volumeShortcut by viewModel.volumeShortcut.collectAsState()
    val notificationPermission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            viewModel.onNotificationPermission(granted)
        }

    LaunchedEffect(Unit) {
        viewModel.onOverlayPermissionGranted(Settings.canDrawOverlays(context))
        viewModel.onOverlayActiveStatusChanged(OverlayService.isRunning)
    }

    var phoneUnlockToken by remember { mutableLongStateOf(0L) }
    val disarm = {
        viewModel.disarmShield {
            OverlayService.stop(context)
            viewModel.onOverlayActiveStatusChanged(false)
        }
    }
    val deactivate = {
        when (unlockMethod) {
            UnlockMethod.PHONE_LOCK -> {
                phoneUnlockToken = viewModel.beginPhoneUnlock()
                PhoneUnlockActivity.start(context, phoneUnlockToken)
            }
            UnlockMethod.PIN -> showPinDialog = true
            UnlockMethod.NONE -> disarm()
            null -> Unit
        }
    }
    LaunchedEffect(Unit) {
        viewModel.phoneUnlockResults.collect { outcome ->
            if (outcome.token == phoneUnlockToken && outcome.success) disarm()
        }
    }

    BackHandler(enabled = showAccessibilityDisclosure) { showAccessibilityDisclosure = false }
    if (showAccessibilityDisclosure) {
        AccessibilityDisclosureScreen(
            onContinue = {
                showAccessibilityDisclosure = false
                context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            },
            onDismiss = { showAccessibilityDisclosure = false },
        )
        return
    }

    BackHandler(enabled = showAboutScreen) { showAboutScreen = false }

    AnimatedContent(
        targetState = showAboutScreen,
        transitionSpec = {
            val direction = if (targetState) Motion.slideDivisor else -Motion.slideDivisor
            (fadeIn(Motion.gentle()) +
                slideInHorizontally(Motion.gentle()) { full -> full / direction }) togetherWith
                (fadeOut(Motion.exit()) +
                    slideOutHorizontally(Motion.exit()) { full -> -full / direction })
        },
        label = "setup-page",
    ) { about ->
        if (about) {
            AboutScreen(
                versionName = BuildConfig.VERSION_NAME,
                onBack = { showAboutScreen = false },
            )
        } else {
            SetupHome(
                uiState = uiState,
                unlockMethod = unlockMethod,
                currentTheme = currentTheme,
                onLanguage = { showLanguageDialog = true },
                onToggleTheme = viewModel::toggleTheme,
                onAbout = { showAboutScreen = true },
                onFixOverlay = {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:${context.packageName}"),
                        )
                    )
                },
                onFixAccessibility = { showAccessibilityDisclosure = true },
                onEditPin = viewModel::editPin,
                volumeShortcut = volumeShortcut,
                onVolumeShortcut = viewModel::setVolumeShortcut,
                showNotificationPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
                onFixNotifications = {
                    notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                },
                onPrimary = {
                    if (uiState.isOverlayActive) {
                        deactivate()
                    } else {
                        viewModel.engageShield {
                            OverlayService.start(context)
                            viewModel.onOverlayActiveStatusChanged(true)
                        }
                    }
                },
            )
        }
    }

    when (pinStep) {
        PinStep.VERIFY ->
            PinUnlockDialog(
                onUnlockSuccess = viewModel::onPinVerified,
                onCancel = viewModel::closePin,
                onValidatePin = viewModel::validatePin,
            )
        PinStep.SET ->
            PinSetupDialog(onDismiss = viewModel::closePin, onConfirm = viewModel::savePin)
        PinStep.CLOSED -> Unit
    }

    if (showPinDialog) {
        PinUnlockDialog(
            onUnlockSuccess = {
                showPinDialog = false
                disarm()
            },
            onCancel = { showPinDialog = false },
            onValidatePin = viewModel::validatePin,
        )
    }

    if (showLanguageDialog) {
        LanguageSelectorDialog(
            onDismiss = { showLanguageDialog = false },
            onLanguageSelected = { language ->
                viewModel.setLanguage(language)
                showLanguageDialog = false
            },
            currentLanguage = currentLanguage,
        )
    }
}
