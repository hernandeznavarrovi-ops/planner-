package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightPlannerColorScheme = lightColorScheme(
    primary = DustyRose,
    onPrimary = WarmWhite,
    primaryContainer = PastelPink,
    onPrimaryContainer = DeepDustyRose,
    secondary = WarmCaramel,
    onSecondary = WarmWhite,
    secondaryContainer = LightBeige,
    onSecondaryContainer = SoftBrown,
    tertiary = SageGreen,
    onTertiary = WarmWhite,
    tertiaryContainer = SoftSageBg,
    onTertiaryContainer = SoftBrown,
    background = CreamBackground,
    onBackground = SoftBrown,
    surface = WarmWhite,
    onSurface = SoftBrown,
    surfaceVariant = LightBeige,
    onSurfaceVariant = MutedBrown,
    surfaceContainerLowest = WarmWhite,
    surfaceContainerLow = CreamBackground,
    surfaceContainer = LightBeige,
    surfaceContainerHigh = SoftBeige,
    surfaceContainerHighest = PastelPink,
    outline = WarmOutline,
    outlineVariant = SoftOutlineVariant,
    error = RoseTerracotta,
    onError = WarmWhite,
    errorContainer = SoftRoseBg,
    onErrorContainer = DeepDustyRose
)

private val DarkPlannerColorScheme = darkColorScheme(
    primary = MauveRoseLight,
    onPrimary = EspressoBackground,
    primaryContainer = DeepDustyRose,
    onPrimaryContainer = PastelPink,
    secondary = WarmCaramel,
    onSecondary = EspressoBackground,
    secondaryContainer = EspressoSurfaceVariant,
    onSecondaryContainer = CreamTextLight,
    tertiary = SageGreen,
    onTertiary = EspressoBackground,
    background = EspressoBackground,
    onBackground = CreamTextLight,
    surface = EspressoSurface,
    onSurface = CreamTextLight,
    surfaceVariant = EspressoSurfaceVariant,
    onSurfaceVariant = WarmTaupeLight,
    surfaceContainerLowest = EspressoBackground,
    surfaceContainerLow = EspressoSurface,
    surfaceContainer = EspressoSurface,
    surfaceContainerHigh = EspressoSurfaceVariant,
    outline = MutedBrown,
    outlineVariant = EspressoSurfaceVariant,
    error = MauveRoseLight,
    onError = EspressoBackground
)

val PlannerShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun MyLifePlannerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkPlannerColorScheme else LightPlannerColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = PlannerShapes,
        content = content
    )
}
