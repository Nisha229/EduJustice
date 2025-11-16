package com.example.edujusticeai.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = EduPrimaryDark,
    onPrimary = Color.White,
    secondary = EduHeaderDark,
    onSecondary = Color.White,
    tertiary = EduAccentDark,
    onTertiary = Color.Black,
    background = EduSurfaceDark,
    onBackground = EduOnDark,
    surface = EduSurfaceDark,
    onSurface = EduOnDark,
    surfaceVariant = EduSurfaceDark,
    onSurfaceVariant = EduOnDark,
    error = EduDangerDark,
    onError = Color.Black,
    outline = EduOutlineDark
)

private val LightColorScheme = lightColorScheme(
    primary = EduPrimary,
    onPrimary = Color.White,
    secondary = EduHeader,
    onSecondary = Color.White,
    tertiary = EduAccent,
    onTertiary = Color.White,
    background = EduPage,
    onBackground = EduOnSurfaceStrong,
    surface = EduSurface,
    onSurface = EduOnSurfaceStrong,
    surfaceVariant = EduCard,
    onSurfaceVariant = EduTextGray,
    error = EduDanger,
    onError = Color.White,
    outline = EduOutline
)

@Composable
fun EdujusticeTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = Shapes(
            extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(12),
            small = androidx.compose.foundation.shape.RoundedCornerShape(16),
            medium = androidx.compose.foundation.shape.RoundedCornerShape(16),
            large = androidx.compose.foundation.shape.RoundedCornerShape(20),
            extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(24)
        ),
        content = content
    )
}