package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.data.prefs.ThemeMode

private val NoorLightColorScheme = lightColorScheme(
    primary = NoorEmerald,
    onPrimary = Color.White,
    primaryContainer = NoorEmeraldSoft,
    onPrimaryContainer = NoorEmeraldDark,
    secondary = NoorGoldDarkText,
    onSecondary = Color.White,
    secondaryContainer = NoorGoldSoft,
    onSecondaryContainer = NoorGoldDarkText,
    tertiary = NoorGold,
    onTertiary = NoorInk,
    background = NoorCreamBg,
    onBackground = NoorInk,
    surface = NoorCardLight,
    onSurface = NoorInk,
    surfaceVariant = Color(0xFFF1ECE3),
    onSurfaceVariant = NoorInkSecondary,
    outline = Color(0xFFCBC1B2),
    outlineVariant = NoorDividerLight,
    error = NoorErrorLight,
    onError = Color.White,
    errorContainer = NoorErrorSoftLight,
    onErrorContainer = NoorErrorLight
)

private val NoorDarkColorScheme = darkColorScheme(
    primary = NoorNightAccent,
    onPrimary = Color(0xFF062520),
    primaryContainer = NoorNightAccentSoft,
    onPrimaryContainer = Color(0xFFCFF2EC),
    secondary = NoorNightGold,
    onSecondary = Color(0xFF2B1C00),
    secondaryContainer = Color(0xFF332914),
    onSecondaryContainer = NoorNightGold,
    tertiary = NoorNightGold,
    onTertiary = NoorNightBg,
    background = NoorNightBg,
    onBackground = NoorNightText,
    surface = NoorNightCard,
    onSurface = NoorNightText,
    surfaceVariant = NoorNightCardElevated,
    onSurfaceVariant = NoorNightTextSecondary,
    outline = Color(0xFF3A4E56),
    outlineVariant = NoorDividerDark,
    error = NoorErrorDark,
    onError = Color(0xFF3B0907),
    errorContainer = NoorErrorSoftDark,
    onErrorContainer = NoorErrorDark
)

val NoorAyahShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun NoorAyahTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (darkTheme) NoorDarkColorScheme else NoorLightColorScheme

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NoorAyahTypography,
            shapes = NoorAyahShapes,
            content = content
        )
    }
}
