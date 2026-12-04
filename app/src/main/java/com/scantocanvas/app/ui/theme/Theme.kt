package com.scantocanvas.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Ink = Color(0xFF1F4B5A)
private val InkDark = Color(0xFF062830)
private val Mist = Color(0xFFD3E7EF)
private val Clay = Color(0xFF8C4A2F)
private val Paper = Color(0xFFF6F4F0)
private val Night = Color(0xFF121413)
private val NightRaised = Color(0xFF1E201F)

private val LightColors = lightColorScheme(
    primary = Ink,
    onPrimary = Color.White,
    primaryContainer = Mist,
    onPrimaryContainer = InkDark,
    secondary = Clay,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFDBCF),
    onSecondaryContainer = Color(0xFF3A1608),
    background = Paper,
    onBackground = Color(0xFF1C1C19),
    surface = Paper,
    onSurface = Color(0xFF1C1C19),
    surfaceVariant = Color(0xFFE5E0D8),
    onSurfaceVariant = Color(0xFF44474A),
    error = Color(0xFFBA1A1A),
    outline = Color(0xFF72787A),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFB6D4E0),
    onPrimary = Color(0xFF003640),
    primaryContainer = Ink,
    onPrimaryContainer = Mist,
    secondary = Color(0xFFFFB59A),
    onSecondary = Color(0xFF5A2612),
    secondaryContainer = Color(0xFF6E3824),
    onSecondaryContainer = Color(0xFFFFDBCF),
    background = Night,
    onBackground = Color(0xFFE6E2DB),
    surface = Night,
    onSurface = Color(0xFFE6E2DB),
    surfaceVariant = NightRaised,
    onSurfaceVariant = Color(0xFFC4C7C8),
    error = Color(0xFFFFB4AB),
    outline = Color(0xFF8C9294),
)

private val AppTypography = Typography()

@Composable
fun ScanToCanvasTheme(
    dark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        typography = AppTypography,
        content = content,
    )
}
