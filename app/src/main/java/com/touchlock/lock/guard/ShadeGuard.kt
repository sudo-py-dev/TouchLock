package com.touchlock.lock.guard

internal enum class ShadeAction {
    NONE,
    DISMISS_SHADE,
    BACK,
}

/**
 * Android 12 (API 31) can dismiss the shade without a key event. Older versions press Back.
 *
 * The volume panel is also a SystemUI window. Its class name is not a stable contract: a window
 * whose class contains "volume" is left alone, and any other package is ignored. A volume UI that
 * reports no class name, or a name without that word, is not recognized. On Android 12 and newer
 * the unrecognized case still only dismisses the shade. Nothing runs while device-credential the
 * phone unlock prompt is on screen.
 */
internal fun shadeAction(
    sdkInt: Int,
    packageName: CharSequence?,
    className: CharSequence?,
    phoneUnlockInProgress: Boolean,
): ShadeAction {
    if (phoneUnlockInProgress) return ShadeAction.NONE
    val pkg = packageName?.toString().orEmpty()
    if (pkg != SYSTEM_UI_PACKAGE) return ShadeAction.NONE
    if (isVolumePanel(className)) return ShadeAction.NONE
    if (sdkInt >= 31) return ShadeAction.DISMISS_SHADE
    return ShadeAction.BACK
}

internal fun isVolumePanel(className: CharSequence?): Boolean {
    val name = className?.toString().orEmpty()
    return name.contains("volume", ignoreCase = true)
}

private const val SYSTEM_UI_PACKAGE = "com.android.systemui"
