package com.touchlock.presentation.setup

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import com.touchlock.R
import com.touchlock.presentation.components.DialogActions
import com.touchlock.presentation.components.DialogHeading
import com.touchlock.presentation.components.GlassDialog
import com.touchlock.presentation.components.Numpad
import com.touchlock.presentation.components.PatternLock
import com.touchlock.presentation.components.PinDots
import com.touchlock.presentation.components.TouchButton
import com.touchlock.presentation.components.TouchTextButton
import com.touchlock.presentation.icons.TouchLockIcons
import com.touchlock.presentation.theme.LayoutSize
import com.touchlock.presentation.theme.LocalTextColors
import com.touchlock.presentation.theme.Motion
import kotlinx.coroutines.delay

private const val MinPinLength = 4
private const val MaxPinLength = 6
private const val MinPatternDots = 4

private enum class PatternError {
    None,
    TooShort,
    Mismatch,
}

@Composable
fun PinSetupDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var step by remember { mutableStateOf(1) }
    var firstPin by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var confirmedPin by remember { mutableStateOf<String?>(null) }
    var mismatch by remember { mutableStateOf(false) }
    GlassDialog(onDismissRequest = onDismiss) {
        DialogHeading(
            title =
                stringResource(
                    when {
                        confirmedPin != null -> R.string.set_parent_pin
                        step == 1 -> R.string.set_parent_pin
                        else -> R.string.confirm_pin
                    }
                ),
            detail = stringResource(R.string.enter_pin_secure),
            icon = TouchLockIcons.Numbers,
        )
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            PinDots(
                count = MaxPinLength,
                filled = pin.length,
                isError = mismatch,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (mismatch) {
            Text(
                stringResource(R.string.pins_dont_match),
                color = LocalTextColors.current.error,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
        }
        Numpad(
            enabled = confirmedPin == null,
            confirmEnabled = pin.length in MinPinLength..MaxPinLength,
            onDigit = { digit ->
                if (pin.length < MaxPinLength) {
                    pin += digit
                    mismatch = false
                }
            },
            onDelete = {
                if (pin.isNotEmpty()) pin = pin.dropLast(1)
                mismatch = false
            },
            onConfirm = {
                if (pin.length in MinPinLength..MaxPinLength && confirmedPin == null) {
                    if (step == 1) {
                        firstPin = pin
                        pin = ""
                        step = 2
                    } else if (pin == firstPin) {
                        confirmedPin = pin
                    } else {
                        mismatch = true
                        pin = ""
                        firstPin = ""
                        step = 1
                    }
                }
            },
        )
        DialogActions {
            TouchTextButton(text = stringResource(R.string.cancel_button), onClick = onDismiss)
            confirmedPin?.let { saved ->
                TouchButton(
                    text = stringResource(R.string.save_pin_button),
                    onClick = { onConfirm(saved) },
                )
            }
        }
    }
}

@Composable
fun PatternSetupDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var step by remember { mutableStateOf(1) }
    var firstPattern by remember { mutableStateOf("") }
    var confirmedPattern by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf(PatternError.None) }

    LaunchedEffect(error) {
        if (error != PatternError.None) {
            delay(Motion.feedbackHold.toLong())
            error = PatternError.None
        }
    }

    GlassDialog(onDismissRequest = onDismiss) {
        DialogHeading(
            title =
                stringResource(
                    when {
                        confirmedPattern != null -> R.string.pattern_confirmed
                        step == 1 -> R.string.draw_pattern
                        else -> R.string.confirm_pattern
                    }
                )
        )
        key(step, confirmedPattern != null) {
            PatternLock(
                modifier = Modifier.widthIn(max = LayoutSize.patternSetupSize).fillMaxWidth(),
                isError = error != PatternError.None,
                contentDescription = stringResource(R.string.draw_pattern),
                onGestureStart = { error = PatternError.None },
                onPatternComplete = { nodes ->
                    if (confirmedPattern != null) return@PatternLock
                    val pattern = nodes.joinToString("")
                    if (pattern.length < MinPatternDots) {
                        error = PatternError.TooShort
                        return@PatternLock
                    }
                    if (step == 1) {
                        firstPattern = pattern
                        step = 2
                    } else if (pattern == firstPattern) {
                        confirmedPattern = pattern
                    } else {
                        error = PatternError.Mismatch
                        step = 1
                        firstPattern = ""
                    }
                },
            )
        }
        if (error != PatternError.None) {
            Text(
                stringResource(
                    if (error == PatternError.Mismatch) R.string.patterns_dont_match
                    else R.string.try_again_min_dots
                ),
                color = LocalTextColors.current.error,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
        }
        DialogActions {
            TouchTextButton(text = stringResource(R.string.cancel_button), onClick = onDismiss)
            confirmedPattern?.let { pattern ->
                TouchButton(
                    text = stringResource(R.string.save_pattern_button),
                    onClick = { onConfirm(pattern) },
                )
            }
        }
    }
}
