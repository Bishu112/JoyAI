package com.skydive.ai.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColors = darkColorScheme(
    primary = Color(0xFF9B8CFF),
    onPrimary = Color(0xFF15101F),
    secondary = Color(0xFF7EE0C3),
    onSecondary = Color(0xFF0C1E18),
    tertiary = Color(0xFFFFC46B),
    background = Color(0xFF0E1116),
    onBackground = Color(0xFFE8EAF0),
    surface = Color(0xFF151A22),
    onSurface = Color(0xFFE8EAF0),
    surfaceVariant = Color(0xFF1F2632),
    onSurfaceVariant = Color(0xFF9AA4B5),
    error = Color(0xFFFF6B6B),
    secondaryContainer = Color(0xFF202A38),
    onSecondaryContainer = Color(0xFFC9D6E8),
)

@Composable
fun SkydiveTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = DarkColors, content = content)
}
