package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val ProDarkColorScheme = darkColorScheme(
    primary = CyanPrimary,
    onPrimary = ProBgObsidian,
    primaryContainer = CyanContainer,
    onPrimaryContainer = ProTextPrimary,
    secondary = AiCoralAccent,
    onSecondary = ProBgObsidian,
    secondaryContainer = Color(0xFF431407),
    onSecondaryContainer = ProTextPrimary,
    tertiary = EmeraldOk,
    onTertiary = ProBgObsidian,
    background = ProBgObsidian,
    onBackground = ProTextPrimary,
    surface = ProSurfaceDark,
    onSurface = ProTextPrimary,
    surfaceVariant = ProSurfaceCard,
    onSurfaceVariant = ProTextSecondary,
    outline = ProBorderHairline,
    error = RoseError,
    errorContainer = RoseContainer,
    onError = ProBgObsidian,
    onErrorContainer = ProTextPrimary
)

val StudioShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun Studio2DTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ProDarkColorScheme,
        typography = StudioTypography,
        shapes = StudioShapes,
        content = content
    )
}
