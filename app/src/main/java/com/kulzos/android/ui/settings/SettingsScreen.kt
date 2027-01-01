package com.kulzos.android.ui.settings

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.kulzos.android.data.auth.AuthRepository
import com.kulzos.android.data.settings.FontChoice
import com.kulzos.android.data.settings.LineSpacing
import com.kulzos.android.data.settings.SettingsRepository
import com.kulzos.android.data.settings.ThemeMode
import com.kulzos.android.data.settings.UserSettings
import com.kulzos.android.ui.theme.LocalReaderTextStyle
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: SettingsRepository,
    private val auth: AuthRepository,
) : ViewModel() {
    val session = auth.sessionState

    fun logout() {
        viewModelScope.launch { auth.logout() }
    }

    val settings: StateFlow<UserSettings> = repository.settings.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        UserSettings(),
    )

    fun setTheme(mode: ThemeMode) {
        viewModelScope.launch { repository.setTheme(mode) }
    }

    fun setFontScale(scale: Float) {
        viewModelScope.launch { repository.setFontScale(scale) }
    }

    fun setFontChoice(choice: FontChoice) {
        viewModelScope.launch { repository.setFontChoice(choice) }
    }

    fun setLineSpacing(spacing: LineSpacing) {
        viewModelScope.launch { repository.setLineSpacing(spacing) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: SettingsViewModel = hiltViewModel()) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val reader = LocalReaderTextStyle.current
    Column(Modifier.fillMaxSize()) {
        TopAppBar(title = { com.kulzos.android.ui.components.BrandTitle("ayarlar") })
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            Text("tema", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            ChipRow {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settings.themeMode == mode,
                        onClick = { viewModel.setTheme(mode) },
                        label = {
                            Text(
                                when (mode) {
                                    ThemeMode.SYSTEM -> "sistem"
                                    ThemeMode.LIGHT -> "açık"
                                    ThemeMode.DARK -> "koyu"
                                    ThemeMode.SEPIA -> "sepya"
                                },
                            )
                        },
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
            Text("yazı tipi", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            ChipRow {
                FontChoice.entries.forEach { choice ->
                    FilterChip(
                        selected = settings.fontChoice == choice,
                        onClick = { viewModel.setFontChoice(choice) },
                        label = {
                            Text(
                                when (choice) {
                                    FontChoice.SANS -> "sans"
                                    FontChoice.SERIF -> "serif"
                                    FontChoice.MONO -> "mono"
                                },
                            )
                        },
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
            Text("satır aralığı", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            ChipRow {
                LineSpacing.entries.forEach { spacing ->
                    FilterChip(
                        selected = settings.lineSpacing == spacing,
                        onClick = { viewModel.setLineSpacing(spacing) },
                        label = {
                            Text(
                                when (spacing) {
                                    LineSpacing.COMPACT -> "sıkı"
                                    LineSpacing.NORMAL -> "normal"
                                    LineSpacing.RELAXED -> "ferah"
                                },
                            )
                        },
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
            Text("yazı boyutu", style = MaterialTheme.typography.titleMedium)
            Slider(
                value = settings.fontScale,
                onValueChange = viewModel::setFontScale,
                valueRange = 0.85f..1.55f,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                "örnek girdi: sözlük okumak, uzun metni rahat satırlarla izlemektir.",
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = reader.fontFamily,
                    fontSize = MaterialTheme.typography.bodyLarge.fontSize,
                    lineHeight = MaterialTheme.typography.bodyLarge.lineHeight,
                ),
            )
            Spacer(Modifier.height(24.dp))
            Text(
                "bu uygulama kulzos.com için resmi olmayan bir okuma istemcisidir. içerik yazarlarına aittir.",
                style = MaterialTheme.typography.bodyMedium,
            )
            val session by viewModel.session.collectAsStateWithLifecycle()
            if (session.loggedIn) {
                Spacer(Modifier.height(16.dp))
                androidx.compose.material3.TextButton(onClick = viewModel::logout) { Text("çıkış yap") }
            }
        }
    }
}

@Composable
private fun ChipRow(content: @Composable () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        content()
    }
}
