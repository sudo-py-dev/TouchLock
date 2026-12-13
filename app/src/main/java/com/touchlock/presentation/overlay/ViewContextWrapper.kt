package com.touchlock.presentation.overlay

import android.view.View
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowInsetsCompat

data class InsetValues(val top: Dp, val bottom: Dp)

object ViewContextWrapper {
    fun getWindowInsets(view: View): InsetValues {
        val rootInsets =
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                view.rootWindowInsets
            } else {
                null
            }

        if (rootInsets == null) return InsetValues(0.dp, 0.dp)

        val insets = WindowInsetsCompat.toWindowInsetsCompat(rootInsets, view)
        val density = view.resources.displayMetrics.density

        val systemBars =
            insets.getInsets(
                WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.displayCutout()
            )
        val navBars = insets.getInsets(WindowInsetsCompat.Type.navigationBars())

        return InsetValues(
            top = (systemBars.top / density).dp,
            bottom = (navBars.bottom / density).dp,
        )
    }
}
