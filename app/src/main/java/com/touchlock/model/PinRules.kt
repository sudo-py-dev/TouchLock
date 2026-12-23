package com.touchlock.model

/** Accepted PIN lengths. The dialogs and the repository share these limits. */
internal object PinRules {
    const val MIN = 4
    const val MAX = 6

    val length = MIN..MAX
}
