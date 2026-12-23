package com.touchlock.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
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
import com.touchlock.model.AppTheme
import com.touchlock.model.UnlockMethod
import com.touchlock.ui.components.ButtonTone
import com.touchlock.ui.components.FadeRise
import com.touchlock.ui.components.GlassBottomBar
import com.touchlock.ui.components.GlassCard
import com.touchlock.ui.components.GlassIconButton
import com.touchlock.ui.components.GlassScaffold
import com.touchlock.ui.components.SectionHeader
import com.touchlock.ui.components.TitleDetail
import com.touchlock.ui.components.TouchButton
import com.touchlock.ui.components.TouchTextButton
import com.touchlock.ui.icons.TouchLockIcons
import com.touchlock.ui.theme.IconSize
import com.touchlock.ui.theme.LayoutFraction
import com.touchlock.ui.theme.LocalTextColors
import com.touchlock.ui.theme.Spacing
import com.touchlock.ui.theme.settingsWidth

@Composable
internal fun SetupHome(
    uiState: SetupUiState,
    unlockMethod: UnlockMethod?,
    currentTheme: AppTheme,
    onLanguage: () -> Unit,
    onToggleTheme: () -> Unit,
    onAbout: () -> Unit,
    onFixOverlay: () -> Unit,
    onFixAccessibility: () -> Unit,
    onEditPin: () -> Unit,
    volumeShortcut: Boolean = false,
    onVolumeShortcut: (Boolean) -> Unit = {},
    showNotificationPermission: Boolean = false,
    onFixNotifications: () -> Unit = {},
    isLocked: Boolean = false,
    onPrimary: () -> Unit,
) {
    val needsPin = unlockMethod == UnlockMethod.NONE && !uiState.isOverlayActive
    val canUnlock = unlockMethod == UnlockMethod.PHONE_LOCK || unlockMethod == UnlockMethod.PIN
    val primaryEnabled =
        if (uiState.isOverlayActive) !isLocked else uiState.isOverlayPermissionGranted && canUnlock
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
                    if (needsPin || uiState.isOverlayActive) {
                        Text(
                            stringResource(
                                if (needsPin) R.string.lock_needs_pin else R.string.ready_detail
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalTextColors.current.secondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                    if (needsPin) {
                        TouchTextButton(
                            text = stringResource(R.string.set_pin),
                            onClick = onEditPin,
                            accent = true,
                        )
                    }
                    TouchButton(
                        text =
                            stringResource(
                                if (uiState.isOverlayActive) R.string.stop_button
                                else R.string.start_button
                            ),
                        icon =
                            if (uiState.isOverlayActive) Icons.Default.Close
                            else Icons.Default.Lock,
                        onClick = onPrimary,
                        enabled = primaryEnabled,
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
                UnlockCard(
                    method = unlockMethod,
                    onEditPin = onEditPin,
                    volumeShortcut = volumeShortcut,
                    onVolumeShortcut = onVolumeShortcut,
                )
            }
        }
    }
}

/** Shows what opens the lock. There is nothing to choose: the phone's own lock is used if set. */
@Composable
private fun UnlockCard(
    method: UnlockMethod?,
    onEditPin: () -> Unit,
    volumeShortcut: Boolean,
    onVolumeShortcut: (Boolean) -> Unit,
) {
    val phoneLock = method == UnlockMethod.PHONE_LOCK
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        SettingRow(
            icon = if (phoneLock) TouchLockIcons.Shield else TouchLockIcons.Numbers,
            title =
                stringResource(if (phoneLock) R.string.phone_lock_title else R.string.pin_title),
            detail =
                stringResource(if (phoneLock) R.string.phone_lock_detail else R.string.pin_detail),
        ) {
            if (method == UnlockMethod.PIN) {
                TouchTextButton(
                    text = stringResource(R.string.change_pin),
                    onClick = onEditPin,
                    accent = true,
                )
            }
        }
        SettingRow(
            icon = TouchLockIcons.VolumeDown,
            title = stringResource(R.string.volume_shortcut_title),
            detail = stringResource(R.string.volume_shortcut_detail),
        ) {
            Switch(checked = volumeShortcut, onCheckedChange = onVolumeShortcut)
        }
    }
}

@Composable
private fun SettingRow(
    icon: ImageVector,
    title: String,
    detail: String,
    trailing: @Composable () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = LocalTextColors.current.primary,
            modifier = Modifier.size(IconSize.large),
        )
        TitleDetail(title, detail, Modifier.weight(LayoutFraction.fill))
        trailing()
    }
}
