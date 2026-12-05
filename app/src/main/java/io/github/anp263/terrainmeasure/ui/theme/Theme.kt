package io.github.anp263.terrainmeasure.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = GreenMain,
    onPrimary = Color.White,
    primaryContainer = GreenLight,
    onPrimaryContainer = GreenDark,
    secondary = Brown,
    onSecondary = Color.White,
    background = OffWhite,
    onBackground = Grey900,
    surface = Color.White,
    onSurface = Grey900,
    surfaceVariant = Color(0xFFE8F5E9),
    onSurfaceVariant = GreenDark,
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF81C784),
    onPrimary = GreenDark,
    primaryContainer = GreenMain,
    onPrimaryContainer = GreenLight,
    secondary = BrownLight,
    onSecondary = Color(0xFF3E2723),
    background = Color(0xFF121212),
    onBackground = Grey200,
    surface = Color(0xFF1E1E1E),
    onSurface = Grey200,
    surfaceVariant = Color(0xFF2E3B2E),
    onSurfaceVariant = GreenLight,
)

@Composable
fun TerrainMeasureTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = UbuntuTypography,
        content = content
    )
}