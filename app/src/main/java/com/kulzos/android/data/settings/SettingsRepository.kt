package com.kulzos.android.data.settings

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.settingsStore by preferencesDataStore("kulzos_settings")

enum class ThemeMode { SYSTEM, LIGHT, DARK, SEPIA }

enum class FontChoice { SANS, SERIF, MONO }

enum class LineSpacing { COMPACT, NORMAL, RELAXED }

data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val fontScale: Float = 1.0f,
    val fontChoice: FontChoice = FontChoice.SANS,
    val lineSpacing: LineSpacing = LineSpacing.NORMAL,
)

@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val themeKey = stringPreferencesKey("theme")
    private val fontKey = floatPreferencesKey("font_scale")
    private val familyKey = stringPreferencesKey("font_family")
    private val lineKey = stringPreferencesKey("line_spacing")

    val settings: Flow<UserSettings> = context.settingsStore.data.map { prefs ->
        UserSettings(
            themeMode = prefs[themeKey].toEnum(ThemeMode.SYSTEM),
            fontScale = (prefs[fontKey] ?: 1.0f).coerceIn(0.85f, 1.55f),
            fontChoice = prefs[familyKey].toEnum(FontChoice.SANS),
            lineSpacing = prefs[lineKey].toEnum(LineSpacing.NORMAL),
        )
    }

    suspend fun setTheme(mode: ThemeMode) {
        context.settingsStore.edit { it[themeKey] = mode.name }
    }

    suspend fun setFontScale(scale: Float) {
        context.settingsStore.edit { it[fontKey] = scale.coerceIn(0.85f, 1.55f) }
    }

    suspend fun setFontChoice(choice: FontChoice) {
        context.settingsStore.edit { it[familyKey] = choice.name }
    }

    suspend fun setLineSpacing(spacing: LineSpacing) {
        context.settingsStore.edit { it[lineKey] = spacing.name }
    }
}

private inline fun <reified T : Enum<T>> String?.toEnum(fallback: T): T =
    this?.let { runCatching { enumValueOf<T>(it) }.getOrNull() } ?: fallback
