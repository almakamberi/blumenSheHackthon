package com.blumen.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** All colours live here. Change the palette in this one place. */
object BlumenColors {
    val Ink = Color(0xFF2E1A47)
    val Primary = Color(0xFF6B4BA8)
    val Soft = Color(0xFFB9A3E3)
    val Gold = Color(0xFFF2B84B)
    val Background = Color(0xFFF6F1FB)
    val Surface = Color(0xFFFFFFFF)
    val Muted = Color(0xFF5E4F78)
    val Line = Color(0xFFD9CFEA)
    /** Used only inside the alert flow. */
    val AlertRed = Color(0xFFC8352D)
}

@Composable
fun BlumenTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = BlumenColors.Primary,
            onPrimary = Color.White,
            secondary = BlumenColors.Gold,
            onSecondary = BlumenColors.Ink,
            background = BlumenColors.Background,
            onBackground = BlumenColors.Ink,
            surface = BlumenColors.Surface,
            onSurface = BlumenColors.Ink,
            error = BlumenColors.AlertRed,
            onError = Color.White,
            outline = BlumenColors.Line,
        ),
        content = content,
    )
}
