package com.cau.lift.ui.home

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun MapScreenTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Color(0xFF116541), onPrimary = Color.White,
            primaryContainer = Color(0xFFE4F3EA), onPrimaryContainer = Color(0xFF164B32),
            secondaryContainer = Color(0xFFD3EADB), onSecondaryContainer = Color(0xFF164B32),
            background = Color(0xFFF6F8F6), surface = Color.White,
            onSurface = Color(0xFF19241F), onSurfaceVariant = Color(0xFF48554D),
            surfaceVariant = Color(0xFFEBEEEC), outline = Color(0xFF748379),
        ),
        typography = MaterialTheme.typography,
        content = content,
    )
}

