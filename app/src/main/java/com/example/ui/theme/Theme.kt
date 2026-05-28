package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkMoodColorScheme = darkColorScheme(
    primary = NeonPurple,
    secondary = CyberBlue,
    tertiary = SweetPink,
    background = DeepMidnight,
    surface = CyberSlate,
    surfaceVariant = GlassyCard,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = Color.White,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    error = SoftCoral
)

@Composable
fun MoodSpaceTheme(
    darkTheme: Boolean = true, // Force Dark Theme default as requested!
    content: @Composable () -> Unit
) {
    // We enforce the customized DarkMoodColorScheme for maximum immersive futuristic vibe
    MaterialTheme(
        colorScheme = DarkMoodColorScheme,
        typography = Typography,
        content = content
    )
}
