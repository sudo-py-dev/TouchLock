package com.touchlock.presentation.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.touchlock.presentation.theme.Spacing
import com.touchlock.presentation.theme.settingsWidth

/** Scrolling settings page. Every setup screen puts its content in this. */
@Composable
internal fun SetupPage(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SetupContentColumn(content)
    }
}

@Composable
internal fun SetupContentColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.settingsWidth().padding(Spacing.screen),
        verticalArrangement = Arrangement.spacedBy(Spacing.large),
        content = content,
    )
}
