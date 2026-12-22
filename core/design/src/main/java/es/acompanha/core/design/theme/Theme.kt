package es.acompanha.core.design.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = DeepTeal,
    onPrimary = Color.White,
    primaryContainer = SoftTeal,
    onPrimaryContainer = Color.White,
    secondary = SoftTeal,
    onSecondary = Color.White,
    background = SoftCream,
    onBackground = Ink,
    surface = SurfaceWhite,
    onSurface = Ink,
    surfaceVariant = WarmSand,
    onSurfaceVariant = MutedInk,
    error = AlertCoral,
    onError = Color.White,
    outline = OutlineMuted,
)

private val DarkColors = darkColorScheme(
    primary = SoftTeal,
    onPrimary = Color.White,
    primaryContainer = DeepTeal,
    onPrimaryContainer = SoftCream,
    secondary = SoftTeal,
    onSecondary = Color.White,
    background = Color(0xFF121212),
    onBackground = SoftCream,
    surface = Color(0xFF1E1E1E),
    onSurface = SoftCream,
    surfaceVariant = Color(0xFF2A2A2A),
    onSurfaceVariant = WarmSand,
    error = AlertCoral,
    onError = Color.White,
    outline = OutlineMuted,
)

@Composable
fun AcompanhaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AcompanhaTypography,
        content = content,
    )
}
