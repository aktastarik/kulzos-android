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
import com.kulzos.android.data.settings.ThemeMode

private val LightColors = lightColorScheme(
    primary = Color(0xFF1B4D3E),
    onPrimary = Color(0xFFF7F3EA),
    secondary = Color(0xFF8A5A2B),
    background = Color(0xFFF6F1E7),
    surface = Color(0xFFFFFBF4),
    onBackground = Color(0xFF1C1A16),
    onSurface = Color(0xFF1C1A16),
    surfaceVariant = Color(0xFFE7E0D2),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF8FCBB3),
    onPrimary = Color(0xFF0E241C),
    secondary = Color(0xFFE0B07A),
    background = Color(0xFF121614),
    surface = Color(0xFF1A201D),
    onBackground = Color(0xFFECE7DC),
    onSurface = Color(0xFFECE7DC),
    surfaceVariant = Color(0xFF2A332F),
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
