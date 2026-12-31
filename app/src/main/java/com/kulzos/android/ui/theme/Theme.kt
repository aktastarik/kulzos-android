package com.kulzos.android.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import com.kulzos.android.data.settings.FontChoice
import com.kulzos.android.data.settings.LineSpacing
import com.kulzos.android.data.settings.ThemeMode
import com.kulzos.android.data.settings.UserSettings

data class ReaderTextStyle(
    val fontFamily: FontFamily,
    val fontSizeSp: Float,
    val lineHeightSp: Float,
)

val LocalReaderTextStyle = staticCompositionLocalOf {
    ReaderTextStyle(FontFamily.SansSerif, 17f, 26f)
}

private val LightColors = lightColorScheme(
    primary = Color(0xFF1B4D3E),
    onPrimary = Color(0xFFF7F3EA),
    secondary = Color(0xFF8A5A2B),
    background = Color(0xFFF7F4EE),
    surface = Color(0xFFFFFBF6),
    onBackground = Color(0xFF1C1A16),
    onSurface = Color(0xFF1C1A16),
    surfaceVariant = Color(0xFFE8E1D4),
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

private val SepiaColors = lightColorScheme(
    primary = Color(0xFF6B4F32),
    onPrimary = Color(0xFFFBF6EC),
    secondary = Color(0xFF8A6239),
    background = Color(0xFFF4ECD8),
    surface = Color(0xFFF8F1E1),
    onBackground = Color(0xFF5B4636),
    onSurface = Color(0xFF5B4636),
    surfaceVariant = Color(0xFFE7D9BE),
    onSurfaceVariant = Color(0xFF6E5846),
)

@Composable
fun KulzosTheme(
    settings: UserSettings,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val dark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT, ThemeMode.SEPIA -> false
        ThemeMode.DARK -> true
    }
    val context = LocalContext.current
    val colors = when (settings.themeMode) {
        ThemeMode.SEPIA -> SepiaColors
        else -> when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && dark -> dynamicDarkColorScheme(context)
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !dark -> dynamicLightColorScheme(context)
            dark -> DarkColors
            else -> LightColors
        }
    }
    val family = when (settings.fontChoice) {
        FontChoice.SANS -> FontFamily.SansSerif
        FontChoice.SERIF -> FontFamily.Serif
        FontChoice.MONO -> FontFamily.Monospace
    }
    val lineMultiplier = when (settings.lineSpacing) {
        LineSpacing.COMPACT -> 1.28f
        LineSpacing.NORMAL -> 1.48f
        LineSpacing.RELAXED -> 1.68f
    }
    val reader = ReaderTextStyle(
        fontFamily = family,
        fontSizeSp = 17f * settings.fontScale,
        lineHeightSp = 17f * settings.fontScale * lineMultiplier,
    )
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, fontScale = density.fontScale * settings.fontScale),
        LocalReaderTextStyle provides reader,
    ) {
        MaterialExpressiveTheme(
            colorScheme = colors,
            motionScheme = MotionScheme.expressive(),
            typography = kulzosTypography(family, lineMultiplier),
            content = content,
        )
    }
}

private fun kulzosTypography(family: FontFamily, lineMultiplier: Float): Typography {
    val base = TextStyle(
        fontFamily = family,
        lineHeightStyle = LineHeightStyle(
            alignment = LineHeightStyle.Alignment.Center,
            trim = LineHeightStyle.Trim.None,
        ),
    )
    fun body(size: Float, weight: FontWeight = FontWeight.Normal) = base.copy(
        fontSize = size.sp,
        lineHeight = (size * lineMultiplier).sp,
        fontWeight = weight,
        lineBreak = LineBreak.Paragraph,
    )
    fun heading(size: Float) = base.copy(
        fontSize = size.sp,
        lineHeight = (size * 1.25f).sp,
        fontWeight = FontWeight.SemiBold,
        lineBreak = LineBreak.Heading,
    )
    return Typography(
        displaySmall = heading(36f),
        headlineLarge = heading(32f),
        headlineMedium = heading(28f),
        headlineSmall = heading(24f),
        titleLarge = heading(22f),
        titleMedium = body(16f, FontWeight.Medium),
        titleSmall = body(14f, FontWeight.Medium),
        bodyLarge = body(17f),
        bodyMedium = body(15f),
        bodySmall = body(13f),
        labelLarge = body(14f, FontWeight.Medium),
        labelMedium = body(12f, FontWeight.Medium),
        labelSmall = body(11f, FontWeight.Medium),
    )
}
