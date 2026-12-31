package com.kulzos.android.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.kulzos.android.data.local.ThemeMode

private val LightColors = lightColorScheme(
    primary = Color(0xFF18708E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE3EEF1),
    onPrimaryContainer = Color(0xFF15212A),
    secondary = Color(0xFF5A6A73),
    background = Color(0xFFFFFFFF),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFEEF1F3),
    onBackground = Color(0xFF15212A),
    onSurface = Color(0xFF15212A),
    outline = Color(0xFFE1E5E8),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF7FCBE0),
    onPrimary = Color(0xFF003544),
    primaryContainer = Color(0xFF1B3A46),
    onPrimaryContainer = Color(0xFFD5F1F8),
    secondary = Color(0xFFB2BABF),
    background = Color(0xFF111518),
    surface = Color(0xFF111518),
    surfaceVariant = Color(0xFF1C2328),
    onBackground = Color(0xFFE6EEF2),
    onSurface = Color(0xFFE6EEF2),
    outline = Color(0xFF3A454C),
)

@Composable
fun KulzosTheme(
    themeMode: ThemeMode,
    fontScale: Float,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val context = LocalContext.current
    val colors = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && dark -> dynamicDarkColorScheme(context)
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !dark -> dynamicLightColorScheme(context)
        dark -> DarkColors
        else -> LightColors
    }
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, fontScale = density.fontScale * fontScale),
    ) {
        MaterialTheme(colorScheme = colors, content = content)
    }
}
