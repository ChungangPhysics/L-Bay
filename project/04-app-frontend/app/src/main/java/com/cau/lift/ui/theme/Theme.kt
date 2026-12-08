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
    primary = FreshGreen,
    onPrimary = DeepGreen,
    primaryContainer = FreshGreen,
    onPrimaryContainer = DeepGreen,
    secondary = PastelLime,
    onSecondary = DeepGreen,
    secondaryContainer = Color(0xFF344D32),
    onSecondaryContainer = PastelLime,
    tertiary = Color(0xFFACD6BF),
    onTertiary = DeepGreen,
    tertiaryContainer = Color(0xFF2C4F3F),
    onTertiaryContainer = Color(0xFFD2EFDD),
    background = Color(0xFF111A14),
    onBackground = Color(0xFFE1EBDF),
    surface = Color(0xFF111A14),
    onSurface = Color(0xFFE1EBDF),
    surfaceVariant = Color(0xFF354238),
    onSurfaceVariant = Color(0xFFC0CDBF),
    outline = Color(0xFF8B9B8B),
    outlineVariant = Color(0xFF424F44),
    inverseSurface = Color(0xFFE1EBDF),
    inverseOnSurface = DeepGreen,
    inversePrimary = GreenAction,
)

private val LightColorScheme = lightColorScheme(
    primary = GreenAction,
    onPrimary = Color.White,
    primaryContainer = FreshGreen,
    onPrimaryContainer = DeepGreen,
    secondary = Color(0xFF4C653D),
    onSecondary = Color.White,
    secondaryContainer = PastelLime,
    onSecondaryContainer = DeepGreen,
    tertiary = Color(0xFF39654F),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD2EFDD),
    onTertiaryContainer = DeepGreen,
    background = Color(0xFFF8FCF5),
    onBackground = DeepGreen,
    surface = Color(0xFFF8FCF5),
    onSurface = DeepGreen,
    surfaceVariant = Color(0xFFECF2E6),
    onSurfaceVariant = Color(0xFF48554A),
    outline = Color(0xFF758373),
    outlineVariant = Color(0xFFC5D1BE),
    inverseSurface = Color(0xFF253428),
    inverseOnSurface = Color(0xFFE1EBDF),
    inversePrimary = FreshGreen,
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
