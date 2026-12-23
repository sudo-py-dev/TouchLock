package com.touchlock.unlock.pin

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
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
import com.touchlock.model.PinRules
import com.touchlock.model.PinValidationResult
import com.touchlock.ui.components.DialogActions
import com.touchlock.ui.components.DialogHeading
import com.touchlock.ui.components.DialogPanel
import com.touchlock.ui.components.PinDots
import com.touchlock.ui.components.ToneBanner
import com.touchlock.ui.components.TouchTextButton
import com.touchlock.ui.icons.TouchLockIcons
import com.touchlock.ui.theme.LayoutSize
import com.touchlock.ui.theme.LocalGlassColors
import com.touchlock.ui.theme.LocalTextColors
import com.touchlock.ui.theme.Motion
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun PinUnlockDialog(
    onUnlockSuccess: () -> Unit,
    onCancel: () -> Unit,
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

    fun apply(result: PinValidationResult) {
        if (result.isValid) {
            onUnlockSuccess()
        } else {
            isError = true
            enteredPin = ""
            result.cooldownUntilMs?.let { deadline ->
                lockoutUntil = deadline
                now = System.currentTimeMillis()
            }
        }
    }

    fun submit(pin: String) {
        if (verifying || locked) return
        verifying = true
        scope.launch {
            val result = runCatching {
                onValidatePin(pin)
            }
                .getOrElse {
                    PinValidationResult(
                        isValid = false,
                        attemptsRemaining = 0,
                        cooldownUntilMs = null,
                    )
                }
            verifying = false
            apply(result)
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
        DialogPanel(Modifier.align(Alignment.Center).offset { shake }) {
            DialogHeading(
                title = stringResource(R.string.parent_pin_title),
                detail = stringResource(R.string.auth_required),
                icon = TouchLockIcons.Numbers,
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
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                PinDots(
                    count = PinRules.MAX,
                    filled = enteredPin.length,
                    isError = isError,
                )
            }
            Numpad(
                enabled = !locked && !verifying,
                confirmEnabled = enteredPin.length >= PinRules.MIN && !verifying,
                onDigit = { digit ->
                    if (!verifying && enteredPin.length < PinRules.MAX) {
                        enteredPin += digit
                    }
                },
                onDelete = {
                    if (!verifying && enteredPin.isNotEmpty()) {
                        enteredPin = enteredPin.dropLast(1)
                    }
                },
                onConfirm = { submit(enteredPin) },
            )
            DialogActions {
                TouchTextButton(
                    text = stringResource(R.string.cancel_button),
                    onClick = onCancel,
                )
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
