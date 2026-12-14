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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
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
import com.touchlock.presentation.icons.TouchLockIcons
import com.touchlock.presentation.theme.LayoutSize
import com.touchlock.presentation.theme.LocalGlassColors
import com.touchlock.presentation.theme.LocalTextColors
import com.touchlock.presentation.theme.Motion
import com.touchlock.presentation.theme.Spacing
import com.touchlock.presentation.theme.TouchLockShape
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val MinPinLength = 4
private const val MaxPinLength = 6

@Composable
fun UnlockDialog(
    authMethod: AuthMethod = AuthMethod.PIN,
    recoveryAvailable: Boolean = false,
    recoveryEnabled: Boolean = true,
    onUnlockSuccess: () -> Unit,
    onCancel: () -> Unit,
    onRecover: () -> Unit = {},
    onValidatePin: suspend (String) -> PinValidationResult,
) {
    var enteredPin by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }
    var verifying by remember { mutableStateOf(false) }
    var lockoutUntil by remember { mutableLongStateOf(0L) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val scope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }
    val shake = rememberShakeOffset(isError) { isError = false }
    val remaining = (lockoutUntil - now).coerceAtLeast(0L)
    val locked = remaining > 0L
    val secretMethod = if (authMethod == AuthMethod.VOLUME_DOWN) AuthMethod.PIN else authMethod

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

    fun submit(secret: String, clearEntry: Boolean) {
        if (verifying || locked) return
        verifying = true
        scope.launch {
            val result = runCatching {
                onValidatePin(secret)
            }
                .getOrElse {
                    PinValidationResult(
                        isValid = false,
                        attemptsRemaining = 0,
                        cooldownUntilMs = null,
                    )
                }
            verifying = false
            apply(result, clearEntry)
        }
    }

    Box(Modifier.fillMaxSize().focusRequester(focusRequester).focusable()) {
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
                    DialogHeading(
                        title =
                            stringResource(
                                when (secretMethod) {
                                    AuthMethod.PATTERN -> R.string.unlock_pattern_title
                                    else -> R.string.parent_pin_title
                                }
                            ),
                        detail = stringResource(R.string.auth_required),
                        icon =
                            when (secretMethod) {
                                AuthMethod.PATTERN -> TouchLockIcons.Gesture
                                else -> TouchLockIcons.Numbers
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
                            content = LocalTextColors.current.error,
                        )
                    }
                    when (secretMethod) {
                        AuthMethod.PATTERN ->
                            PatternLock(
                                modifier =
                                    Modifier.widthIn(max = LayoutSize.patternUnlockSize)
                                        .fillMaxWidth(),
                                isError = isError,
                                contentDescription = stringResource(R.string.unlock_pattern_title),
                                onPatternComplete = { nodes ->
                                    if (locked || verifying) return@PatternLock
                                    submit(nodes.joinToString(""), clearEntry = false)
                                },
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
                                enabled = !locked && !verifying,
                                confirmEnabled = enteredPin.length >= MinPinLength && !verifying,
                                onDigit = { digit ->
                                    if (!verifying && enteredPin.length < MaxPinLength) {
                                        enteredPin += digit
                                    }
                                },
                                onDelete = {
                                    if (!verifying && enteredPin.isNotEmpty()) {
                                        enteredPin = enteredPin.dropLast(1)
                                    }
                                },
                                onConfirm = { submit(enteredPin, clearEntry = true) },
                            )
                        }
                    }
                    DialogActions {
                        if (recoveryAvailable && !locked && !verifying) {
                            TouchTextButton(
                                text = stringResource(R.string.forgot_password),
                                accent = true,
                                enabled = recoveryEnabled,
                                onClick = onRecover,
                            )
                        }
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
