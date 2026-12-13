package com.touchlock.presentation.setup

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.touchlock.BuildConfig
import com.touchlock.R
import com.touchlock.domain.model.AuthMethod
import com.touchlock.presentation.components.PatternLock
import com.touchlock.presentation.overlay.OverlayService
import com.touchlock.presentation.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetupScreen(viewModel: SetupViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val isPinSet by viewModel.isPinSet.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    var showAdvancedSettings by remember { mutableStateOf(false) }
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
                        fontWeight = FontWeight.ExtraBold,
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
                tonalElevation = 8.dp,
                shadowElevation = 8.dp,
            ) {
                Box(
                    modifier =
                        Modifier.navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 16.dp)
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
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                        shape = RoundedCornerShape(16.dp),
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
                        Spacer(Modifier.width(12.dp))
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
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Security Status Card
            Card(
                shape = RoundedCornerShape(16.dp),
                colors =
                    CardDefaults.cardColors(
                        containerColor =
                            if (uiState.isOverlayPermissionGranted)
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f)
                    ),
                modifier = Modifier.fillMaxWidth(),
                border =
                    if (!uiState.isOverlayPermissionGranted)
                        androidx.compose.foundation.BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.error.copy(alpha = 0.5f),
                        )
                    else null,
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier =
                            Modifier.size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    if (uiState.isOverlayPermissionGranted)
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                                    else MaterialTheme.colorScheme.error.copy(alpha = 0.1f)
                                ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector =
                                if (uiState.isOverlayPermissionGranted) Icons.Default.Shield
                                else Icons.Default.GppMaybe,
                            contentDescription = null,
                            tint =
                                if (uiState.isOverlayPermissionGranted)
                                    MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.system_status),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            if (uiState.isOverlayPermissionGranted)
                                stringResource(R.string.protection_ready)
                            else stringResource(R.string.permission_required),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color =
                                if (uiState.isOverlayPermissionGranted)
                                    MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.error,
                        )
                    }
                    if (!uiState.isOverlayPermissionGranted) {
                        Button(
                            onClick = {
                                val intent =
                                    Intent(
                                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                        Uri.parse("package:${context.packageName}"),
                                    )
                                context.startActivity(intent)
                            },
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            modifier = Modifier.heightIn(min = 48.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors =
                                ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error
                                ),
                        ) {
                            Text(
                                stringResource(R.string.fix_button),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    } else {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            // Accessibility Status Card
            Card(
                shape = RoundedCornerShape(16.dp),
                colors =
                    CardDefaults.cardColors(
                        containerColor =
                            if (uiState.isAccessibilityEnabled)
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.2f)
                    ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier =
                            Modifier.size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    if (uiState.isAccessibilityEnabled)
                                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.1f)
                                    else MaterialTheme.colorScheme.secondary.copy(alpha = 0.05f)
                                ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccessibilityNew,
                            contentDescription = null,
                            tint =
                                if (uiState.isAccessibilityEnabled)
                                    MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.accessibility_permission),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            if (uiState.isAccessibilityEnabled)
                                stringResource(R.string.protection_ready)
                            else stringResource(R.string.accessibility_not_enabled),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    if (!uiState.isAccessibilityEnabled) {
                        Button(
                            onClick = {
                                val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                                context.startActivity(intent)
                            },
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            modifier = Modifier.heightIn(min = 48.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors =
                                ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondary
                                ),
                        ) {
                            Text(
                                stringResource(R.string.fix_button),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    } else {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            Text(
                stringResource(R.string.unlock_method),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp),
            )

            Card(
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
                colors =
                    CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                border =
                    androidx.compose.foundation.BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant,
                    ),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            stringResource(R.string.preferred_method),
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )

                        if (
                            currentAuthMethod == AuthMethod.PIN ||
                                currentAuthMethod == AuthMethod.PATTERN
                        ) {
                            TextButton(
                                onClick = {
                                    val action = {
                                        if (currentAuthMethod == AuthMethod.PIN) showPinSetup = true
                                        else if (currentAuthMethod == AuthMethod.PATTERN)
                                            showPatternSetup = true
                                    }
                                    if (isPinSet) {
                                        pendingAction = action
                                        showAuthToProceed = true
                                    } else {
                                        action()
                                    }
                                }
                            ) {
                                Text(
                                    if (isPinSet) stringResource(R.string.change_code)
                                    else stringResource(R.string.setup_code),
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Column(
                        modifier = Modifier.fillMaxWidth().selectableGroup(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AuthChip(
                            isSelected = currentAuthMethod == AuthMethod.PIN,
                            icon = Icons.Default.Numbers,
                            label = stringResource(R.string.method_pin),
                            subLabel = stringResource(R.string.method_pin_sub),
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                if (currentAuthMethod != AuthMethod.PIN) {
                                    val action = { viewModel.setAuthMethod(AuthMethod.PIN) }
                                    if (isPinSet) {
                                        pendingAction = action
                                        showAuthToProceed = true
                                    } else {
                                        action()
                                    }
                                }
                            },
                        )
                        AuthChip(
                            isSelected = currentAuthMethod == AuthMethod.PATTERN,
                            icon = Icons.Default.Gesture,
                            label = stringResource(R.string.method_pattern),
                            subLabel = stringResource(R.string.method_pattern_sub),
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                if (currentAuthMethod != AuthMethod.PATTERN) {
                                    val action = { viewModel.setAuthMethod(AuthMethod.PATTERN) }
                                    if (isPinSet) {
                                        pendingAction = action
                                        showAuthToProceed = true
                                    } else {
                                        action()
                                    }
                                }
                            },
                        )
                        AuthChip(
                            isSelected = currentAuthMethod == AuthMethod.VOLUME_DOWN,
                            icon = Icons.AutoMirrored.Filled.VolumeDown,
                            label = stringResource(R.string.method_volume),
                            subLabel = stringResource(R.string.method_volume_sub),
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                if (currentAuthMethod != AuthMethod.VOLUME_DOWN) {
                                    val action = { viewModel.setAuthMethod(AuthMethod.VOLUME_DOWN) }
                                    if (isPinSet) {
                                        pendingAction = action
                                        showAuthToProceed = true
                                    } else {
                                        action()
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    if (showAuthToProceed) {
        com.touchlock.presentation.overlay.UnlockDialog(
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
        com.touchlock.presentation.overlay.UnlockDialog(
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
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) colors.primaryContainer else colors.surface,
        contentColor = colors.onSurface,
        modifier = modifier,
        border =
            androidx.compose.foundation.BorderStroke(
                1.dp,
                if (isSelected) colors.primary else colors.outlineVariant,
            ),
    ) {
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .selectable(selected = isSelected, onClick = onClick, role = Role.RadioButton)
                    .heightIn(min = 64.dp)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier =
                    Modifier.size(36.dp)
                        .clip(CircleShape)
                        .background(
                            if (isSelected) colors.primary.copy(alpha = 0.2f)
                            else colors.surfaceVariant
                        ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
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
                    color = if (isSelected) colors.onSurface else colors.onSurfaceVariant,
                )
            }
            if (isSelected) {
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(16.dp),
                )
            } else {
                Spacer(Modifier.width(16.dp))
            }
        }
    }
}

@Composable
fun LanguageSelectorDialog(
    onDismiss: () -> Unit,
    onLanguageSelected: (com.touchlock.domain.model.AppLanguage) -> Unit,
    currentLanguage: com.touchlock.domain.model.AppLanguage,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.change_language)) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LanguageOption(
                    label = stringResource(R.string.lang_system),
                    isSelected = currentLanguage == com.touchlock.domain.model.AppLanguage.SYSTEM,
                    onClick = { onLanguageSelected(com.touchlock.domain.model.AppLanguage.SYSTEM) },
                )
                LanguageOption(
                    label = stringResource(R.string.lang_en),
                    isSelected = currentLanguage == com.touchlock.domain.model.AppLanguage.EN,
                    onClick = { onLanguageSelected(com.touchlock.domain.model.AppLanguage.EN) },
                )
                LanguageOption(
                    label = stringResource(R.string.lang_he),
                    isSelected = currentLanguage == com.touchlock.domain.model.AppLanguage.HE,
                    onClick = { onLanguageSelected(com.touchlock.domain.model.AppLanguage.HE) },
                )
                LanguageOption(
                    label = stringResource(R.string.lang_ru),
                    isSelected = currentLanguage == com.touchlock.domain.model.AppLanguage.RU,
                    onClick = { onLanguageSelected(com.touchlock.domain.model.AppLanguage.RU) },
                )
                LanguageOption(
                    label = stringResource(R.string.lang_hi),
                    isSelected = currentLanguage == com.touchlock.domain.model.AppLanguage.HI,
                    onClick = { onLanguageSelected(com.touchlock.domain.model.AppLanguage.HI) },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel_button))
            }
        },
    )
}

@Composable
fun LanguageOption(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        contentColor =
            if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            if (isSelected) {
                Spacer(Modifier.weight(1f))
                Icon(
                    Icons.Default.Check,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
