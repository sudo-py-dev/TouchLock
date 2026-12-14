package com.touchlock.presentation.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.touchlock.R
import com.touchlock.presentation.components.GlassCard
import com.touchlock.presentation.components.GlassScaffold
import com.touchlock.presentation.components.TouchButton
import com.touchlock.presentation.components.TouchTextButton
import com.touchlock.presentation.icons.TouchLockIcons
import com.touchlock.presentation.theme.LocalTextColors
import com.touchlock.presentation.theme.Spacing

/** Shown before Android's accessibility settings. The lock does not require this service. */
@Composable
internal fun AccessibilityDisclosureScreen(onContinue: () -> Unit, onDismiss: () -> Unit) {
    val text = LocalTextColors.current
    GlassScaffold(title = stringResource(R.string.accessibility_disclosure_title)) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
        ) {
            SetupContentColumn {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        stringResource(R.string.accessibility_disclosure_body),
                        style = MaterialTheme.typography.bodyLarge,
                        color = text.primary,
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
                    TouchButton(
                        text = stringResource(R.string.accessibility_disclosure_continue),
                        icon = TouchLockIcons.AccessibilityNew,
                        onClick = onContinue,
                        prominent = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    TouchTextButton(
                        text = stringResource(R.string.accessibility_disclosure_dismiss),
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}
