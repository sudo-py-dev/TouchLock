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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.hilt.navigation.compose.hiltViewModel
import com.touchlock.BuildConfig
import com.touchlock.R
import com.touchlock.domain.model.AppLanguage
import com.touchlock.domain.model.AppTheme
import com.touchlock.domain.model.AuthMethod
import com.touchlock.domain.model.UnlockChange
import com.touchlock.presentation.components.ButtonTone
import com.touchlock.presentation.components.DialogActions
import com.touchlock.presentation.components.FadeRise
import com.touchlock.presentation.components.GlassBottomBar
import com.touchlock.presentation.components.GlassCard
import com.touchlock.presentation.components.GlassDialog
import com.touchlock.presentation.components.GlassIconButton
import com.touchlock.presentation.components.GlassScaffold
import com.touchlock.presentation.components.GlassTone
import com.touchlock.presentation.components.SectionHeader
import com.touchlock.presentation.components.SelectionRow
import com.touchlock.presentation.components.TouchButton
import com.touchlock.presentation.components.TouchTextButton
import com.touchlock.presentation.components.glassMaterial
import com.touchlock.presentation.icons.TouchLockIcons
import com.touchlock.presentation.overlay.OverlayService
import com.touchlock.presentation.overlay.UnlockDialog
import com.touchlock.presentation.recovery.RecoveryActivity
import com.touchlock.presentation.theme.IconSize
import com.touchlock.presentation.theme.LayoutFraction
import com.touchlock.presentation.theme.LocalTextColors
import com.touchlock.presentation.theme.Motion
import com.touchlock.presentation.theme.Spacing
import com.touchlock.presentation.theme.TouchLockShape
import com.touchlock.presentation.theme.confirm
import com.touchlock.presentation.theme.settingsWidth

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
                viewModel.disarmShield {
                    OverlayService.stop(context)
                    viewModel.onOverlayActiveStatusChanged(false)
                }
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
        is com.touchlock.domain.model.UnlockChange.Setup ->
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
                viewModel.disarmShield {
                    OverlayService.stop(context)
                    viewModel.onOverlayActiveStatusChanged(false)
                }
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

@Composable
internal fun SetupHome(
    uiState: SetupUiState,
    unlockSecrets: com.touchlock.domain.model.UnlockSecrets?,
    currentTheme: AppTheme,
    onLanguage: () -> Unit,
    onToggleTheme: () -> Unit,
    onAbout: () -> Unit,
    onFixOverlay: () -> Unit,
    onFixAccessibility: () -> Unit,
    onEditCode: () -> Unit,
    onSelectMethod: (AuthMethod) -> Unit,
    volumeShortcut: Boolean = false,
    onVolumeShortcut: (Boolean) -> Unit = {},
    showNotificationPermission: Boolean = false,
    onFixNotifications: () -> Unit = {},
    onPrimary: () -> Unit,
) {
    val activeMethod = unlockSecrets?.active
    val secretReady = unlockSecrets?.isUsable() == true
    val canActivate = uiState.isOverlayActive || (uiState.isOverlayPermissionGranted && secretReady)
    val needsSecret = unlockSecrets != null && !secretReady && !uiState.isOverlayActive
    val themeIcon =
        when (currentTheme) {
            AppTheme.SYSTEM -> TouchLockIcons.SettingsBrightness
            AppTheme.LIGHT -> TouchLockIcons.LightMode
            AppTheme.DARK -> TouchLockIcons.DarkMode
        }
    GlassScaffold(
        title = stringResource(R.string.app_name),
        actions = {
            GlassIconButton(
                icon = TouchLockIcons.Language,
                contentDescription = stringResource(R.string.change_language),
                onClick = onLanguage,
            )
            GlassIconButton(
                icon = themeIcon,
                contentDescription = stringResource(R.string.toggle_theme),
                onClick = onToggleTheme,
            )
            GlassIconButton(
                icon = Icons.Default.Info,
                contentDescription = stringResource(R.string.about_title),
                onClick = onAbout,
            )
        },
        bottomBar = {
            GlassBottomBar {
                Column(
                    Modifier.settingsWidth().padding(Spacing.screen),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.small),
                ) {
                    if (needsSecret) {
                        Text(
                            stringResource(R.string.lock_needs_secret),
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalTextColors.current.secondary,
                            textAlign = TextAlign.Center,
                        )
                        TouchTextButton(
                            text = stringResource(R.string.setup_code),
                            onClick = onEditCode,
                            accent = true,
                        )
                    }
                    TouchButton(
                        text =
                            stringResource(
                                if (uiState.isOverlayActive) R.string.deactivate_shield
                                else R.string.lock_my_phone
                            ),
                        icon =
                            if (uiState.isOverlayActive) TouchLockIcons.LockOpen
                            else Icons.Default.Lock,
                        onClick = onPrimary,
                        enabled = canActivate,
                        prominent = true,
                        tone =
                            if (uiState.isOverlayActive) ButtonTone.Destructive
                            else ButtonTone.Primary,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
    ) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SetupContentColumn {
                FadeRise(index = 0, modifier = Modifier.fillMaxWidth()) {
                    PermissionStatusCard(
                        title = stringResource(R.string.system_status),
                        ready = uiState.isOverlayPermissionGranted,
                        status =
                            stringResource(
                                if (uiState.isOverlayPermissionGranted) R.string.protection_ready
                                else R.string.permission_required
                            ),
                        icon =
                            if (uiState.isOverlayPermissionGranted) TouchLockIcons.Shield
                            else TouchLockIcons.GppMaybe,
                        onFix = onFixOverlay,
                    )
                }
                FadeRise(index = 1, modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.large)) {
                        if (showNotificationPermission) {
                            PermissionStatusCard(
                                title = stringResource(R.string.notification_permission),
                                ready = uiState.notificationsGranted,
                                status =
                                    stringResource(
                                        if (uiState.notificationsGranted) R.string.protection_ready
                                        else R.string.notification_permission_needed
                                    ),
                                icon = Icons.Default.Info,
                                onFix = onFixNotifications,
                            )
                        }
                        PermissionStatusCard(
                            title = stringResource(R.string.accessibility_permission),
                            ready = uiState.isAccessibilityEnabled,
                            status =
                                stringResource(
                                    if (uiState.isAccessibilityEnabled) R.string.protection_ready
                                    else R.string.accessibility_not_enabled
                                ),
                            icon = TouchLockIcons.AccessibilityNew,
                            onFix = onFixAccessibility,
                        )
                    }
                }
                FadeRise(index = 2, modifier = Modifier.fillMaxWidth()) {
                    SectionHeader(stringResource(R.string.unlock_method))
                }
                FadeRise(index = 3, modifier = Modifier.fillMaxWidth()) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                stringResource(R.string.preferred_method),
                                modifier = Modifier.weight(LayoutFraction.fill),
                                style = MaterialTheme.typography.labelLarge,
                                color = LocalTextColors.current.primary,
                            )
                            AnimatedVisibility(
                                visible =
                                    activeMethod == AuthMethod.PIN ||
                                        activeMethod == AuthMethod.PATTERN,
                                enter = fadeIn(Motion.quick()),
                                exit = fadeOut(Motion.quick()),
                            ) {
                                val secretSaved =
                                    unlockSecrets?.hasSecret(
                                        activeMethod ?: AuthMethod.VOLUME_DOWN
                                    ) == true
                                TouchTextButton(
                                    text =
                                        stringResource(
                                            if (secretSaved) R.string.change_code
                                            else R.string.setup_code
                                        ),
                                    onClick = onEditCode,
                                    accent = true,
                                )
                            }
                        }
                        Column(
                            Modifier.fillMaxWidth().selectableGroup(),
                            verticalArrangement = Arrangement.spacedBy(Spacing.small),
                        ) {
                            UnlockMethodOption.entries.forEach { option ->
                                AuthChip(
                                    isSelected = activeMethod == option.method,
                                    icon = option.icon,
                                    label = stringResource(option.title),
                                    subLabel = stringResource(option.detail),
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { onSelectMethod(option.method) },
                                )
                            }
                        }
                        if (unlockSecrets?.hasAnySecret() == true) {
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
                            ) {
                                Column(Modifier.weight(LayoutFraction.fill)) {
                                    Text(
                                        stringResource(R.string.volume_shortcut_title),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = LocalTextColors.current.primary,
                                    )
                                    Text(
                                        stringResource(R.string.volume_shortcut_detail),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = LocalTextColors.current.secondary,
                                    )
                                }
                                Switch(
                                    checked = volumeShortcut,
                                    onCheckedChange = onVolumeShortcut,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private enum class UnlockMethodOption(
    val method: AuthMethod,
    val icon: ImageVector,
    @androidx.annotation.StringRes val title: Int,
    @androidx.annotation.StringRes val detail: Int,
) {
    PIN(AuthMethod.PIN, TouchLockIcons.Numbers, R.string.method_pin, R.string.method_pin_sub),
    PATTERN(
        AuthMethod.PATTERN,
        TouchLockIcons.Gesture,
        R.string.method_pattern,
        R.string.method_pattern_sub,
    ),
}

@Composable
internal fun SetupContentColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.settingsWidth().padding(Spacing.screen),
        verticalArrangement = Arrangement.spacedBy(Spacing.large),
        content = content,
    )
}

@Composable
private fun PermissionStatusCard(
    title: String,
    ready: Boolean,
    status: String,
    icon: ImageVector,
    onFix: () -> Unit,
) {
    val text = LocalTextColors.current
    val statusColor = if (ready) text.primary else text.error
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = statusColor,
                modifier = Modifier.size(IconSize.large),
            )
            Column(Modifier.weight(LayoutFraction.fill)) {
                Text(
                    title,
                    style = MaterialTheme.typography.labelMedium,
                    color = text.secondary,
                )
                Text(status, style = MaterialTheme.typography.titleSmall, color = statusColor)
            }
            if (ready) {
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = text.accent,
                    modifier = Modifier.size(IconSize.large),
                )
            } else {
                PermissionFixButton(onClick = onFix)
            }
        }
    }
}

/** Trailing action on a permission row. A pill, not the square text-button shape. */
@Composable
private fun PermissionFixButton(onClick: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by
        animateFloatAsState(
            if (pressed) Motion.pressedScale else Motion.restScale,
            Motion.quick(),
            label = "permission-fix",
        )
    Box(Modifier.minimumInteractiveComponentSize(), contentAlignment = Alignment.Center) {
        Text(
            stringResource(R.string.fix_button),
            style = MaterialTheme.typography.labelLarge,
            color = LocalTextColors.current.accent,
            modifier =
                Modifier.graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .glassMaterial(
                        tone = GlassTone.Strong,
                        shape = TouchLockShape.pill,
                        floating = false,
                    )
                    .clickable(
                        interactionSource = interaction,
                        indication = LocalIndication.current,
                        onClick = {
                            haptics.confirm()
                            onClick()
                        },
                    )
                    .padding(horizontal = Spacing.medium, vertical = Spacing.small),
        )
    }
}

@Composable
internal fun AuthChip(
    isSelected: Boolean,
    icon: ImageVector,
    label: String,
    subLabel: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    SelectionRow(
        label = label,
        detail = subLabel,
        icon = icon,
        selected = isSelected,
        onClick = onClick,
        modifier = modifier,
    )
}

@Composable
fun LanguageSelectorDialog(
    onDismiss: () -> Unit,
    onLanguageSelected: (AppLanguage) -> Unit,
    currentLanguage: AppLanguage,
) {
    GlassDialog(onDismissRequest = onDismiss) {
        LanguageSelectorContent(
            onDismiss = onDismiss,
            onLanguageSelected = onLanguageSelected,
            currentLanguage = currentLanguage,
        )
    }
}

@Composable
internal fun LanguageSelectorContent(
    onDismiss: () -> Unit,
    onLanguageSelected: (AppLanguage) -> Unit,
    currentLanguage: AppLanguage,
) {
    Text(
        stringResource(R.string.change_language),
        style = MaterialTheme.typography.titleLarge,
        color = LocalTextColors.current.primary,
        modifier = Modifier.fillMaxWidth(),
    )
    Column(
        Modifier.fillMaxWidth().selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
    ) {
        LanguageOptionEntry.entries.forEach { option ->
            LanguageOption(
                label = stringResource(option.title),
                isSelected = currentLanguage == option.language,
                onClick = { onLanguageSelected(option.language) },
            )
        }
    }
    DialogActions {
        TouchTextButton(text = stringResource(R.string.cancel_button), onClick = onDismiss)
    }
}

private enum class LanguageOptionEntry(
    val language: AppLanguage,
    @androidx.annotation.StringRes val title: Int,
) {
    SYSTEM(AppLanguage.SYSTEM, R.string.lang_system),
    EN(AppLanguage.EN, R.string.lang_en),
    HE(AppLanguage.HE, R.string.lang_he),
    RU(AppLanguage.RU, R.string.lang_ru),
    HI(AppLanguage.HI, R.string.lang_hi),
}

@Composable
internal fun LanguageOption(label: String, isSelected: Boolean, onClick: () -> Unit) {
    SelectionRow(label = label, selected = isSelected, onClick = onClick)
}
