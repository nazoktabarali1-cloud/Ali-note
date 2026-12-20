package com.note.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.note.app.data.AppThemeMode

private val LightColors = lightColorScheme(
    primary = Color(0xFF1E5AA8),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD6E4FF),
    onPrimaryContainer = Color(0xFF001B3E),
    secondary = Color(0xFF4F5D75),
    onSecondary = Color(0xFFFFFFFF),
    background = Color(0xFFF6F8FC),
    onBackground = Color(0xFF181C22),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF181C22),
    surfaceVariant = Color(0xFFE7ECF5),
    onSurfaceVariant = Color(0xFF444C59),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF)
)

private val PureBlackColors = darkColorScheme(
    primary = Color(0xFF64B5F6),
    onPrimary = Color(0xFF001D36),
    primaryContainer = Color(0xFF1A2A3F),
    onPrimaryContainer = Color(0xFFD6E9FF),
    secondary = Color(0xFFB0BEC5),
    onSecondary = Color(0xFF102027),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF2F5FA),
    surface = Color(0xFF000000),
    onSurface = Color(0xFFF2F5FA),
    surfaceVariant = Color(0xFF121212),
    onSurfaceVariant = Color(0xFFB8C0CC),
    outline = Color(0xFF333333),
    outlineVariant = Color(0xFF1F1F1F),
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF2B0000)
)

@Composable
fun NoteTheme(
    themeMode: AppThemeMode,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    MaterialTheme(
        colorScheme = if (isDark) PureBlackColors else LightColors,
        content = content
    )
}
