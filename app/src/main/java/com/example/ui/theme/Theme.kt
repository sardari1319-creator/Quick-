package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class ExtendedColors(
    val success: Color = AccentGreen,
    val warning: Color = AccentOrange,
    val danger: Color = AccentRed,
    val dangerButton: Color = DangerSurface,
    val info: Color = AccentCyan,
    val violet: Color = AccentPurple,
    val pink: Color = AccentPink,
    val borderSubtle: Color = MidnightBorder,
    val borderFocus: Color = AccentBlue,
    val cardElevated: Color = MidnightCardElevated,
    val inputSurface: Color = MidnightInput,
    val textMuted: Color = TextMuted,
    val headerSurface: Color = MidnightHeader
)

val LocalExtendedColors = staticCompositionLocalOf { ExtendedColors() }

private val MidnightDarkColorScheme = darkColorScheme(
    primary = AccentBlue,
    onPrimary = AccentBlueOn,
    primaryContainer = MidnightCardElevated,
    onPrimaryContainer = TextPrimary,
    secondary = AccentCyan,
    onSecondary = AccentBlueOn,
    secondaryContainer = Color(0xFF143554),
    onSecondaryContainer = TextPrimary,
    tertiary = AccentPurple,
    onTertiary = TextPrimary,
    tertiaryContainer = Color(0xFF2D255B),
    onTertiaryContainer = TextPrimary,
    background = MidnightBgDeep,
    onBackground = TextPrimary,
    surface = MidnightCard,
    onSurface = TextPrimary,
    surfaceVariant = MidnightCardElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = MidnightBgDeep,
    surfaceContainerLow = MidnightBgMid,
    surfaceContainer = MidnightCard,
    surfaceContainerHigh = MidnightCardElevated,
    surfaceContainerHighest = Color(0xFF22355D),
    outline = MidnightBorderBright,
    outlineVariant = MidnightBorder,
    error = AccentRed,
    onError = Color(0xFF2C060D),
    errorContainer = Color(0xFF4B1823),
    onErrorContainer = Color(0xFFFFD9DE)
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun PhotoLocationTheme(
    content: @Composable () -> Unit
) {
    val extendedColors = ExtendedColors()
    CompositionLocalProvider(LocalExtendedColors provides extendedColors) {
        MaterialTheme(
            colorScheme = MidnightDarkColorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}

object AppTheme {
    val extended: ExtendedColors
        @Composable
        get() = LocalExtendedColors.current
}
