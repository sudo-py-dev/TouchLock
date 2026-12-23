package com.touchlock.presentation.setup

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.touchlock.R
import com.touchlock.domain.model.AppLanguage
import com.touchlock.presentation.components.DialogActions
import com.touchlock.presentation.components.GlassDialog
import com.touchlock.presentation.components.SectionHeader
import com.touchlock.presentation.components.SelectionRow
import com.touchlock.presentation.components.TouchTextButton
import com.touchlock.presentation.theme.Spacing

@Composable
fun LanguageSelectorDialog(
    onDismiss: () -> Unit,
    onLanguageSelected: (AppLanguage) -> Unit,
    currentLanguage: AppLanguage,
) {
    GlassDialog(onDismissRequest = onDismiss) {
        LanguageSelectorContent(
            onDismiss = onDismiss,
            onLanguageSelected = onLanguageSelected,
            currentLanguage = currentLanguage,
        )
    }
}

@Composable
internal fun LanguageSelectorContent(
    onDismiss: () -> Unit,
    onLanguageSelected: (AppLanguage) -> Unit,
    currentLanguage: AppLanguage,
) {
    SectionHeader(stringResource(R.string.change_language))
    Column(
        Modifier.fillMaxWidth().selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
    ) {
        LanguageOptionEntry.entries.forEach { option ->
            LanguageOption(
                label = stringResource(option.title),
                isSelected = currentLanguage == option.language,
                onClick = { onLanguageSelected(option.language) },
            )
        }
    }
    DialogActions {
        TouchTextButton(text = stringResource(R.string.cancel_button), onClick = onDismiss)
    }
}

private enum class LanguageOptionEntry(
    val language: AppLanguage,
    @StringRes val title: Int,
) {
    SYSTEM(AppLanguage.SYSTEM, R.string.lang_system),
    EN(AppLanguage.EN, R.string.lang_en),
    HE(AppLanguage.HE, R.string.lang_he),
    RU(AppLanguage.RU, R.string.lang_ru),
    HI(AppLanguage.HI, R.string.lang_hi),
}

@Composable
internal fun LanguageOption(label: String, isSelected: Boolean, onClick: () -> Unit) {
    SelectionRow(label = label, selected = isSelected, onClick = onClick)
}
