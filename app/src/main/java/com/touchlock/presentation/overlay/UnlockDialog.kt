package com.touchlock.presentation.overlay

import android.content.Context
import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import com.touchlock.R
import com.touchlock.domain.model.AuthMethod
import com.touchlock.domain.model.PinValidationResult
import com.touchlock.presentation.components.PatternLock
import com.touchlock.presentation.theme.*
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.launch

@Composable
fun UnlockDialog(
    authMethod: com.touchlock.domain.model.AuthMethod = com.touchlock.domain.model.AuthMethod.PIN,
    onUnlockSuccess: () -> Unit,
    onCancel: () -> Unit,
    onValidatePin: suspend (String) -> PinValidationResult,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var enteredPin by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }
    var lockoutTimeRemaining by remember { mutableStateOf(0L) }
    var isFallbackToPin by remember { mutableStateOf(false) }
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

    val effectiveAuthMethod = authMethod

    // Focus requester to capture hardware keys
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Box(
        modifier =
            Modifier.fillMaxSize()
                .background(Color.Black.copy(alpha = 0.5f)) // Dim background
                .focusRequester(focusRequester)
                .focusable()
                .onKeyEvent { keyEvent ->
                    if (
                        effectiveAuthMethod == com.touchlock.domain.model.AuthMethod.VOLUME_DOWN &&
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
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
            shape = MaterialTheme.shapes.extraLarge,
            tonalElevation = Elevation.overlay,
            border =
                androidx.compose.foundation.BorderStroke(
                    Stroke.hairline,
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.1f),
                ),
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
                    // Header
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text =
                                when (effectiveAuthMethod) {
                                    com.touchlock.domain.model.AuthMethod.PIN ->
                                        stringResource(R.string.parent_pin_title)
                                    com.touchlock.domain.model.AuthMethod.PATTERN ->
                                        stringResource(R.string.unlock_pattern_title)
                                    com.touchlock.domain.model.AuthMethod.VOLUME_DOWN ->
                                        stringResource(R.string.volume_control_title)
                                },
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.auth_required),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    if (lockoutTimeRemaining > 0) {
                        val seconds = (lockoutTimeRemaining / 1000) % 60
                        val minutes = (lockoutTimeRemaining / 1000) / 60
                        Card(
                            colors =
                                CardDefaults.cardColors(
                                    containerColor =
                                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.1f)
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
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }

                    when (effectiveAuthMethod) {
                        com.touchlock.domain.model.AuthMethod.PATTERN -> {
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
                        com.touchlock.domain.model.AuthMethod.VOLUME_DOWN -> {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    Icons.AutoMirrored.Filled.VolumeDown,
                                    null,
                                    modifier = Modifier.size(LayoutSize.volumeHintIcon),
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(Modifier.height(Spacing.large))
                                Text(
                                    stringResource(R.string.click_volume_to_unlock),
                                    textAlign = TextAlign.Center,
                                )
                            }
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
                                            Modifier.size(
                                                    if (active) LayoutSize.pinDotFilled
                                                    else LayoutSize.pinDotEmpty
                                                )
                                                .clip(CircleShape)
                                                .background(
                                                    if (active) MaterialTheme.colorScheme.primary
                                                    else
                                                        MaterialTheme.colorScheme.outline.copy(
                                                            alpha = 0.2f
                                                        )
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
                    Spacer(Modifier.height(Spacing.small))
                    TextButton(
                        onClick = {
                            mathNumbers = (10..30).random() to (10..30).random()
                            mathAnswer = ""
                            mathError = false
                            showMathChallenge = true
                        }
                    ) {
                        Text(
                            stringResource(R.string.forgot_password),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                        )
                    }

                    Spacer(Modifier.height(Spacing.small))
                    TextButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.cancel_button), fontWeight = FontWeight.Bold)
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
        modifier = Modifier.padding(Spacing.large),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.large),
    ) {
        Icon(
            imageVector = Icons.Default.Calculate,
            contentDescription = null,
            modifier = Modifier.size(LayoutSize.feedbackIcon),
            tint = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = stringResource(R.string.adult_proofing_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = stringResource(R.string.solve_math),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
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
            onValueChange = onAnswerChange,
            modifier = Modifier.fillMaxWidth(),
            textStyle = MaterialTheme.typography.headlineSmall.copy(textAlign = TextAlign.Center),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            isError = isError,
            singleLine = true,
            colors =
                OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                ),
        )

        if (isError) {
            Text(
                stringResource(R.string.incorrect_answer),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.medium),
        ) {
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.weight(1f),
            ) {
                Text(stringResource(R.string.cancel_button))
            }
            Button(
                onClick = onConfirm,
                modifier = Modifier.weight(1f),
            ) {
                Text(stringResource(R.string.ok_button))
            }
        }
    }
}

@Composable
fun NumpadKey(text: String, enabled: Boolean, onClick: () -> Unit) {
    val isPrimary = text == "OK"
    val containerColor =
        if (isPrimary) MaterialTheme.colorScheme.primary
        else if (text == "DEL") MaterialTheme.colorScheme.surfaceVariant
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    val contentColor =
        if (isPrimary) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
        modifier = Modifier.size(LayoutSize.key),
        tonalElevation = if (isPrimary) Elevation.keypadAction else Dp.Zero,
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (text == "DEL") {
                Icon(Icons.AutoMirrored.Filled.Backspace, stringResource(R.string.del_button))
            } else {
                Text(
                    text =
                        when (text) {
                            "OK" -> stringResource(R.string.ok_button)
                            "DEL" -> stringResource(R.string.del_button)
                            else -> text
                        },
                    style =
                        if (text == "OK") MaterialTheme.typography.titleMedium
                        else MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
