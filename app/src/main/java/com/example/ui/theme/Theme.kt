package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class ThemePreference(val label: String) {
    SYSTEM("System Default"),
    LIGHT("Light Mode"),
    DARK("Dark Mode");

    companion object {
        fun fromRaw(raw: String?): ThemePreference =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

data class GrowSemanticColors(
    val positive: Color,
    val positiveContainer: Color,
    val negative: Color,
    val negativeContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val navyHeader: Color,
    val onNavyHeader: Color,
)

private val LightSemanticColors = GrowSemanticColors(
    positive = PositiveGreen,
    positiveContainer = PositiveGreenSoft,
    negative = NegativeRed,
    negativeContainer = NegativeRedSoft,
    info = InfoBlue,
    infoContainer = InfoBlueSoft,
    warning = WarningAmber,
    warningContainer = WarningAmberSoft,
    navyHeader = GrowNavy,
    onNavyHeader = PureWhite,
)

private val DarkSemanticColors = GrowSemanticColors(
    positive = PositiveGreenDark,
    positiveContainer = PositiveGreenSoftDark,
    negative = NegativeRedDark,
    negativeContainer = NegativeRedSoftDark,
    info = InfoBlueDark,
    infoContainer = InfoBlueSoftDark,
    warning = WarningAmberDark,
    warningContainer = WarningAmberSoftDark,
    navyHeader = GrowNavySurfaceHigh,
    onNavyHeader = Color(0xFFF8FAFC),
)

val LocalGrowColors = staticCompositionLocalOf { LightSemanticColors }

private val LightColors = lightColorScheme(
    primary = GrowOrange,
    onPrimary = PureWhite,
    primaryContainer = GrowOrangeContainer,
    onPrimaryContainer = Color(0xFF4A1800),
    secondary = GrowNavy,
    onSecondary = PureWhite,
    secondaryContainer = Color(0xFFE3E8F2),
    onSecondaryContainer = GrowNavy,
    tertiary = InfoBlue,
    onTertiary = PureWhite,
    background = SubtleGreyBg,
    onBackground = GrowBlack,
    surface = PureWhite,
    onSurface = GrowBlack,
    surfaceVariant = Color(0xFFEDF0F5),
    onSurfaceVariant = SubtleGreyText,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = Color(0xFFF9FAFC),
    surfaceContainer = Color(0xFFF2F4F8),
    surfaceContainerHigh = Color(0xFFECEFF4),
    surfaceContainerHighest = Color(0xFFE4E8EF),
    outline = SubtleGreyBorder,
    outlineVariant = Color(0xFFEAEEF4),
    error = NegativeRed,
    onError = PureWhite,
    errorContainer = NegativeRedSoft,
    onErrorContainer = Color(0xFF690005),
)

private val DarkColors = darkColorScheme(
    primary = GrowOrangeBright,
    onPrimary = Color(0xFF2B0E00),
    primaryContainer = GrowOrangeContainerDark,
    onPrimaryContainer = Color(0xFFFFDBC9),
    secondary = Color(0xFFCBD5E1),
    onSecondary = GrowNavy,
    secondaryContainer = GrowNavySurfaceHigh,
    onSecondaryContainer = Color(0xFFE2E8F0),
    tertiary = InfoBlueDark,
    onTertiary = Color(0xFF002359),
    background = GrowDeepBgDark,
    onBackground = Color(0xFFF8FAFC),
    surface = GrowNavySurface,
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = GrowNavySurfaceHigh,
    onSurfaceVariant = SubtleGreyDarkText,
    surfaceContainerLowest = Color(0xFF060A12),
    surfaceContainerLow = Color(0xFF0E1624),
    surfaceContainer = GrowNavySurface,
    surfaceContainerHigh = GrowNavySurfaceHigh,
    surfaceContainerHighest = Color(0xFF25344F),
    outline = SubtleGreyDarkBorder,
    outlineVariant = Color(0xFF1E2B42),
    error = NegativeRedDark,
    onError = Color(0xFF3E0005),
    errorContainer = NegativeRedSoftDark,
    onErrorContainer = Color(0xFFFFDAD6),
)

private val GrowShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

@Composable
fun GrowGroupTheme(
    themePreference: ThemePreference = ThemePreference.SYSTEM,
    content: @Composable () -> Unit,
) {
    val isDark = when (themePreference) {
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    }
    val colorScheme = if (isDark) DarkColors else LightColors
    val semantic = if (isDark) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(LocalGrowColors provides semantic) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = GrowTypography,
            shapes = GrowShapes,
            content = content
        )
    }
}
