package com.kopru.app.ui.theme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val KopruDarkColorScheme = darkColorScheme(
    primary = KopruSageLight, onPrimary = KopruTextPrimary,
    secondary = KopruGold, onSecondary = KopruBackground,
    background = KopruBackground, onBackground = KopruTextPrimary,
    surface = KopruSurface, onSurface = KopruTextPrimary,
    surfaceVariant = KopruSurfaceElevated, onSurfaceVariant = KopruTextSecondary,
    error = KopruError, onError = KopruTextPrimary
)
@Composable
fun KopruTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = KopruDarkColorScheme, typography = KopruTypography, content = content)
}
