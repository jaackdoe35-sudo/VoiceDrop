package com.jaackdoe.voicedrop.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val VoiceDropColors = lightColorScheme(
    primary = Color(0xFF2855B6),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE5FF),
    onPrimaryContainer = Color(0xFF001847),
    secondary = Color(0xFF53627E),
    onSecondary = Color.White,
    background = Color(0xFFF7F8FC),
    onBackground = Color(0xFF171B25),
    surface = Color.White,
    onSurface = Color(0xFF171B25),
    surfaceVariant = Color(0xFFEDF0F7),
    onSurfaceVariant = Color(0xFF485164),
    outline = Color(0xFF777F91)
)

@Composable
fun VoiceDropTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = VoiceDropColors,
        typography = Typography(),
        content = content
    )
}
