package com.touchlock.presentation.setup

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.touchlock.R
import com.touchlock.presentation.components.DialogHeading
import com.touchlock.presentation.theme.Spacing
import com.touchlock.presentation.theme.settingsWidth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(versionName: String, onBack: () -> Unit) {
    var openDocument by remember { mutableStateOf<AboutDocument?>(null) }
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.about_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.navigate_back),
                        )
                    }
                },
                windowInsets = WindowInsets.statusBars.union(WindowInsets.displayCutout),
            )
        }
    ) { padding ->
        Column(
            modifier =
                Modifier.fillMaxSize()
                    .padding(padding)
                    .consumeWindowInsets(padding)
                    .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier.settingsWidth().padding(Spacing.large),
                verticalArrangement = Arrangement.spacedBy(Spacing.large),
            ) {
                Card(
                    colors =
                        CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        )
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(Spacing.extraLarge),
                        verticalArrangement = Arrangement.spacedBy(Spacing.large),
                    ) {
                        DialogHeading(
                            title = stringResource(R.string.app_name),
                            detail = stringResource(R.string.version_label, versionName),
                            icon = Icons.Default.Lock,
                        )
                        Text(
                            stringResource(R.string.about_description),
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                    AboutDocument.entries.forEachIndexed { index, document ->
                        if (index != 0) HorizontalDivider()
                        Surface(
                            onClick = { openDocument = document },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            ListItem(
                                headlineContent = { Text(stringResource(document.title)) },
                                leadingContent = { Icon(document.icon, contentDescription = null) },
                                trailingContent = {
                                    Icon(
                                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = null,
                                    )
                                },
                            )
                        }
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
    PRIVACY(R.string.privacy_policy_title, R.string.privacy_policy_content, Icons.Default.Shield),
    TERMS(
        R.string.terms_of_service_title,
        R.string.terms_of_service_content,
        Icons.Default.Description,
    ),
    LICENSES(R.string.licenses_title, R.string.apache_license_text, Icons.Default.Info),
}

@Composable
private fun InformationDialog(title: String, content: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Text(
                content,
                modifier = Modifier.verticalScroll(rememberScrollState()),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.close_button)) }
        },
    )
}
