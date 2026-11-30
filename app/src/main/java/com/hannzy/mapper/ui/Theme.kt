package com.hannzy.mapper.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Accent = Color(0xFF00E5A0)
val PanelColor = Color(0xEE161B22)

@Composable
fun HannzyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Accent,
            onPrimary = Color(0xFF00210F),
            background = Color(0xFF0E1116),
            surface = Color(0xFF161B22),
        ),
        content = content,
    )
}

