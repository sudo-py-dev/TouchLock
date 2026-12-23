package com.touchlock.domain.model

/** Accepted lengths for an unlock secret. The dialogs and the repository share these limits. */
internal object SecretRules {
    const val PIN_MIN = 4
    const val PIN_MAX = 6
    const val PATTERN_MIN = 4
    const val PATTERN_MAX = 9

    val pinLength = PIN_MIN..PIN_MAX
    val patternLength = PATTERN_MIN..PATTERN_MAX
}
