package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val NoctisLightColorScheme = lightColorScheme(
    primary = InkPrimary,
    onPrimary = Color.White,
    primaryContainer = SurfaceMuted,
    onPrimaryContainer = InkPrimary,
    secondary = CobaltAccent,
    onSecondary = Color.White,
    secondaryContainer = CobaltSoft,
    onSecondaryContainer = CobaltAccent,
    tertiary = CorrectGreen,
    onTertiary = Color.White,
    tertiaryContainer = CorrectGreenBg,
    onTertiaryContainer = CorrectGreen,
    error = WrongRed,
    onError = Color.White,
    errorContainer = WrongRedBg,
    onErrorContainer = WrongRed,
    background = BackgroundPaper,
    onBackground = InkPrimary,
    surface = SurfaceWhite,
    onSurface = InkPrimary,
    surfaceVariant = SurfaceMuted,
    onSurfaceVariant = InkSecondary,
    outline = HairlineBorder,
    outlineVariant = HairlineBorderStrong
)

val NoctisShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun NoctisQuizTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = NoctisLightColorScheme,
        typography = NoctisTypography,
        shapes = NoctisShapes,
        content = content
    )
}
