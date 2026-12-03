package com.antihabit.launcher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val LauncherBackground = Color(0xFF0B0B0F)
val LauncherSurface = Color(0xFF14141B)
val LauncherSurfaceVariant = Color(0xFF1F1F28)
val LauncherText = Color(0xFFE8E8ED)
val LauncherTextDim = Color(0xFFB8B8C2)
val LauncherAccent = Color(0xFF8AB4FF)
val LauncherDanger = Color(0xFFFF5252)

private val DarkColors = darkColorScheme(
    primary = LauncherAccent,
    onPrimary = Color(0xFF0B1220),
    secondary = LauncherTextDim,
    onSecondary = LauncherBackground,
    background = LauncherBackground,
    onBackground = LauncherText,
    surface = LauncherSurface,
    onSurface = LauncherText,
    surfaceVariant = LauncherSurfaceVariant,
    onSurfaceVariant = LauncherTextDim,
    error = LauncherDanger,
    onError = Color(0xFF2A0000),
    outline = Color(0xFF3A3A46)
)

@Composable
fun AntiHabitTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColors,
        typography = Typography(),
        content = content
    )
}
