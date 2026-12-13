package com.touchlock.presentation.overlay

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import com.touchlock.R
import com.touchlock.domain.model.AuthMethod
import com.touchlock.domain.model.PinValidationResult
import com.touchlock.presentation.components.DialogActions
import com.touchlock.presentation.components.DialogHeading
import com.touchlock.presentation.components.PatternLock
import com.touchlock.presentation.theme.*
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun UnlockDialog(
    authMethod: AuthMethod = AuthMethod.PIN,
    onUnlockSuccess: () -> Unit,
    onCancel: () -> Unit,
    onValidatePin: suspend (String) -> PinValidationResult,
) {
    var enteredPin by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }
    var lockoutTimeRemaining by remember { mutableStateOf(0L) }
    var showMathChallenge by remember { mutableStateOf(false) }
    var mathNumbers by remember { mutableStateOf(0 to 0) }
    var mathAnswer by remember { mutableStateOf("") }
    var mathError by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    // Shake animation
    val shakeAnim = remember { Animatable(0f) }
    LaunchedEffect(isError) {
        if (isError) {
            shakeAnim.animateTo(
                targetValue = 15f,
                animationSpec =
                    keyframes {
                        durationMillis = 400
                        0f at 0
                        -15f at 50
                        15f at 100
                        -15f at 150
                        15f at 200
                        -10f at 250
                        10f at 300
                        -5f at 350
                        0f at 400
                    },
            )
            isError = false
        }
    }

    // Lockout countdown timer
    LaunchedEffect(lockoutTimeRemaining) {
        while (lockoutTimeRemaining > 0) {
            delay(1000)
            lockoutTimeRemaining -= 1000
        }
    }

    // Focus requester to capture hardware keys
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Box(
        modifier =
            Modifier.fillMaxSize()
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.50f)) // Dim background
                .focusRequester(focusRequester)
                .focusable()
                .onKeyEvent { keyEvent ->
                    if (
                        authMethod == AuthMethod.VOLUME_DOWN &&
                            keyEvent.key == Key.VolumeDown &&
                            keyEvent.type == KeyEventType.KeyDown
                    ) {

                        if (lockoutTimeRemaining <= 0) {
                            coroutineScope.launch {
                                val result = onValidatePin("voldn")
                                if (result.isValid) {
                                    onUnlockSuccess()
                                } else {
                                    isError = true
                                    if (result.cooldownUntilMs != null) {
                                        lockoutTimeRemaining =
                                            result.cooldownUntilMs - System.currentTimeMillis()
                                    }
                                }
                            }
                        }
                        return@onKeyEvent true
                    }
                    false
                }
                .clickable(onClick = onCancel), // Click outside to cancel
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier =
                Modifier.padding(Spacing.extraLarge)
                    .widthIn(max = LayoutSize.dialogMaxWidth)
                    .clip(MaterialTheme.shapes.extraLarge)
                    .clickable(enabled = false) {} // Prevent click-through to background
                    .offset { IntOffset(shakeAnim.value.roundToInt(), 0) },
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = MaterialTheme.shapes.extraLarge,
        ) {
            Column(
                modifier =
                    Modifier.padding(Spacing.large)
                        .imePadding()
                        .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.medium),
            ) {
                if (showMathChallenge) {
                    AdultProofingChallenge(
                        mathNumbers = mathNumbers,
                        mathAnswer = mathAnswer,
                        onAnswerChange = { mathAnswer = it },
                        isError = mathError,
                        onConfirm = {
                            if (mathAnswer == (mathNumbers.first + mathNumbers.second).toString()) {
                                onUnlockSuccess()
                            } else {
                                mathError = true
                            }
                        },
                        onCancel = { showMathChallenge = false },
                    )
                } else {
                    DialogHeading(
                        title =
                            stringResource(
                                when (authMethod) {
                                    AuthMethod.PIN -> R.string.parent_pin_title
                                    AuthMethod.PATTERN -> R.string.unlock_pattern_title
                                    AuthMethod.VOLUME_DOWN -> R.string.volume_control_title
                                }
                            ),
                        detail = stringResource(R.string.auth_required),
                        icon =
                            when (authMethod) {
                                AuthMethod.PIN -> Icons.Default.Numbers
                                AuthMethod.PATTERN -> Icons.Default.Gesture
                                AuthMethod.VOLUME_DOWN -> Icons.AutoMirrored.Filled.VolumeDown
                            },
                    )

                    if (lockoutTimeRemaining > 0) {
                        val seconds = (lockoutTimeRemaining / 1000) % 60
                        val minutes = (lockoutTimeRemaining / 1000) / 60
                        Card(
                            colors =
                                CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.errorContainer,
                                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text =
                                    stringResource(
                                        R.string.too_many_attempts_formatted,
                                        minutes,
                                        seconds,
                                    ),
                                modifier = Modifier.padding(Spacing.large).fillMaxWidth(),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }

                    when (authMethod) {
                        AuthMethod.PATTERN -> {
                            PatternLock(
                                modifier = Modifier.size(LayoutSize.patternUnlockSize),
                                isError = isError,
                                onPatternComplete = { nodes ->
                                    if (lockoutTimeRemaining > 0) return@PatternLock
                                    val patternString = nodes.joinToString("")
                                    coroutineScope.launch {
                                        val result = onValidatePin(patternString)
                                        if (result.isValid) onUnlockSuccess()
                                        else {
                                            isError = true
                                            if (result.cooldownUntilMs != null) {
                                                lockoutTimeRemaining =
                                                    result.cooldownUntilMs -
                                                        System.currentTimeMillis()
                                            }
                                        }
                                    }
                                },
                            )
                        }
                        AuthMethod.VOLUME_DOWN -> {
                            Text(
                                stringResource(R.string.click_volume_to_unlock),
                                style = MaterialTheme.typography.bodyLarge,
                                textAlign = TextAlign.Center,
                            )
                        }
                        else -> {
                            // PIN Display
                            Row(
                                horizontalArrangement =
                                    Arrangement.spacedBy(
                                        Spacing.medium,
                                        Alignment.CenterHorizontally,
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.height(LayoutSize.pinIndicatorHeight),
                            ) {
                                repeat(6) { i ->
                                    val active = i < enteredPin.length
                                    Box(
                                        modifier =
                                            Modifier.size(LayoutSize.pinDot)
                                                .clip(CircleShape)
                                                .background(
                                                    if (active) MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.outlineVariant
                                                )
                                    )
                                }
                            }

                            // Numpad
                            val keys =
                                listOf(
                                    listOf("1", "2", "3"),
                                    listOf("4", "5", "6"),
                                    listOf("7", "8", "9"),
                                    listOf("DEL", "0", "OK"),
                                )

                            Column(verticalArrangement = Arrangement.spacedBy(Spacing.medium)) {
                                keys.forEach { row ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(Spacing.medium)
                                    ) {
                                        row.forEach { key ->
                                            NumpadKey(
                                                text = key,
                                                enabled = lockoutTimeRemaining <= 0,
                                                onClick = {
                                                    when (key) {
                                                        "DEL" ->
                                                            if (enteredPin.isNotEmpty())
                                                                enteredPin = enteredPin.dropLast(1)
                                                        "OK" ->
                                                            coroutineScope.launch {
                                                                val result =
                                                                    onValidatePin(enteredPin)
                                                                if (result.isValid)
                                                                    onUnlockSuccess()
                                                                else {
                                                                    isError = true
                                                                    enteredPin = ""
                                                                    if (
                                                                        result.cooldownUntilMs !=
                                                                            null
                                                                    ) {
                                                                        lockoutTimeRemaining =
                                                                            result.cooldownUntilMs -
                                                                                System
                                                                                    .currentTimeMillis()
                                                                    }
                                                                }
                                                            }
                                                        else ->
                                                            if (enteredPin.length < 6)
                                                                enteredPin += key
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

                if (!showMathChallenge) {
                    DialogActions {
                        TextButton(
                            onClick = {
                                mathNumbers = (10..30).random() to (10..30).random()
                                mathAnswer = ""
                                mathError = false
                                showMathChallenge = true
                            }
                        ) {
                            Text(stringResource(R.string.forgot_password))
                        }

                        TextButton(onClick = onCancel) {
                            Text(stringResource(R.string.cancel_button))
                        }
                    }
                }
            } // End of main Column
        }
    }
}

@Composable
fun AdultProofingChallenge(
    mathNumbers: Pair<Int, Int>,
    mathAnswer: String,
    onAnswerChange: (String) -> Unit,
    isError: Boolean,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.large),
    ) {
        DialogHeading(
            title = stringResource(R.string.adult_proofing_title),
            detail = stringResource(R.string.solve_math),
            icon = Icons.Default.Calculate,
        )
        Text(
            text =
                stringResource(
                    R.string.math_question_format,
                    mathNumbers.first,
                    mathNumbers.second,
                ),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Black,
        )

        OutlinedTextField(
            value = mathAnswer,
            label = { Text(stringResource(R.string.challenge_answer)) },
            onValueChange = onAnswerChange,
            modifier = Modifier.fillMaxWidth(),
            textStyle = MaterialTheme.typography.headlineSmall.copy(textAlign = TextAlign.Center),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            isError = isError,
            singleLine = true,
            supportingText =
                if (isError) {
                    { Text(stringResource(R.string.incorrect_answer)) }
                } else null,
        )

        DialogActions {
            TextButton(onClick = onCancel) {
                Text(stringResource(R.string.cancel_button))
            }
            Button(onClick = onConfirm) {
                Text(stringResource(R.string.ok_button))
            }
        }
    }
}

@Composable
private fun NumpadKey(text: String, enabled: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val (background, foreground) =
        when {
            !enabled -> colors.surfaceContainerHighest to colors.onSurfaceVariant
            text == "OK" -> colors.primary to colors.onPrimary
            text == "DEL" -> colors.secondaryContainer to colors.onSecondaryContainer
            else -> colors.surfaceContainerLowest to colors.onSurface
        }
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = background,
        contentColor = foreground,
        modifier = Modifier.size(LayoutSize.key),
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (text == "DEL") {
                Icon(Icons.AutoMirrored.Filled.Backspace, stringResource(R.string.del_button))
            } else {
                Text(
                    text = if (text == "OK") stringResource(R.string.ok_button) else text,
                    style =
                        if (text == "OK") MaterialTheme.typography.labelLarge
                        else MaterialTheme.typography.headlineSmall,
                )
            }
        }
    }
}
