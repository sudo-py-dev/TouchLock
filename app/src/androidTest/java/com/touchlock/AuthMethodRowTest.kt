package com.touchlock

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.touchlock.presentation.setup.AuthChip
import com.touchlock.presentation.setup.LanguageOption
import org.junit.Rule
import org.junit.Test

class AuthMethodRowTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun exposesSelectionAndRespondsToTap() {
        val selected = mutableStateOf(false)
        compose.setContent {
            MaterialTheme {
                AuthChip(
                    isSelected = selected.value,
                    icon = Icons.Default.Lock,
                    label = "PIN",
                    subLabel = "4-6 digits",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { selected.value = true },
                )
            }
        }

        val option = compose.onNodeWithText("PIN")
        option.assertIsNotSelected()
        option.assertHeightIsAtLeast(48.dp)
        option.performClick()
        option.assertIsSelected()
    }

    @Test
    fun languageOptionReportsSelectionAndMeetsTouchTarget() {
        val selected = mutableStateOf(false)
        compose.setContent {
            MaterialTheme {
                LanguageOption(
                    label = "עברית",
                    isSelected = selected.value,
                    onClick = { selected.value = true },
                )
            }
        }
        val option = compose.onNodeWithText("עברית")
        option.assertIsNotSelected()
        option.assertHeightIsAtLeast(48.dp)
        option.performClick()
        option.assertIsSelected()
    }
}
