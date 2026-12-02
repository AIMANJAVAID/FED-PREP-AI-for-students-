package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class ThemePreference(val label: String) {
    DARK("Dark Navy"),
    LIGHT("Light Mode"),
    SYSTEM("Follow System")
}

private val DarkColorScheme = darkColorScheme(
    primary = RoyalBlueBright,
    onPrimary = CrispWhite,
    primaryContainer = HighNavyCard,
    onPrimaryContainer = SkyBlueSoft,
    secondary = SkyBlue,
    onSecondary = DeepNavyBg,
    secondaryContainer = ElevatedNavyCard,
    onSecondaryContainer = SkyBlueSoft,
    tertiary = SubtlePurple,
    onTertiary = CrispWhite,
    tertiaryContainer = Color(0xFF281C4D),
    onTertiaryContainer = SubtlePurpleSoft,
    background = DeepNavyBg,
    onBackground = CrispWhite,
    surface = MidnightNavySurface,
    onSurface = CrispWhite,
    surfaceVariant = ElevatedNavyCard,
    onSurfaceVariant = MutedSlateLight,
    surfaceContainerLowest = DeepNavyBg,
    surfaceContainerLow = MidnightNavySurface,
    surfaceContainer = ElevatedNavyCard,
    surfaceContainerHigh = HighNavyCard,
    outline = NavyOutline,
    outlineVariant = Color(0xFF1F3161),
    error = CoralError,
    onError = CrispWhite,
    errorContainer = CoralContainerDark,
    onErrorContainer = Color(0xFFFFB4C2)
)

private val LightColorScheme = lightColorScheme(
    primary = RoyalBlue,
    onPrimary = CrispWhite,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = Color(0xFF0284C7),
    onSecondary = CrispWhite,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF0C4A6E),
    tertiary = Color(0xFF7C3AED),
    onTertiary = CrispWhite,
    tertiaryContainer = Color(0xFFEDE9FE),
    onTertiaryContainer = Color(0xFF4C1D95),
    background = AlabasterBg,
    onBackground = DeepNavyText,
    surface = PureWhiteSurface,
    onSurface = DeepNavyText,
    surfaceVariant = SoftIceCard,
    onSurfaceVariant = SlateText,
    surfaceContainerLowest = PureWhiteSurface,
    surfaceContainerLow = AlabasterBg,
    surfaceContainer = SoftIceCard,
    surfaceContainerHigh = Color(0xFFDCE6F7),
    outline = LightOutline,
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFE11D48),
    onError = CrispWhite,
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFF881337)
)

val FedPrepShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FedPrepTheme(
    themePreference: ThemePreference = ThemePreference.DARK,
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themePreference) {
        ThemePreference.DARK -> true
        ThemePreference.LIGHT -> false
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (useDarkTheme) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !useDarkTheme
                isAppearanceLightNavigationBars = !useDarkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = FedPrepTypography,
        shapes = FedPrepShapes,
        content = content
    )
}
