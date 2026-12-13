package com.touchlock

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import com.touchlock.presentation.setup.SetupContentColumn
import org.junit.Rule
import org.junit.Test

class SetupLayoutTest {
    @get:Rule val compose = createComposeRule()

    @Test fun settingsFitCompactWindow() = verifyContentWidth(320, 288)

    @Test fun settingsAreCappedInWideWindow() = verifyContentWidth(840, 568)

    private fun verifyContentWidth(windowWidth: Int, expectedContentWidth: Int) {
        compose.setContent {
            MaterialTheme {
                SimulatedWindow(width = windowWidth) {
                    SetupContentColumn {
                        Box(Modifier.width(expectedContentWidth.dp * 2).testTag("settings-content"))
                    }
                }
            }
        }
        compose.onNodeWithTag("settings-content").assertWidthIsEqualTo(expectedContentWidth.dp)
    }
}

@androidx.compose.runtime.Composable
private fun SimulatedWindow(width: Int, content: @androidx.compose.runtime.Composable () -> Unit) {
    Layout(content = content) { measurables, constraints ->
        val child = measurables.single().measure(Constraints(maxWidth = width.dp.roundToPx()))
        layout(constraints.constrainWidth(child.width), child.height) { child.placeRelative(0, 0) }
    }
}
