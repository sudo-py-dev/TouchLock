package com.touchlock.presentation.overlay

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Numbers
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import com.touchlock.R
import com.touchlock.domain.model.AuthMethod
import com.touchlock.domain.model.PinValidationResult
import com.touchlock.presentation.components.DialogActions
import com.touchlock.presentation.components.DialogHeading
import com.touchlock.presentation.components.GlassSurface
import com.touchlock.presentation.components.GlassTone
import com.touchlock.presentation.components.Numpad
import com.touchlock.presentation.components.PatternLock
import com.touchlock.presentation.components.PinDots
import com.touchlock.presentation.components.ToneBanner
import com.touchlock.presentation.components.TouchTextButton
import com.touchlock.presentation.theme.LayoutSize
import com.touchlock.presentation.theme.LocalGlassColors
import com.touchlock.presentation.theme.Motion
import com.touchlock.presentation.theme.Spacing
import com.touchlock.presentation.theme.TouchLockShape
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val MinPinLength = 4
private const val MaxPinLength = 6
private const val MaxMathDigits = 2

@Composable
fun UnlockDialog(
    authMethod: AuthMethod = AuthMethod.PIN,
    onUnlockSuccess: () -> Unit,
    onCancel: () -> Unit,
    onValidatePin: suspend (String) -> PinValidationResult,
) {
    var enteredPin by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }
    var lockoutUntil by remember { mutableLongStateOf(0L) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showMathChallenge by remember { mutableStateOf(false) }
    var mathNumbers by remember { mutableStateOf(0 to 0) }
    var mathAnswer by remember { mutableStateOf("") }
    var mathError by remember { mutableStateOf(false) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }
    val shake = rememberShakeOffset(isError) { isError = false }
    val remaining = (lockoutUntil - now).coerceAtLeast(0L)
    val locked = remaining > 0L

    LaunchedEffect(lockoutUntil) {
        while (lockoutUntil > System.currentTimeMillis()) {
            now = System.currentTimeMillis()
            delay(Motion.tick.toLong())
        }
        now = System.currentTimeMillis()
    }

    LaunchedEffect(Unit) {
        delay(Motion.focusDelay.toLong())
        runCatching { focusRequester.requestFocus() }
    }

    fun apply(result: PinValidationResult, clearEntry: Boolean) {
        if (result.isValid) {
            onUnlockSuccess()
        } else {
            isError = true
            if (clearEntry) enteredPin = ""
            result.cooldownUntilMs?.let { deadline ->
                lockoutUntil = deadline
                now = System.currentTimeMillis()
            }
        }
    }

    Box(
        Modifier.fillMaxSize().focusRequester(focusRequester).focusable().onKeyEvent { event ->
            if (
                authMethod == AuthMethod.VOLUME_DOWN &&
                    event.key == Key.VolumeDown &&
                    event.type == KeyEventType.KeyDown
            ) {
                if (!locked) {
                    scope.launch {
                        apply(onValidatePin("voldn"), clearEntry = false)
                    }
                }
                true
            } else {
                false
            }
        }
    ) {
        Box(
            Modifier.matchParentSize().background(LocalGlassColors.current.scrim).pointerInput(
                Unit
            ) {
                detectTapGestures { onCancel() }
            }
        )
        Column(
            Modifier.align(Alignment.Center)
                .padding(Spacing.screen)
                .widthIn(max = LayoutSize.dialogMaxWidth)
                .fillMaxWidth()
                .offset { shake }
                .verticalScroll(rememberScrollState())
        ) {
            GlassSurface(
                modifier = Modifier.fillMaxWidth(),
                tone = GlassTone.Dialog,
                shape = TouchLockShape.xl,
            ) {
                Column(
                    Modifier.padding(Spacing.large),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.medium),
                ) {
                    if (showMathChallenge) {
                        AdultProofingChallenge(
                            mathNumbers = mathNumbers,
                            mathAnswer = mathAnswer,
                            isError = mathError,
                            onDigit = { digit ->
                                if (mathAnswer.length < MaxMathDigits) {
                                    mathAnswer += digit
                                    mathError = false
                                }
                            },
                            onDelete = {
                                if (mathAnswer.isNotEmpty()) mathAnswer = mathAnswer.dropLast(1)
                                mathError = false
                            },
                            onConfirm = {
                                val expected = mathNumbers.first + mathNumbers.second
                                if (mathAnswer == expected.toString()) {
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
                        if (locked) {
                            val seconds = (remaining / Motion.tick) % 60
                            val minutes = (remaining / Motion.tick) / 60
                            ToneBanner(
                                text =
                                    stringResource(
                                        R.string.too_many_attempts_formatted,
                                        minutes,
                                        seconds,
                                    ),
                                container = MaterialTheme.colorScheme.errorContainer,
                                content = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                        when (authMethod) {
                            AuthMethod.PATTERN ->
                                PatternLock(
                                    modifier =
                                        Modifier.widthIn(max = LayoutSize.patternUnlockSize)
                                            .fillMaxWidth(),
                                    isError = isError,
                                    contentDescription =
                                        stringResource(R.string.unlock_pattern_title),
                                    onPatternComplete = { nodes ->
                                        if (locked) return@PatternLock
                                        scope.launch {
                                            apply(
                                                onValidatePin(nodes.joinToString("")),
                                                clearEntry = false,
                                            )
                                        }
                                    },
                                )
                            AuthMethod.VOLUME_DOWN ->
                                Text(
                                    stringResource(R.string.click_volume_to_unlock),
                                    style = MaterialTheme.typography.bodyLarge,
                                    textAlign = TextAlign.Center,
                                )
                            else -> {
                                CompositionLocalProvider(
                                    LocalLayoutDirection provides LayoutDirection.Ltr
                                ) {
                                    PinDots(
                                        count = MaxPinLength,
                                        filled = enteredPin.length,
                                        isError = isError,
                                    )
                                }
                                Numpad(
                                    enabled = !locked,
                                    confirmEnabled = enteredPin.length >= MinPinLength,
                                    onDigit = { digit ->
                                        if (enteredPin.length < MaxPinLength) enteredPin += digit
                                    },
                                    onDelete = {
                                        if (enteredPin.isNotEmpty()) {
                                            enteredPin = enteredPin.dropLast(1)
                                        }
                                    },
                                    onConfirm = {
                                        scope.launch {
                                            apply(onValidatePin(enteredPin), clearEntry = true)
                                        }
                                    },
                                )
                            }
                        }
                        DialogActions {
                            TouchTextButton(
                                text = stringResource(R.string.forgot_password),
                                onClick = {
                                    mathNumbers = (10..30).random() to (10..30).random()
                                    mathAnswer = ""
                                    mathError = false
                                    showMathChallenge = true
                                },
                            )
                            TouchTextButton(
                                text = stringResource(R.string.cancel_button),
                                onClick = onCancel,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdultProofingChallenge(
    mathNumbers: Pair<Int, Int>,
    mathAnswer: String,
    isError: Boolean,
    onDigit: (String) -> Unit,
    onDelete: () -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth(),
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
            textAlign = TextAlign.Center,
        )
        Text(
            text = mathAnswer.ifEmpty { stringResource(R.string.challenge_answer) },
            style = MaterialTheme.typography.headlineSmall,
            color =
                if (mathAnswer.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        if (isError) {
            Text(
                stringResource(R.string.incorrect_answer),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
        }
        Numpad(
            enabled = true,
            confirmEnabled = mathAnswer.isNotEmpty(),
            onDigit = onDigit,
            onDelete = onDelete,
            onConfirm = onConfirm,
        )
        DialogActions {
            TouchTextButton(text = stringResource(R.string.cancel_button), onClick = onCancel)
        }
    }
}

@Composable
private fun rememberShakeOffset(trigger: Boolean, onFinished: () -> Unit): IntOffset {
    val anim = remember { Animatable(0f) }
    val amplitude = with(LocalDensity.current) { LayoutSize.shakeDistance.toPx() }
    val finished by rememberUpdatedState(onFinished)
    LaunchedEffect(trigger) {
        if (!trigger) return@LaunchedEffect
        anim.snapTo(0f)
        anim.animateTo(
            targetValue = 0f,
            animationSpec =
                keyframes {
                    durationMillis = Motion.shake
                    val steps = Motion.shakeFractions
                    val last = steps.lastIndex.coerceAtLeast(1)
                    steps.forEachIndexed { index, fraction ->
                        amplitude * fraction at (Motion.shake * index / last)
                    }
                },
        )
        finished()
    }
    return IntOffset(anim.value.roundToInt(), 0)
}
