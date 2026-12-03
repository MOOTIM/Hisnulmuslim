package com.hisnulmuslim.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.hisnulmuslim.app.data.ContentLanguage
import com.hisnulmuslim.app.data.ThemeMode
import com.hisnulmuslim.app.data.UserSettings
import com.hisnulmuslim.app.ui.theme.arabicTextStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: UserSettings,
    labels: Labels,
    onLanguage: (ContentLanguage) -> Unit,
    onTheme: (ThemeMode) -> Unit,
    onArabicScale: (Float) -> Unit,
    onShowTranslation: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text(labels.settings, style = MaterialTheme.typography.headlineMedium)

            Section(labels.language) {
                val options = ContentLanguage.entries
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    options.forEachIndexed { i, lang ->
                        SegmentedButton(
                            selected = settings.language == lang,
                            onClick = { onLanguage(lang) },
                            shape = SegmentedButtonDefaults.itemShape(i, options.size),
                        ) { Text(lang.label) }
                    }
                }
            }

            Section(labels.theme) {
                val options = listOf(
                    ThemeMode.DARK to labels.themeDark,
                    ThemeMode.LIGHT to labels.themeLight,
                    ThemeMode.SYSTEM to labels.themeAuto,
                )
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    options.forEachIndexed { i, (mode, text) ->
                        SegmentedButton(
                            selected = settings.themeMode == mode,
                            onClick = { onTheme(mode) },
                            shape = SegmentedButtonDefaults.itemShape(i, options.size),
                        ) { Text(text) }
                    }
                }
            }

            Section(labels.arabicSize) {
                Text(
                    "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                    style = arabicTextStyle(settings.arabicScale),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .card(RoundedCornerShape(20.dp), elevated = false)
                        .padding(16.dp),
                )
                Slider(
                    value = settings.arabicScale,
                    onValueChange = onArabicScale,
                    valueRange = 0.8f..1.8f,
                    steps = 9,
                )
            }

            if (settings.language != ContentLanguage.AR) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(labels.showTranslation, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Switch(checked = settings.showTranslation, onCheckedChange = onShowTranslation)
                }
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        content()
    }
}
