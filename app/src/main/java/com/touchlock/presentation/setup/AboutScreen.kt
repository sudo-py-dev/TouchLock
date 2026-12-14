package com.touchlock.presentation.setup

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.touchlock.R
import com.touchlock.presentation.components.DialogActions
import com.touchlock.presentation.components.DialogHeading
import com.touchlock.presentation.components.GlassCard
import com.touchlock.presentation.components.GlassDialog
import com.touchlock.presentation.components.GlassIconButton
import com.touchlock.presentation.components.GlassListRow
import com.touchlock.presentation.components.GlassScaffold
import com.touchlock.presentation.components.TouchTextButton
import com.touchlock.presentation.icons.TouchLockIcons
import com.touchlock.presentation.theme.LocalTextColors
import com.touchlock.presentation.theme.Spacing
import com.touchlock.presentation.theme.settingsWidth

@Composable
fun AboutScreen(versionName: String, onBack: () -> Unit) {
    var openDocument by remember { mutableStateOf<AboutDocument?>(null) }
    GlassScaffold(
        title = stringResource(R.string.about_title),
        navigation = {
            GlassIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.navigate_back),
                onClick = onBack,
            )
        },
    ) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier.settingsWidth().padding(Spacing.screen),
                verticalArrangement = Arrangement.spacedBy(Spacing.large),
            ) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(Spacing.large),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        DialogHeading(
                            title = stringResource(R.string.app_name),
                            detail = stringResource(R.string.version_label, versionName),
                            icon = Icons.Default.Lock,
                        )
                        Text(
                            stringResource(R.string.about_description),
                            style = MaterialTheme.typography.bodyLarge,
                            color = LocalTextColors.current.primary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(Spacing.none),
                    verticalArrangement = Arrangement.spacedBy(Spacing.none),
                ) {
                    AboutDocument.entries.forEach { document ->
                        GlassListRow(
                            title = stringResource(document.title),
                            icon = document.icon,
                            onClick = { openDocument = document },
                        )
                    }
                }
            }
        }
    }
    openDocument?.let { document ->
        InformationDialog(
            title = stringResource(document.title),
            content = stringResource(document.content),
            onDismiss = { openDocument = null },
        )
    }
}

private enum class AboutDocument(
    @StringRes val title: Int,
    @StringRes val content: Int,
    val icon: ImageVector,
) {
    PRIVACY(R.string.privacy_policy_title, R.string.privacy_policy_content, TouchLockIcons.Shield),
    TERMS(
        R.string.terms_of_service_title,
        R.string.terms_of_service_content,
        TouchLockIcons.Description,
    ),
    LICENSES(R.string.licenses_title, R.string.apache_license_text, Icons.Default.Info),
}

@Composable
private fun InformationDialog(title: String, content: String, onDismiss: () -> Unit) {
    GlassDialog(onDismissRequest = onDismiss) {
        val text = LocalTextColors.current
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            color = text.primary,
            textAlign = TextAlign.Start,
        )
        Text(
            content,
            style = MaterialTheme.typography.bodyMedium,
            color = text.primary,
            textAlign = TextAlign.Start,
            modifier = Modifier.fillMaxWidth(),
        )
        DialogActions {
            TouchTextButton(text = stringResource(R.string.close_button), onClick = onDismiss)
        }
    }
}
