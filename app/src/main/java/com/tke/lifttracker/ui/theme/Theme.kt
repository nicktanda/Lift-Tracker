package com.tke.lifttracker.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * App theme.
 *
 * Light scheme → data-heavy screens (Tasks, Weekly Entry, Summary) so numbers
 * stay crisp under bright site lighting. Dark scheme is available for garage/
 * low-light scenarios but the default branding remains steel/light.
 *
 * [Palette.TkeRed] deliberately does NOT appear in the color scheme — it's
 * applied inline by components that represent overruns so theme changes can
 * never dim or recolor it away.
 */
private val LightScheme = lightColorScheme(
    primary = Palette.Steel900,
    onPrimary = Color.White,
    primaryContainer = Palette.Steel700,
    onPrimaryContainer = Color.White,
    secondary = Palette.Steel600,
    onSecondary = Color.White,
    tertiary = Palette.Steel500,
    background = Palette.SurfaceLight,
    onBackground = Palette.Ink,
    surface = Color.White,
    onSurface = Palette.Ink,
    surfaceVariant = Palette.SurfaceMid,
    onSurfaceVariant = Palette.InkMuted,
    outline = Palette.DividerLight,
    error = Palette.TkeRed,
    onError = Color.White
)

private val DarkScheme = darkColorScheme(
    primary = Palette.Steel800,
    onPrimary = Color.White,
    primaryContainer = Palette.Steel700,
    onPrimaryContainer = Color.White,
    secondary = Palette.Steel600,
    onSecondary = Color.White,
    tertiary = Palette.Steel500,
    background = Palette.Steel900,
    onBackground = Color.White,
    surface = Palette.Steel800,
    onSurface = Color.White,
    surfaceVariant = Palette.Steel700,
    onSurfaceVariant = Color(0xFFC6CDD5),
    outline = Palette.DividerDark,
    error = Palette.TkeRed,
    onError = Color.White
)

@Composable
fun LiftTrackerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkScheme else LightScheme
    MaterialTheme(
        colorScheme = colors,
        typography = LiftTypography,
        content = content
    )
}
