package com.touchlock.presentation.setup

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.touchlock.R
import com.touchlock.domain.model.AppTheme
import com.touchlock.domain.model.AuthMethod
import com.touchlock.domain.model.UnlockSecrets
import com.touchlock.presentation.components.ButtonTone
import com.touchlock.presentation.components.FadeRise
import com.touchlock.presentation.components.GlassBottomBar
import com.touchlock.presentation.components.GlassCard
import com.touchlock.presentation.components.GlassIconButton
import com.touchlock.presentation.components.GlassScaffold
import com.touchlock.presentation.components.SectionHeader
import com.touchlock.presentation.components.SelectionRow
import com.touchlock.presentation.components.TitleDetail
import com.touchlock.presentation.components.TouchButton
import com.touchlock.presentation.components.TouchTextButton
import com.touchlock.presentation.icons.TouchLockIcons
import com.touchlock.presentation.theme.LayoutFraction
import com.touchlock.presentation.theme.LocalTextColors
import com.touchlock.presentation.theme.Motion
import com.touchlock.presentation.theme.Spacing
import com.touchlock.presentation.theme.settingsWidth

@Composable
internal fun SetupHome(
    uiState: SetupUiState,
    unlockSecrets: UnlockSecrets?,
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
        SetupPage {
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
                                unlockSecrets?.hasSecret(activeMethod ?: AuthMethod.VOLUME_DOWN) ==
                                    true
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
                            TitleDetail(
                                title = stringResource(R.string.volume_shortcut_title),
                                detail = stringResource(R.string.volume_shortcut_detail),
                                modifier = Modifier.weight(LayoutFraction.fill),
                            )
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

private enum class UnlockMethodOption(
    val method: AuthMethod,
    val icon: ImageVector,
    @StringRes val title: Int,
    @StringRes val detail: Int,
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
