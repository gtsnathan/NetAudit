package com.netaudit.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColors = darkColorScheme(
    primary = Color(0xFF4FD1A1),
    onPrimary = Color(0xFF00210F),
    secondary = Color(0xFF5BB8FF),
    onSecondary = Color(0xFF00223B),
    background = Color(0xFF0E1726),
    onBackground = Color(0xFFE6ECF5),
    surface = Color(0xFF16213A),
    onSurface = Color(0xFFE6ECF5),
    surfaceVariant = Color(0xFF1E2B49),
    onSurfaceVariant = Color(0xFFB9C4D6),
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF3A0000)
)

@Composable
fun NetAuditTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = DarkColors, content = content)
}
