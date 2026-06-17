package com.example.momentum.core.designsystem.theme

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

private val LightColorScheme = lightColorScheme(
    primary = MomentumTeal,
    onPrimary = Color.White,
    primaryContainer = MomentumMint,
    onPrimaryContainer = MomentumDeepTeal,
    secondary = MomentumCoral,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFDAD6),
    onSecondaryContainer = Color(0xFF410002),
    tertiary = MomentumSun,
    onTertiary = Color(0xFF3F2D00),
    background = MomentumCloud,
    onBackground = MomentumInk,
    surface = Color.White,
    onSurface = MomentumInk,
    surfaceVariant = Color(0xFFE1E7EA),
    outline = Color(0xFF6F797A),
)

private val DarkColorScheme = darkColorScheme(
    primary = MomentumDarkTeal,
    onPrimary = Color(0xFF003735),
    primaryContainer = MomentumDarkMint,
    onPrimaryContainer = Color(0xFFB7ECE8),
    secondary = MomentumDarkCoral,
    onSecondary = Color(0xFF68000A),
    tertiary = Color(0xFFFFD180),
    onTertiary = Color(0xFF3A2A00),
    background = Color(0xFF0B1113),
    onBackground = Color(0xFFE3E8EA),
    surface = MomentumDarkSurface,
    onSurface = Color(0xFFE3E8EA),
    surfaceVariant = Color(0xFF3F484A),
    outline = Color(0xFF899294),
)

@Composable
fun MomentumTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = MomentumTypography,
        shapes = MomentumShapes,
        content = content,
    )
}
