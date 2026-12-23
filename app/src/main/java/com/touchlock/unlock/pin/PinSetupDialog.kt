package com.touchlock.unlock.pin

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import com.touchlock.R
import com.touchlock.model.PinRules
import com.touchlock.ui.components.DialogActions
import com.touchlock.ui.components.DialogError
import com.touchlock.ui.components.DialogHeading
import com.touchlock.ui.components.GlassDialog
import com.touchlock.ui.components.PinDots
import com.touchlock.ui.components.TouchButton
import com.touchlock.ui.components.TouchTextButton
import com.touchlock.ui.icons.TouchLockIcons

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
                count = PinRules.MAX,
                filled = pin.length,
                isError = mismatch,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (mismatch) {
            DialogError(stringResource(R.string.pins_dont_match))
        }
        Numpad(
            enabled = confirmedPin == null,
            confirmEnabled = pin.length in PinRules.length,
            onDigit = { digit ->
                if (pin.length < PinRules.MAX) {
                    pin += digit
                    mismatch = false
                }
            },
            onDelete = {
                if (pin.isNotEmpty()) pin = pin.dropLast(1)
                mismatch = false
            },
            onConfirm = {
                if (pin.length in PinRules.length && confirmedPin == null) {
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
