package com.touchlock.presentation.setup

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Numbers
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.touchlock.R
import com.touchlock.presentation.components.DialogActions
import com.touchlock.presentation.components.DialogHeading
import com.touchlock.presentation.components.PatternLock
import com.touchlock.presentation.theme.LayoutSize
import com.touchlock.presentation.theme.Spacing

@Composable
fun PinSetupDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var pin by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier =
                Modifier.padding(horizontal = Spacing.large)
                    .widthIn(max = LayoutSize.dialogMaxWidth)
                    .fillMaxWidth()
                    .wrapContentHeight(),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Column(
                modifier =
                    Modifier.padding(Spacing.extraLarge)
                        .imePadding()
                        .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.large),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                DialogHeading(
                    title = stringResource(R.string.set_parent_pin),
                    detail = stringResource(R.string.enter_pin_secure),
                    icon = Icons.Default.Numbers,
                )

                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 6 && it.all { c -> c.isDigit() }) pin = it },
                    label = { Text(stringResource(R.string.enter_pin_label)) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )

                DialogActions {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.cancel_button))
                    }
                    Button(
                        onClick = { onConfirm(pin) },
                        enabled = pin.length in 4..6,
                    ) {
                        Text(stringResource(R.string.save_pin_button))
                    }
                }
            }
        }
    }
}

@Composable
fun PatternSetupDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var step by remember { mutableStateOf(1) }
    var firstPattern by remember { mutableStateOf("") }
    var confirmedPattern by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier =
                Modifier.widthIn(max = LayoutSize.dialogMaxWidth)
                    .fillMaxWidth(0.95f)
                    .wrapContentHeight(),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Column(
                modifier =
                    Modifier.padding(Spacing.extraLarge)
                        .imePadding()
                        .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.large),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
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
                        modifier = Modifier.size(LayoutSize.patternSetupSize),
                        isError = error,
                        onPatternComplete = { nodes ->
                            if (confirmedPattern != null) return@PatternLock

                            val pattern = nodes.joinToString("")
                            if (pattern.length < 4) {
                                error = true
                                return@PatternLock
                            }

                            if (step == 1) {
                                firstPattern = pattern
                                step = 2
                            } else {
                                if (pattern == firstPattern) {
                                    confirmedPattern = pattern
                                } else {
                                    error = true
                                    step = 1
                                    firstPattern = ""
                                }
                            }
                        },
                    )
                }

                if (error) {
                    Text(
                        stringResource(R.string.try_again_min_dots),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                    LaunchedEffect(error) {
                        kotlinx.coroutines.delay(1500)
                        error = false
                    }
                }

                DialogActions {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.cancel_button))
                    }
                    confirmedPattern?.let { pattern ->
                        Button(onClick = { onConfirm(pattern) }) {
                            Text(stringResource(R.string.save_pattern_button))
                        }
                    }
                }
            }
        }
    }
}
