package com.touchlock.screenshots

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziComposeOptions
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.inspectionMode
import com.github.takahirom.roborazzi.locale
import com.github.takahirom.roborazzi.uiMode
import com.touchlock.model.AppTheme
import com.touchlock.model.PinValidationResult
import com.touchlock.model.UnlockMethod
import com.touchlock.setup.SetupHome
import com.touchlock.setup.SetupUiState
import com.touchlock.ui.theme.TouchLockTheme
import com.touchlock.unlock.pin.PinUnlockDialog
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
                unlockMethod = UnlockMethod.PHONE_LOCK,
                currentTheme = AppTheme.DARK,
                onLanguage = {},
                onToggleTheme = {},
                onAbout = {},
                onFixOverlay = {},
                onFixAccessibility = {},
                onEditPin = {},
                onPrimary = {},
            )
        }
    }

    @Test
    fun started() {
        capture("touchlock-screenshot-started.png") {
            SetupHome(
                uiState = readyState.copy(isOverlayActive = true),
                unlockMethod = UnlockMethod.PHONE_LOCK,
                currentTheme = AppTheme.DARK,
                onLanguage = {},
                onToggleTheme = {},
                onAbout = {},
                onFixOverlay = {},
                onFixAccessibility = {},
                onEditPin = {},
                onPrimary = {},
            )
        }
    }

    @Test
    fun permissions() {
        capture("touchlock-screenshot-permissions.png") {
            SetupHome(
                uiState = SetupUiState(),
                unlockMethod = UnlockMethod.NONE,
                currentTheme = AppTheme.DARK,
                onLanguage = {},
                onToggleTheme = {},
                onAbout = {},
                onFixOverlay = {},
                onFixAccessibility = {},
                onEditPin = {},
                onPrimary = {},
            )
        }
    }

    @Test
    fun pinDialog() {
        capture("touchlock-screenshot-unlock-pin.png") {
            PinUnlockDialog(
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
        val invalid =
            PinValidationResult(isValid = false, attemptsRemaining = 5, cooldownUntilMs = null)
    }
}
