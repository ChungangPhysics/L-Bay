package com.cau.lift.ui.home

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun MapScreenTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Color(0xFF0A305F), onPrimary = Color.White,
            primaryContainer = Color(0xFFE2EFFF),
            background = Color(0xFFF5F7FA), surface = Color.White,
            onSurface = Color(0xFF101B44), onSurfaceVariant = Color(0xFF596C86),
            surfaceVariant = Color(0xFFEDF3F9), outline = Color(0xFFCDDAEA),
        ),
        typography = MaterialTheme.typography,
        content = content,
    )
}

