package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp

// Dark-only by design: the app is built for studying at night on OLED screens, so the canvas is
// true black. Dynamic Color is not used because the monochrome ink + single cobalt accent is the
// brand; a light scheme would be added here, next to a light NoctisExtendedColors.
private val NoctisOledColorScheme = darkColorScheme(
    primary = NoctisPalette.Ink,
    onPrimary = NoctisPalette.Black,
    primaryContainer = NoctisPalette.CarbonMuted,
    onPrimaryContainer = NoctisPalette.Ink,
    secondary = NoctisPalette.Cobalt,
    onSecondary = NoctisPalette.Black,
    secondaryContainer = NoctisPalette.CobaltContainer,
    onSecondaryContainer = NoctisPalette.Cobalt,
    tertiary = NoctisPalette.Green,
    onTertiary = NoctisPalette.Black,
    tertiaryContainer = NoctisPalette.GreenContainer,
    onTertiaryContainer = NoctisPalette.Green,
    error = NoctisPalette.Red,
    onError = NoctisPalette.Black,
    errorContainer = NoctisPalette.RedContainer,
    onErrorContainer = NoctisPalette.Red,
    background = NoctisPalette.Black,
    onBackground = NoctisPalette.Ink,
    surface = NoctisPalette.Carbon,
    onSurface = NoctisPalette.Ink,
    surfaceVariant = NoctisPalette.CarbonMuted,
    onSurfaceVariant = NoctisPalette.InkMuted,
    surfaceContainerLowest = NoctisPalette.Black,
    surfaceContainerLow = NoctisPalette.Carbon,
    surfaceContainer = NoctisPalette.Carbon,
    surfaceContainerHigh = NoctisPalette.CarbonMuted,
    surfaceContainerHighest = NoctisPalette.CarbonElevated,
    // Snackbars: ink with black text, like the primary button. Unset, Material's lavender shows.
    inverseSurface = NoctisPalette.Ink,
    inverseOnSurface = NoctisPalette.Black,
    inversePrimary = NoctisPalette.CobaltBorder,
    // outline: control boundaries (3:1); outlineVariant: decorative hairlines.
    outline = NoctisPalette.InputOutline,
    outlineVariant = NoctisPalette.Hairline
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
    CompositionLocalProvider(LocalNoctisColors provides NoctisDarkExtendedColors) {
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
}
