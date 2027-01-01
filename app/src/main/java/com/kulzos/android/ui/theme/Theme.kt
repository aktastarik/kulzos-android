package com.kulzos.android.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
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

val BrandBlue = Color(0xFF5CA2BE)
val DarkAccent = Color(0xFF6CC3DF)
val DarkBg = Color(0xFF111518)

private val LightColors = lightColorScheme(
    primary = Color(0xFF17627D),
    onPrimary = Color.White,
    secondary = BrandBlue,
    background = Color(0xFFF7F4EE),
    surface = Color(0xFFFFFBF6),
    surfaceVariant = Color(0xFFE7EEF1),
    onBackground = Color(0xFF1C2428),
    onSurface = Color(0xFF1C2428),
    onSurfaceVariant = Color(0xFF5C6B73),
    outline = Color(0xFFD5DEE3),
)

private val DarkColors = darkColorScheme(
    primary = DarkAccent,
    onPrimary = Color(0xFF06222C),
    secondary = BrandBlue,
    background = DarkBg,
    surface = Color(0xFF1A2126),
    surfaceVariant = Color(0xFF222B31),
    onBackground = Color(0xFFE6EBEE),
    onSurface = Color(0xFFE6EBEE),
    onSurfaceVariant = Color(0xFF9BA9B1),
    outline = Color(0xFF2A3238),
)

private val SepiaColors = lightColorScheme(
    primary = Color(0xFF17627D),
    onPrimary = Color.White,
    secondary = BrandBlue,
    background = Color(0xFFF3EAD7),
    surface = Color(0xFFFAF3E3),
    surfaceVariant = Color(0xFFECE1C9),
    onBackground = Color(0xFF3B3124),
    onSurface = Color(0xFF3B3124),
    onSurfaceVariant = Color(0xFF7D6F59),
    outline = Color(0xFFE0D3B6),
)

@Composable
fun KulzosTheme(
    settings: UserSettings,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val colors = when (settings.themeMode) {
        ThemeMode.SEPIA -> SepiaColors
        ThemeMode.DARK -> DarkColors
        ThemeMode.LIGHT -> LightColors
        ThemeMode.SYSTEM -> if (systemDark) DarkColors else LightColors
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
    val reader = ReaderTextStyle(family, 17f * settings.fontScale, 17f * settings.fontScale * lineMultiplier)
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, fontScale = density.fontScale * settings.fontScale),
        LocalReaderTextStyle provides reader,
    ) {
        MaterialExpressiveTheme(
            colorScheme = colors,
            motionScheme = MotionScheme.expressive(),
            typography = Typography(
                headlineSmall = TextStyle(fontFamily = family, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp),
                titleLarge = TextStyle(fontFamily = family, fontWeight = FontWeight.Bold, fontSize = 22.sp),
                titleMedium = TextStyle(fontFamily = family, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 23.sp),
                bodyLarge = TextStyle(fontFamily = family, fontSize = 17.sp, lineHeight = (17f * lineMultiplier).sp),
                bodyMedium = TextStyle(fontFamily = family, fontSize = 15.sp, lineHeight = 22.sp),
                labelLarge = TextStyle(fontFamily = family, fontWeight = FontWeight.Bold, fontSize = 14.sp),
            ),
            content = content,
        )
    }
}
