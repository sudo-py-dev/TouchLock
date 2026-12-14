package com.touchlock.presentation.setup

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.GppMaybe
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Numbers
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import com.touchlock.BuildConfig
import com.touchlock.R
import com.touchlock.domain.model.AppLanguage
import com.touchlock.domain.model.AppTheme
import com.touchlock.domain.model.AuthMethod
import com.touchlock.presentation.components.ButtonTone
import com.touchlock.presentation.components.DialogActions
import com.touchlock.presentation.components.FadeRise
import com.touchlock.presentation.components.GlassBottomBar
import com.touchlock.presentation.components.GlassCard
import com.touchlock.presentation.components.GlassDialog
import com.touchlock.presentation.components.GlassIconButton
import com.touchlock.presentation.components.GlassScaffold
import com.touchlock.presentation.components.IconWell
import com.touchlock.presentation.components.SectionHeader
import com.touchlock.presentation.components.SelectionRow
import com.touchlock.presentation.components.TouchButton
import com.touchlock.presentation.components.TouchTextButton
import com.touchlock.presentation.overlay.OverlayService
import com.touchlock.presentation.overlay.UnlockDialog
import com.touchlock.presentation.theme.Alpha
import com.touchlock.presentation.theme.IconSize
import com.touchlock.presentation.theme.LayoutFraction
import com.touchlock.presentation.theme.Motion
import com.touchlock.presentation.theme.Spacing
import com.touchlock.presentation.theme.settingsWidth

@Composable
fun SetupScreen(viewModel: SetupViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val isPinSet by viewModel.isPinSet.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    val currentAuthMethod by viewModel.authMethod.collectAsState()
    val currentTheme by viewModel.appTheme.collectAsState()
    val currentLanguage by viewModel.appLanguage.collectAsState()
    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var showAuthToProceed by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var showPinSetup by remember { mutableStateOf(false) }
    var showPatternSetup by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showAboutScreen by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.onOverlayPermissionGranted(Settings.canDrawOverlays(context))
        viewModel.onOverlayActiveStatusChanged(OverlayService.isRunning)
    }

    BackHandler(enabled = showAboutScreen) { showAboutScreen = false }

    fun editUnlockSettings(action: () -> Unit) {
        if (isPinSet) {
            pendingAction = action
            showAuthToProceed = true
        } else {
            action()
        }
    }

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
                isPinSet = isPinSet,
                currentAuthMethod = currentAuthMethod,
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
                onFixAccessibility = {
                    context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                },
                onEditCode = {
                    editUnlockSettings {
                        when (currentAuthMethod) {
                            AuthMethod.PIN -> showPinSetup = true
                            AuthMethod.PATTERN -> showPatternSetup = true
                            AuthMethod.VOLUME_DOWN -> Unit
                        }
                    }
                },
                onSelectMethod = { method ->
                    if (currentAuthMethod != method) {
                        editUnlockSettings { viewModel.setAuthMethod(method) }
                    }
                },
                onPrimary = {
                    if (uiState.isOverlayActive) {
                        showPinDialog = true
                    } else {
                        OverlayService.start(context)
                        viewModel.onOverlayActiveStatusChanged(true)
                    }
                },
            )
        }
    }

    if (showAuthToProceed) {
        UnlockDialog(
            authMethod = currentAuthMethod,
            onUnlockSuccess = {
                showAuthToProceed = false
                pendingAction?.invoke()
                pendingAction = null
            },
            onCancel = {
                showAuthToProceed = false
                pendingAction = null
            },
            onValidatePin = { pin -> viewModel.validatePin(pin) },
        )
    }

    if (showPinDialog) {
        UnlockDialog(
            authMethod = currentAuthMethod,
            onUnlockSuccess = {
                showPinDialog = false
                OverlayService.stop(context)
                viewModel.onOverlayActiveStatusChanged(false)
            },
            onCancel = { showPinDialog = false },
            onValidatePin = { pin -> viewModel.validatePin(pin) },
        )
    }

    if (showPinSetup) {
        PinSetupDialog(
            onDismiss = { showPinSetup = false },
            onConfirm = { pin ->
                viewModel.setPin(pin)
                showPinSetup = false
            },
        )
    }

    if (showPatternSetup) {
        PatternSetupDialog(
            onDismiss = { showPatternSetup = false },
            onConfirm = { pattern ->
                viewModel.setPin(pattern)
                showPatternSetup = false
            },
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
private fun SetupHome(
    uiState: SetupUiState,
    isPinSet: Boolean,
    currentAuthMethod: AuthMethod,
    currentTheme: AppTheme,
    onLanguage: () -> Unit,
    onToggleTheme: () -> Unit,
    onAbout: () -> Unit,
    onFixOverlay: () -> Unit,
    onFixAccessibility: () -> Unit,
    onEditCode: () -> Unit,
    onSelectMethod: (AuthMethod) -> Unit,
    onPrimary: () -> Unit,
) {
    val canActivate =
        uiState.isOverlayPermissionGranted &&
            (isPinSet || currentAuthMethod == AuthMethod.VOLUME_DOWN)
    val themeIcon =
        when (currentTheme) {
            AppTheme.SYSTEM -> Icons.Default.SettingsBrightness
            AppTheme.LIGHT -> Icons.Default.LightMode
            AppTheme.DARK -> Icons.Default.DarkMode
        }
    GlassScaffold(
        title = stringResource(R.string.app_name),
        actions = {
            GlassIconButton(
                icon = Icons.Default.Language,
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
                TouchButton(
                    text =
                        stringResource(
                            if (uiState.isOverlayActive) R.string.deactivate_shield
                            else R.string.lock_my_phone
                        ),
                    icon =
                        if (uiState.isOverlayActive) Icons.Default.LockOpen else Icons.Default.Lock,
                    onClick = onPrimary,
                    enabled = canActivate,
                    prominent = true,
                    tone =
                        if (uiState.isOverlayActive) ButtonTone.Destructive else ButtonTone.Primary,
                    modifier = Modifier.settingsWidth().padding(Spacing.screen),
                )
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
                            if (uiState.isOverlayPermissionGranted) Icons.Default.Shield
                            else Icons.Default.GppMaybe,
                        accent =
                            if (uiState.isOverlayPermissionGranted) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                MaterialTheme.colorScheme.error
                            },
                        onFix = onFixOverlay,
                    )
                }
                FadeRise(index = 1, modifier = Modifier.fillMaxWidth()) {
                    PermissionStatusCard(
                        title = stringResource(R.string.accessibility_permission),
                        ready = uiState.isAccessibilityEnabled,
                        status =
                            stringResource(
                                if (uiState.isAccessibilityEnabled) R.string.protection_ready
                                else R.string.accessibility_not_enabled
                            ),
                        icon = Icons.Default.AccessibilityNew,
                        accent =
                            if (uiState.isAccessibilityEnabled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.error
                            },
                        onFix = onFixAccessibility,
                    )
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
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            AnimatedVisibility(
                                visible =
                                    currentAuthMethod == AuthMethod.PIN ||
                                        currentAuthMethod == AuthMethod.PATTERN,
                                enter = fadeIn(Motion.quick()),
                                exit = fadeOut(Motion.quick()),
                            ) {
                                TouchTextButton(
                                    text =
                                        stringResource(
                                            if (isPinSet) R.string.change_code
                                            else R.string.setup_code
                                        ),
                                    onClick = onEditCode,
                                )
                            }
                        }
                        Column(
                            Modifier.fillMaxWidth().selectableGroup(),
                            verticalArrangement = Arrangement.spacedBy(Spacing.small),
                        ) {
                            UnlockMethodOption.entries.forEach { option ->
                                AuthChip(
                                    isSelected = currentAuthMethod == option.method,
                                    icon = option.icon,
                                    label = stringResource(option.title),
                                    subLabel = stringResource(option.detail),
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { onSelectMethod(option.method) },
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
    PIN(AuthMethod.PIN, Icons.Default.Numbers, R.string.method_pin, R.string.method_pin_sub),
    PATTERN(
        AuthMethod.PATTERN,
        Icons.Default.Gesture,
        R.string.method_pattern,
        R.string.method_pattern_sub,
    ),
    VOLUME(
        AuthMethod.VOLUME_DOWN,
        Icons.AutoMirrored.Filled.VolumeDown,
        R.string.method_volume,
        R.string.method_volume_sub,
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
    accent: Color,
    onFix: () -> Unit,
) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconWell(
                icon = icon,
                container = accent.copy(alpha = Alpha.iconWell),
                content = accent,
            )
            Column(Modifier.weight(LayoutFraction.fill)) {
                Text(
                    title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(status, style = MaterialTheme.typography.titleSmall)
            }
            if (ready) {
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(IconSize.medium),
                )
            }
        }
        if (!ready) {
            TouchTextButton(
                text = stringResource(R.string.fix_button),
                onClick = onFix,
                modifier = Modifier.align(Alignment.End),
            )
        }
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
        Text(
            stringResource(R.string.change_language),
            style = MaterialTheme.typography.titleLarge,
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
