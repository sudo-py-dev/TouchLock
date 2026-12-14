package com.touchlock.screenshots

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziComposeOptions
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.inspectionMode
import com.github.takahirom.roborazzi.locale
import com.github.takahirom.roborazzi.uiMode
import com.touchlock.R
import com.touchlock.domain.model.AppTheme
import com.touchlock.domain.model.AuthMethod
import com.touchlock.domain.model.PinValidationResult
import com.touchlock.domain.model.UnlockSecrets
import com.touchlock.presentation.components.ButtonTone
import com.touchlock.presentation.components.GlassBottomBar
import com.touchlock.presentation.components.GlassCard
import com.touchlock.presentation.components.GlassScaffold
import com.touchlock.presentation.components.SectionHeader
import com.touchlock.presentation.components.TouchButton
import com.touchlock.presentation.components.TouchTextButton
import com.touchlock.presentation.icons.TouchLockIcons
import com.touchlock.presentation.overlay.UnlockDialog
import com.touchlock.presentation.setup.AuthChip
import com.touchlock.presentation.setup.SetupContentColumn
import com.touchlock.presentation.setup.SetupHome
import com.touchlock.presentation.setup.SetupUiState
import com.touchlock.presentation.theme.LayoutFraction
import com.touchlock.presentation.theme.LocalTextColors
import com.touchlock.presentation.theme.Spacing
import com.touchlock.presentation.theme.TouchLockTheme
import com.touchlock.presentation.theme.settingsWidth
import java.io.File
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Phone-sized layoutlib renders for the website. Run with -Pscreenshots. Not part of CI. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h914dp-420dpi")
class WebsiteScreenshots {
    @Test
    fun home() {
        capture("touchlock-screenshot-home.png") {
            SetupHome(
                uiState = readyState,
                unlockSecrets = pinReady,
                currentTheme = AppTheme.DARK,
                onLanguage = {},
                onToggleTheme = {},
                onAbout = {},
                onFixOverlay = {},
                onFixAccessibility = {},
                onEditCode = {},
                onSelectMethod = {},
                onPrimary = {},
            )
        }
    }

    @Test
    fun permissions() {
        capture("touchlock-screenshot-permissions.png") {
            SetupHome(
                uiState = SetupUiState(),
                unlockSecrets =
                    UnlockSecrets(AuthMethod.VOLUME_DOWN, pinSaved = false, patternSaved = false),
                currentTheme = AppTheme.DARK,
                onLanguage = {},
                onToggleTheme = {},
                onAbout = {},
                onFixOverlay = {},
                onFixAccessibility = {},
                onEditCode = {},
                onSelectMethod = {},
                onPrimary = {},
            )
        }
    }

    @Test
    fun unlockMethod() {
        capture("touchlock-screenshot-unlock-method.png") { UnlockMethodScreen() }
    }

    @Test
    fun pinDialog() {
        capture("touchlock-screenshot-unlock-pin.png") {
            UnlockDialog(
                authMethod = AuthMethod.PIN,
                onUnlockSuccess = {},
                onCancel = {},
                onValidatePin = { invalid },
            )
        }
    }

    @Test
    fun patternDialog() {
        capture("touchlock-screenshot-unlock-pattern.png") {
            UnlockDialog(
                authMethod = AuthMethod.PATTERN,
                onUnlockSuccess = {},
                onCancel = {},
                onValidatePin = { invalid },
            )
        }
    }

    @OptIn(ExperimentalRoborazziApi::class)
    private fun capture(name: String, content: @Composable () -> Unit) {
        val dir = File("build/website-screenshots")
        dir.mkdirs()
        captureRoboImage(
            file = File(dir, name),
            roborazziOptions = RoborazziOptions(taskType = RoborazziTaskType.Record),
            roborazziComposeOptions =
                RoborazziComposeOptions {
                    locale("en-rUS")
                    uiMode(Configuration.UI_MODE_NIGHT_YES)
                    inspectionMode(true)
                },
        ) {
            TouchLockTheme(darkTheme = true, selection = AppTheme.DARK, content = content)
        }
    }

    private companion object {
        val readyState =
            SetupUiState(
                isOverlayPermissionGranted = true,
                isAccessibilityEnabled = true,
                isOverlayActive = false,
            )
        val pinReady = UnlockSecrets(AuthMethod.PIN, pinSaved = true, patternSaved = false)
        val invalid =
            PinValidationResult(isValid = false, attemptsRemaining = 5, cooldownUntilMs = null)
    }
}

@Composable
private fun UnlockMethodScreen() {
    GlassScaffold(
        title = stringResource(R.string.app_name),
        bottomBar = {
            GlassBottomBar {
                TouchButton(
                    text = stringResource(R.string.lock_my_phone),
                    icon = Icons.Default.Lock,
                    onClick = {},
                    enabled = true,
                    prominent = true,
                    tone = ButtonTone.Primary,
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
                SectionHeader(stringResource(R.string.unlock_method))
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(R.string.preferred_method),
                            modifier = Modifier.weight(LayoutFraction.fill),
                            style = MaterialTheme.typography.labelLarge,
                            color = LocalTextColors.current.primary,
                        )
                        TouchTextButton(
                            text = stringResource(R.string.change_code),
                            onClick = {},
                            accent = true,
                        )
                    }
                    Column(
                        Modifier.fillMaxWidth().selectableGroup(),
                        verticalArrangement = Arrangement.spacedBy(Spacing.small),
                    ) {
                        AuthChip(
                            isSelected = true,
                            icon = TouchLockIcons.Numbers,
                            label = stringResource(R.string.method_pin),
                            subLabel = stringResource(R.string.method_pin_sub),
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {},
                        )
                        AuthChip(
                            isSelected = false,
                            icon = TouchLockIcons.Gesture,
                            label = stringResource(R.string.method_pattern),
                            subLabel = stringResource(R.string.method_pattern_sub),
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {},
                        )
                        AuthChip(
                            isSelected = false,
                            icon = TouchLockIcons.VolumeDown,
                            label = stringResource(R.string.method_volume),
                            subLabel = stringResource(R.string.method_volume_sub),
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {},
                        )
                    }
                }
            }
        }
    }
}
