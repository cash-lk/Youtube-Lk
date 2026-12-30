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

private val YouTubeLkDarkColorScheme = darkColorScheme(
    primary = CrimsonRed,
    onPrimary = Color.White,
    primaryContainer = CrimsonSoftDark,
    onPrimaryContainer = Color(0xFFFFB3C1),
    secondary = Color(0xFFE4E4E7),
    onSecondary = Color(0xFF0A0A0B),
    secondaryContainer = ObsidianCardHigh,
    onSecondaryContainer = InkWhite,
    tertiary = StudioGold,
    onTertiary = Color(0xFF1A1200),
    tertiaryContainer = StudioAmberContainerDark,
    onTertiaryContainer = Color(0xFFFDE68A),
    background = ObsidianBg,
    onBackground = InkWhite,
    surface = ObsidianSurface,
    onSurface = InkWhite,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = InkMutedDark,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianCard,
    surfaceContainerHigh = ObsidianCardHigh,
    surfaceContainerHighest = Color(0xFF303036),
    outline = ObsidianBorder,
    outlineVariant = Color(0xFF232328),
    error = Color(0xFFFF5C77),
    onError = Color(0xFF2B0008),
    errorContainer = Color(0xFF42101A),
    onErrorContainer = Color(0xFFFFD6DC),
)

private val YouTubeLkLightColorScheme = lightColorScheme(
    primary = CrimsonRed,
    onPrimary = Color.White,
    primaryContainer = CrimsonSoftLight,
    onPrimaryContainer = CrimsonRedDeep,
    secondary = Color(0xFF18181B),
    onSecondary = Color.White,
    secondaryContainer = SoftGrayCardHigh,
    onSecondaryContainer = InkCharcoal,
    tertiary = Color(0xFFB45309),
    onTertiary = Color.White,
    tertiaryContainer = StudioAmberContainerLight,
    onTertiaryContainer = Color(0xFF78350F),
    background = PureWhiteBg,
    onBackground = InkCharcoal,
    surface = SoftGraySurface,
    onSurface = InkCharcoal,
    surfaceVariant = SoftGrayCardHigh,
    onSurfaceVariant = InkMutedLight,
    surfaceContainerLowest = PureWhiteBg,
    surfaceContainerLow = SoftGraySurface,
    surfaceContainer = SoftGrayCard,
    surfaceContainerHigh = SoftGrayCardHigh,
    surfaceContainerHighest = Color(0xFFE4E4EA),
    outline = LightBorder,
    outlineVariant = Color(0xFFECECF0),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
)

val YouTubeLkShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun YouTubeLkTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    isSinhala: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) YouTubeLkDarkColorScheme else YouTubeLkLightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = buildAppTypography(isSinhala = isSinhala),
        shapes = YouTubeLkShapes,
        content = content,
    )
}
