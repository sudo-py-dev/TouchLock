package com.touchlock.presentation.setup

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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import com.touchlock.BuildConfig
import com.touchlock.domain.model.AuthMethod
import com.touchlock.domain.model.UnlockChange
import com.touchlock.presentation.overlay.OverlayService
import com.touchlock.presentation.overlay.UnlockDialog
import com.touchlock.presentation.recovery.RecoveryActivity
import com.touchlock.presentation.theme.Motion

@Composable
fun SetupScreen(viewModel: SetupViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val unlockSecrets by viewModel.unlockSecrets.collectAsState()
    val changeSession by viewModel.changeSession.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    val currentTheme by viewModel.appTheme.collectAsState()
    val currentLanguage by viewModel.appLanguage.collectAsState()
    var showPinDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showAboutScreen by remember { mutableStateOf(false) }
    var showAccessibilityDisclosure by remember { mutableStateOf(false) }
    val deviceSecure by viewModel.deviceSecure.collectAsState()
    val lockoutUntil by viewModel.lockoutUntil.collectAsState()
    val volumeShortcut by viewModel.volumeShortcut.collectAsState()
    val recoveryAvailable = deviceSecure && lockoutUntil <= System.currentTimeMillis()
    val notificationPermission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            viewModel.onNotificationPermission(granted)
        }

    LaunchedEffect(Unit) {
        viewModel.onOverlayPermissionGranted(Settings.canDrawOverlays(context))
        viewModel.onOverlayActiveStatusChanged(OverlayService.isRunning)
    }

    val pinDialogOpen by rememberUpdatedState(showPinDialog)
    val session by rememberUpdatedState(changeSession)
    var recoveryToken by remember { mutableLongStateOf(0L) }
    var recoveryBusy by remember { mutableStateOf(false) }
    var acceptRecovery by remember { mutableStateOf(true) }
    val disarm = {
        viewModel.disarmShield {
            OverlayService.stop(context)
            viewModel.onOverlayActiveStatusChanged(false)
        }
    }
    val requestRecovery = requestRecovery@{
        if (recoveryBusy) return@requestRecovery
        recoveryBusy = true
        acceptRecovery = false
        recoveryToken = viewModel.beginRecovery()
        acceptRecovery = true
        RecoveryActivity.start(context, recoveryToken)
    }
    LaunchedEffect(Unit) {
        viewModel.recoveryResults.collect { outcome ->
            if (!acceptRecovery || outcome.token != recoveryToken) return@collect
            recoveryBusy = false
            if (!outcome.success) return@collect
            if (session is UnlockChange.Verify) {
                viewModel.onChangeVerified()
            }
            if (pinDialogOpen) {
                showPinDialog = false
                disarm()
            }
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

    val activeMethod = unlockSecrets?.active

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
                unlockSecrets = unlockSecrets,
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
                onEditCode = viewModel::requestReplaceSecret,
                onSelectMethod = viewModel::requestSelect,
                volumeShortcut = volumeShortcut,
                onVolumeShortcut = viewModel::setVolumeShortcut,
                showNotificationPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
                onFixNotifications = {
                    notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                },
                onPrimary = {
                    if (uiState.isOverlayActive) {
                        showPinDialog = true
                    } else {
                        val secrets = unlockSecrets
                        if (secrets == null || !secrets.isUsable()) return@SetupHome
                        viewModel.engageShield {
                            OverlayService.start(context)
                            viewModel.onOverlayActiveStatusChanged(true)
                        }
                    }
                },
            )
        }
    }

    when (val session = changeSession) {
        is UnlockChange.Verify ->
            UnlockDialog(
                authMethod = session.method,
                recoveryAvailable = recoveryAvailable,
                recoveryEnabled = !recoveryBusy,
                onUnlockSuccess = viewModel::onChangeVerified,
                onCancel = viewModel::cancelChange,
                onRecover = requestRecovery,
                onValidatePin = { pin -> viewModel.validatePin(pin) },
            )
        is UnlockChange.Setup ->
            when (session.method) {
                AuthMethod.PIN ->
                    PinSetupDialog(
                        onDismiss = viewModel::cancelChange,
                        onConfirm = viewModel::onSecretChosen,
                    )
                AuthMethod.PATTERN ->
                    PatternSetupDialog(
                        onDismiss = viewModel::cancelChange,
                        onConfirm = viewModel::onSecretChosen,
                    )
                AuthMethod.VOLUME_DOWN -> Unit
            }
        else -> Unit
    }

    if (showPinDialog && activeMethod != null) {
        UnlockDialog(
            authMethod = activeMethod,
            recoveryAvailable = recoveryAvailable,
            recoveryEnabled = !recoveryBusy,
            onUnlockSuccess = {
                showPinDialog = false
                disarm()
            },
            onCancel = { showPinDialog = false },
            onRecover = requestRecovery,
            onValidatePin = { pin -> viewModel.validatePin(pin) },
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
