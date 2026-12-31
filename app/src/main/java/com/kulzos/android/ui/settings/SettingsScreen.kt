package com.kulzos.android.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kulzos.android.data.local.ThemeMode
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Alignment

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
    ) {
        Text("ayarlar", style = MaterialTheme.typography.headlineSmall)
        Text(
            "kulzos resmi olmayan okuma istemcisi. içerik kulzos.com kaynağından gelir.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp, bottom = 20.dp),
        )
        Text("tema", style = MaterialTheme.typography.titleMedium)
        ThemeMode.entries.forEach { mode ->
            Row(
                modifier = Modifier
                    .selectable(
                        selected = settings.themeMode == mode,
                        onClick = { viewModel.setTheme(mode) },
                    )
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = settings.themeMode == mode, onClick = { viewModel.setTheme(mode) })
                Text(
                    when (mode) {
                        ThemeMode.SYSTEM -> "sistem"
                        ThemeMode.LIGHT -> "açık"
                        ThemeMode.DARK -> "koyu"
                    },
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
        Text("yazı boyutu", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 16.dp))
        Slider(
            value = settings.fontScale,
            onValueChange = viewModel::setFontScale,
            valueRange = 0.85f..1.45f,
        )
        Text("%.0f%%".format(settings.fontScale * 100), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
