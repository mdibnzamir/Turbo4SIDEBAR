package com.example.ui.theme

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
    primary = HyperCyan,
    onPrimary = Color(0xFF002438),
    primaryContainer = Color(0xFF0C3654),
    onPrimaryContainer = HyperCyanBright,
    secondary = TurboCrimson,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF4C141B),
    onSecondaryContainer = TurboCrimsonSoft,
    tertiary = MintEmerald,
    background = ObsidianBg,
    onBackground = TextPrimaryDark,
    surface = ObsidianSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = TextSecondaryDark,
    outline = ObsidianOutline
)

private val LightColorScheme = lightColorScheme(
    primary = HyperCyanDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD9F1FF),
    onPrimaryContainer = Color(0xFF002B42),
    secondary = TurboCrimson,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE4E6),
    onSecondaryContainer = Color(0xFF5A0B14),
    tertiary = Color(0xFF059669),
    background = FrostLightBg,
    onBackground = TextPrimaryLight,
    surface = FrostLightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = FrostLightSurfaceVariant,
    onSurfaceVariant = TextSecondaryLight,
    outline = FrostLightOutline
)

@Composable
fun TurboSideTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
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
