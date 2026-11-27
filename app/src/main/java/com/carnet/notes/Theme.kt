package com.carnet.notes

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF2A6F61),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDDEDE8),
    onPrimaryContainer = Color(0xFF17211E),
    background = Color(0xFFEEF2F0),
    onBackground = Color(0xFF17211E),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF17211E),
    surfaceVariant = Color(0xFFF1F5F3),
    onSurfaceVariant = Color(0xFF5B6B66),
    outline = Color(0xFFDCE3E0),
    error = Color(0xFFB3402F),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF6CC3AF),
    onPrimary = Color(0xFF0B1512),
    primaryContainer = Color(0xFF1E3731),
    onPrimaryContainer = Color(0xFFE7EEEB),
    background = Color(0xFF0F1513),
    onBackground = Color(0xFFE7EEEB),
    surface = Color(0xFF161E1C),
    onSurface = Color(0xFFE7EEEB),
    surfaceVariant = Color(0xFF1C2623),
    onSurfaceVariant = Color(0xFF93A59F),
    outline = Color(0xFF26332F),
    error = Color(0xFFF0836F),
)

@Composable
fun CarnetTheme(dark: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        content = content,
    )
}
