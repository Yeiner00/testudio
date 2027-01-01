package io.github.yeiner00.testudio.ui.theme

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
// brand; a light scheme would be added here, next to a light TestudioExtendedColors.
private val TestudioOledColorScheme = darkColorScheme(
    primary = TestudioPalette.Ink,
    onPrimary = TestudioPalette.Black,
    primaryContainer = TestudioPalette.CarbonMuted,
    onPrimaryContainer = TestudioPalette.Ink,
    secondary = TestudioPalette.Cobalt,
    onSecondary = TestudioPalette.Black,
    secondaryContainer = TestudioPalette.CobaltContainer,
    onSecondaryContainer = TestudioPalette.Cobalt,
    tertiary = TestudioPalette.Green,
    onTertiary = TestudioPalette.Black,
    tertiaryContainer = TestudioPalette.GreenContainer,
    onTertiaryContainer = TestudioPalette.Green,
    error = TestudioPalette.Red,
    onError = TestudioPalette.Black,
    errorContainer = TestudioPalette.RedContainer,
    onErrorContainer = TestudioPalette.Red,
    background = TestudioPalette.Black,
    onBackground = TestudioPalette.Ink,
    surface = TestudioPalette.Carbon,
    onSurface = TestudioPalette.Ink,
    surfaceVariant = TestudioPalette.CarbonMuted,
    onSurfaceVariant = TestudioPalette.InkMuted,
    surfaceContainerLowest = TestudioPalette.Black,
    surfaceContainerLow = TestudioPalette.Carbon,
    surfaceContainer = TestudioPalette.Carbon,
    surfaceContainerHigh = TestudioPalette.CarbonMuted,
    surfaceContainerHighest = TestudioPalette.CarbonElevated,
    // Snackbars: ink with black text, like the primary button. Unset, Material's lavender shows.
    inverseSurface = TestudioPalette.Ink,
    inverseOnSurface = TestudioPalette.Black,
    inversePrimary = TestudioPalette.CobaltBorder,
    // outline: control boundaries (3:1); outlineVariant: decorative hairlines.
    outline = TestudioPalette.InputOutline,
    outlineVariant = TestudioPalette.Hairline
)

val TestudioShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun TestudioTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalTestudioColors provides TestudioDarkExtendedColors) {
        MaterialTheme(
            colorScheme = TestudioOledColorScheme,
            // Material 3 Expressive motion: spring-based, slightly bouncy transitions for the
            // built-in components (dialogs, sheets, button shape morphs).
            motionScheme = MotionScheme.expressive(),
            typography = TestudioTypography,
            shapes = TestudioShapes,
            content = content
        )
    }
}
