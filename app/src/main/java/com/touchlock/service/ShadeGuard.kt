package com.touchlock.service

internal enum class ShadeAction {
    NONE,
    DISMISS_SHADE,
    BACK,
}

/**
 * Android 12 (API 31) can dismiss the shade without a key event. Older versions press Back, and
 * never for the volume panel or while device-credential recovery is on screen.
 */
internal fun shadeAction(
    sdkInt: Int,
    className: CharSequence?,
    recoveryInProgress: Boolean,
): ShadeAction {
    if (recoveryInProgress) return ShadeAction.NONE
    val name = className?.toString().orEmpty()
    if (name.contains("volume", ignoreCase = true)) return ShadeAction.NONE
    if (sdkInt >= 31) return ShadeAction.DISMISS_SHADE
    return ShadeAction.BACK
}
