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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val ColorSurfaceLow = androidx.compose.ui.graphics.Color(0xFFF6F2EA)
private val ColorDarkTealOnPrimary = androidx.compose.ui.graphics.Color(0xFF062E27)
private val ColorDarkGoldOnSecondary = androidx.compose.ui.graphics.Color(0xFF3E2405)
private val ColorDarkSkyOnTertiary = androidx.compose.ui.graphics.Color(0xFF0B253A)
private val ColorDarkCoralOnError = androidx.compose.ui.graphics.Color(0xFF47120C)

private val LightColorScheme = lightColorScheme(
    primary = ForestTeal,
    onPrimary = PurePaper,
    primaryContainer = SageMist,
    onPrimaryContainer = SageInk,
    secondary = AmberOchre,
    onSecondary = PurePaper,
    secondaryContainer = AmberWash,
    onSecondaryContainer = AmberInk,
    tertiary = SlateBlue,
    onTertiary = PurePaper,
    tertiaryContainer = SlateWash,
    onTertiaryContainer = SlateInk,
    background = Parchment,
    onBackground = InkPrimary,
    surface = Parchment,
    onSurface = InkPrimary,
    surfaceVariant = Linen,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = PurePaper,
    surfaceContainerLow = ColorSurfaceLow,
    surfaceContainer = Linen,
    surfaceContainerHigh = WarmSand,
    surfaceContainerHighest = SoftHairline,
    outline = SoftHairline,
    outlineVariant = WarmSand,
    error = Terracotta,
    onError = PurePaper,
    errorContainer = TerracottaWash,
    onErrorContainer = TerracottaInk
)

private val DarkColorScheme = darkColorScheme(
    primary = MintTeal,
    onPrimary = ColorDarkTealOnPrimary,
    primaryContainer = MintTealContainer,
    onPrimaryContainer = MintTealOnContainer,
    secondary = WarmGold,
    onSecondary = ColorDarkGoldOnSecondary,
    secondaryContainer = WarmGoldContainer,
    onSecondaryContainer = WarmGoldOnContainer,
    tertiary = SoftSky,
    onTertiary = ColorDarkSkyOnTertiary,
    tertiaryContainer = SoftSkyContainer,
    onTertiaryContainer = SoftSkyOnContainer,
    background = NightSlate,
    onBackground = NightInk,
    surface = NightSlate,
    onSurface = NightInk,
    surfaceVariant = NightCard,
    onSurfaceVariant = NightInkMuted,
    surfaceContainerLowest = NightSlate,
    surfaceContainerLow = NightCard,
    surfaceContainer = NightCard,
    surfaceContainerHigh = NightElevated,
    surfaceContainerHighest = NightOutline,
    outline = NightOutline,
    outlineVariant = NightElevated,
    error = SoftCoral,
    onError = ColorDarkCoralOnError,
    errorContainer = SoftCoralContainer,
    onErrorContainer = SoftCoralOnContainer
)

val StudyPulseShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun StudyPulseTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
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
        typography = StudyPulseTypography,
        shapes = StudyPulseShapes,
        content = content
    )
}
