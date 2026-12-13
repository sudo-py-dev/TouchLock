package com.touchlock.presentation.setup

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.hilt.navigation.compose.hiltViewModel
import com.touchlock.BuildConfig
import com.touchlock.R
import com.touchlock.domain.model.AppLanguage
import com.touchlock.domain.model.AuthMethod
import com.touchlock.presentation.overlay.OverlayService
import com.touchlock.presentation.overlay.UnlockDialog
import com.touchlock.presentation.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetupScreen(viewModel: SetupViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val isPinSet by viewModel.isPinSet.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var showAuthToProceed by remember { mutableStateOf(false) }

    val currentAuthMethod by viewModel.authMethod.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.onOverlayPermissionGranted(Settings.canDrawOverlays(context))
        viewModel.onOverlayActiveStatusChanged(OverlayService.isRunning)
    }

    var showPinDialog by remember { mutableStateOf(false) }
    var showPinSetup by remember { mutableStateOf(false) }
    var showPatternSetup by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showAboutScreen by remember { mutableStateOf(false) }

    fun editUnlockSettings(action: () -> Unit) {
        if (isPinSet) {
            pendingAction = action
            showAuthToProceed = true
        } else {
            action()
        }
    }

    if (showAboutScreen) {
        AboutScreen(
            versionName = BuildConfig.VERSION_NAME,
            onBack = { showAboutScreen = false },
        )
        return
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                colors =
                    TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                actions = {
                    IconButton(onClick = { showLanguageDialog = true }) {
                        Icon(
                            Icons.Default.Language,
                            contentDescription = stringResource(R.string.change_language),
                        )
                    }
                    val currentTheme by viewModel.appTheme.collectAsState()
                    val icon =
                        when (currentTheme) {
                            com.touchlock.domain.model.AppTheme.SYSTEM ->
                                Icons.Default.SettingsBrightness
                            com.touchlock.domain.model.AppTheme.LIGHT -> Icons.Default.LightMode
                            com.touchlock.domain.model.AppTheme.DARK -> Icons.Default.DarkMode
                        }
                    IconButton(onClick = { viewModel.toggleTheme() }) {
                        Icon(icon, contentDescription = stringResource(R.string.toggle_theme))
                    }
                    IconButton(onClick = { showAboutScreen = true }) {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = stringResource(R.string.about_title),
                        )
                    }
                },
                windowInsets = WindowInsets.statusBars.union(WindowInsets.displayCutout),
            )
        },
        bottomBar = {
            val isOverlayActive = uiState.isOverlayActive
            val isPinSet = isPinSet
            val canActivate =
                uiState.isOverlayPermissionGranted &&
                    (isPinSet || currentAuthMethod == AuthMethod.VOLUME_DOWN)
            val colors = MaterialTheme.colorScheme

            Surface(
                modifier = Modifier.fillMaxWidth(),
                tonalElevation = Elevation.bottomBar,
                shadowElevation = Elevation.bottomBar,
            ) {
                Box(
                    modifier =
                        Modifier.fillMaxWidth()
                            .windowInsetsPadding(
                                WindowInsets.navigationBars
                                    .union(WindowInsets.displayCutout)
                                    .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
                            ),
                    contentAlignment = Alignment.Center,
                ) {
                    Button(
                        onClick = {
                            if (isOverlayActive) {
                                showPinDialog = true
                            } else {
                                OverlayService.start(context)
                                viewModel.onOverlayActiveStatusChanged(true)
                            }
                        },
                        enabled = canActivate,
                        modifier =
                            Modifier.settingsWidth()
                                .padding(Spacing.large)
                                .heightIn(min = LayoutSize.primaryActionMinHeight),
                        colors =
                            ButtonDefaults.buttonColors(
                                containerColor =
                                    if (isOverlayActive) colors.error else colors.primary,
                                contentColor =
                                    if (isOverlayActive) colors.onError else colors.onPrimary,
                            ),
                    ) {
                        Icon(
                            imageVector =
                                if (isOverlayActive) Icons.Default.LockOpen else Icons.Default.Lock,
                            contentDescription = null,
                        )
                        Spacer(Modifier.width(Spacing.medium))
                        Text(
                            if (isOverlayActive) stringResource(R.string.deactivate_shield)
                            else stringResource(R.string.lock_my_phone),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Column(
            modifier =
                Modifier.fillMaxSize()
                    .padding(padding)
                    .consumeWindowInsets(padding)
                    .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SetupContentColumn {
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
                        if (uiState.isOverlayPermissionGranted) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.error,
                    onFix = {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:${context.packageName}"),
                            )
                        )
                    },
                )
                PermissionStatusCard(
                    title = stringResource(R.string.accessibility_permission),
                    ready = uiState.isAccessibilityEnabled,
                    status =
                        stringResource(
                            if (uiState.isAccessibilityEnabled) R.string.protection_ready
                            else R.string.accessibility_not_enabled
                        ),
                    icon = Icons.Default.AccessibilityNew,
                    accent = MaterialTheme.colorScheme.secondary,
                    onFix = {
                        context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    },
                )

                Text(
                    stringResource(R.string.unlock_method),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth().padding(top = Spacing.small),
                )

                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(Spacing.large)) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                stringResource(R.string.preferred_method),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )

                            if (
                                currentAuthMethod == AuthMethod.PIN ||
                                    currentAuthMethod == AuthMethod.PATTERN
                            ) {
                                TextButton(
                                    modifier = Modifier.align(Alignment.End),
                                    onClick = {
                                        editUnlockSettings {
                                            when (currentAuthMethod) {
                                                AuthMethod.PIN -> showPinSetup = true
                                                AuthMethod.PATTERN -> showPatternSetup = true
                                                AuthMethod.VOLUME_DOWN -> Unit
                                            }
                                        }
                                    },
                                ) {
                                    Text(
                                        if (isPinSet) stringResource(R.string.change_code)
                                        else stringResource(R.string.setup_code),
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(Spacing.small))

                        Column(
                            modifier = Modifier.fillMaxWidth().selectableGroup(),
                            verticalArrangement = Arrangement.spacedBy(Spacing.small),
                        ) {
                            UnlockMethodOption.entries.forEach { option ->
                                AuthChip(
                                    isSelected = currentAuthMethod == option.method,
                                    icon = option.icon,
                                    label = stringResource(option.title),
                                    subLabel = stringResource(option.detail),
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = {
                                        if (currentAuthMethod != option.method) {
                                            editUnlockSettings {
                                                viewModel.setAuthMethod(option.method)
                                            }
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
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
            currentLanguage = viewModel.appLanguage.collectAsState().value,
        )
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
        modifier = Modifier.settingsWidth().padding(Spacing.large),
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
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors =
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Spacing.large),
            verticalArrangement = Arrangement.spacedBy(Spacing.small),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier =
                        Modifier.size(LayoutSize.statusIconContainer)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = null, tint = accent)
                }
                Column(modifier = Modifier.weight(1f)) {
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
                        modifier = Modifier.size(LayoutSize.smallIcon),
                    )
                }
            }
            if (!ready) {
                OutlinedButton(onClick = onFix, modifier = Modifier.align(Alignment.End)) {
                    Text(stringResource(R.string.fix_button))
                }
            }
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
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (isSelected) colors.primaryContainer else colors.surface,
        contentColor = if (isSelected) colors.onPrimaryContainer else colors.onSurface,
        modifier = modifier,
        border =
            androidx.compose.foundation.BorderStroke(
                Stroke.hairline,
                if (isSelected) colors.primary else colors.outlineVariant,
            ),
    ) {
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .selectable(selected = isSelected, onClick = onClick, role = Role.RadioButton)
                    .minimumInteractiveComponentSize()
                    .padding(horizontal = Spacing.medium, vertical = Spacing.small),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        ) {
            Box(
                modifier =
                    Modifier.size(LayoutSize.methodIconContainer)
                        .clip(CircleShape)
                        .background(
                            if (isSelected) colors.surfaceContainerLowest
                            else colors.surfaceContainerHigh
                        ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    modifier = Modifier.size(LayoutSize.smallIcon),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    subLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSelected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                )
            }
            if (isSelected) {
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = colors.onPrimaryContainer,
                    modifier = Modifier.size(LayoutSize.checkIcon),
                )
            } else {
                Spacer(Modifier.width(LayoutSize.checkIcon))
            }
        }
    }
}

@Composable
fun LanguageSelectorDialog(
    onDismiss: () -> Unit,
    onLanguageSelected: (AppLanguage) -> Unit,
    currentLanguage: AppLanguage,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.change_language)) },
        text = {
            Column(
                modifier =
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).selectableGroup(),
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
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel_button))
            }
        },
    )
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
internal fun LanguageOption(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        contentColor =
            if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .selectable(isSelected, role = Role.RadioButton, onClick = onClick)
                    .minimumInteractiveComponentSize()
                    .padding(horizontal = Spacing.medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            if (isSelected) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = null,
                    modifier = Modifier.size(LayoutSize.smallIcon),
                )
            }
        }
    }
}
