package com.cau.lift.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = SkyBlue,
    onPrimary = NavyInk,
    primaryContainer = Color(0xFF284A72),
    onPrimaryContainer = PaleBlue,
    secondary = PaleBlue,
    onSecondary = NavyInk,
    secondaryContainer = Color(0xFF2C425D),
    onSecondaryContainer = PaleBlue,
    tertiary = Color(0xFFB4CCD9),
    onTertiary = NavyInk,
    tertiaryContainer = Color(0xFF314958),
    onTertiaryContainer = Color(0xFFD0E8F7),
    background = Color(0xFF121A27),
    onBackground = Color(0xFFE0E8F5),
    surface = Color(0xFF121A27),
    onSurface = Color(0xFFE0E8F5),
    surfaceContainerLow = Color(0xFF172234),
    surfaceContainer = Color(0xFF1D283A),
    surfaceContainerHigh = Color(0xFF263347),
    surfaceContainerHighest = Color(0xFF344358),
    surfaceVariant = Color(0xFF344358),
    onSurfaceVariant = Color(0xFFC3CFE1),
    outline = Color(0xFF8C9CB3),
    outlineVariant = Color(0xFF435168),
    inverseSurface = Color(0xFFE0E8F5),
    inverseOnSurface = NavyInk,
    inversePrimary = BlueAction,
)

private val LightColorScheme = lightColorScheme(
    primary = BlueAction,
    onPrimary = Color.White,
    primaryContainer = PaleBlue,
    onPrimaryContainer = NavyInk,
    secondary = Color(0xFF465F80),
    onSecondary = Color.White,
    secondaryContainer = PaleBlue,
    onSecondaryContainer = NavyInk,
    tertiary = Color(0xFF315F77),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD0E8F7),
    onTertiaryContainer = NavyInk,
    background = Color(0xFFF5F8FE),
    onBackground = NavyInk,
    surface = Color.White,
    onSurface = NavyInk,
    surfaceContainerLow = Color(0xFFF3F7FD),
    surfaceContainer = Color(0xFFEDF3FD),
    surfaceContainerHigh = Color(0xFFE8F0FC),
    surfaceContainerHighest = Color(0xFFE1EAF8),
    surfaceVariant = Color(0xFFE6EDF8),
    onSurfaceVariant = Color(0xFF43536B),
    outline = Color(0xFF6C7D96),
    outlineVariant = Color(0xFFC1CDDF),
    inverseSurface = Color(0xFF243247),
    inverseOnSurface = Color(0xFFE0E8F5),
    inversePrimary = SkyBlue,
)

@Composable
fun CAULiftTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
