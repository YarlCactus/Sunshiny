package com.cactus.sunshiny.ui.theme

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

// ☀️ Palette claire : ambre, pêche, vert tendre
private val SchemaClair = lightColorScheme(
    primary = Color(0xFF8B5000),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDCBE),
    onPrimaryContainer = Color(0xFF2C1600),
    secondary = Color(0xFF6F5B40),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFADEBC),
    onSecondaryContainer = Color(0xFF271904),
    tertiary = Color(0xFF50643F),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD2EABB),
    onTertiaryContainer = Color(0xFF0E2004),
    background = Color(0xFFFFF8F4),
    onBackground = Color(0xFF221A13),
    surface = Color(0xFFFFF8F4),
    onSurface = Color(0xFF221A13),
    surfaceVariant = Color(0xFFF3DFD1),
    onSurfaceVariant = Color(0xFF51443A),
    outline = Color(0xFF84746A),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFF1E8),
    surfaceContainer = Color(0xFFFAEBE0),
    surfaceContainerHigh = Color(0xFFF4E5DB),
    surfaceContainerHighest = Color(0xFFEFE0D5),
)

// 🌙 Palette sombre : mêmes teintes, version nuit
private val SchemaSombre = darkColorScheme(
    primary = Color(0xFFFFB870),
    onPrimary = Color(0xFF4A2800),
    primaryContainer = Color(0xFF6A3C00),
    onPrimaryContainer = Color(0xFFFFDCBE),
    secondary = Color(0xFFDDC2A1),
    onSecondary = Color(0xFF3E2D16),
    secondaryContainer = Color(0xFF56432B),
    onSecondaryContainer = Color(0xFFFADEBC),
    tertiary = Color(0xFFB6CEA1),
    onTertiary = Color(0xFF223514),
    tertiaryContainer = Color(0xFF394C2A),
    onTertiaryContainer = Color(0xFFD2EABB),
    background = Color(0xFF19120C),
    onBackground = Color(0xFFEFE0D5),
    surface = Color(0xFF19120C),
    onSurface = Color(0xFFEFE0D5),
    surfaceVariant = Color(0xFF51443A),
    onSurfaceVariant = Color(0xFFD6C3B5),
    outline = Color(0xFF9E8E81),
    surfaceContainerLowest = Color(0xFF130D07),
    surfaceContainerLow = Color(0xFF221A13),
    surfaceContainer = Color(0xFF261E17),
    surfaceContainerHigh = Color(0xFF312821),
    surfaceContainerHighest = Color(0xFF3C332B),
)

@Composable
fun SunshinyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,      // false = NOS couleurs, pas celles du fond d'écran
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> SchemaSombre
        else -> SchemaClair
    }
    MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
