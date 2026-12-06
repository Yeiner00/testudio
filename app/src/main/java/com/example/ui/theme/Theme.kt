package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val NoctisOledColorScheme = darkColorScheme(
    primary = InkPrimary,
    onPrimary = BackgroundPaper,
    primaryContainer = SurfaceMuted,
    onPrimaryContainer = InkPrimary,
    secondary = CobaltAccent,
    onSecondary = BackgroundPaper,
    secondaryContainer = CobaltSoft,
    onSecondaryContainer = CobaltAccent,
    tertiary = CorrectGreen,
    onTertiary = BackgroundPaper,
    tertiaryContainer = CorrectGreenBg,
    onTertiaryContainer = CorrectGreen,
    error = WrongRed,
    onError = BackgroundPaper,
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
        colorScheme = NoctisOledColorScheme,
        // Material 3 Expressive motion: spring-based, slightly bouncy transitions for the
        // built-in components (dialogs, sheets, button shape morphs).
        motionScheme = MotionScheme.expressive(),
        typography = NoctisTypography,
        shapes = NoctisShapes,
        content = content
    )
}
