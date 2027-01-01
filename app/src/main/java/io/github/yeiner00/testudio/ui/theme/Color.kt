package io.github.yeiner00.testudio.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Raw palette: pure OLED black canvas and carbon surfaces for comfortable night study.
 * Screens never read these directly; they read the semantic tokens below, which resolve through
 * the theme (Material color roles plus [TestudioExtendedColors]).
 */
internal object TestudioPalette {
    val Black = Color(0xFF000000)
    val Carbon = Color(0xFF0F1115)
    val CarbonMuted = Color(0xFF181B22)
    val CarbonElevated = Color(0xFF1E222B)

    val Hairline = Color(0xFF262A34)
    val HairlineStrong = Color(0xFF3A4150)
    /** 3.5:1 on Carbon: enough for a text field's boundary (WCAG 1.4.11 asks for 3:1). */
    val InputOutline = Color(0xFF626B7C)

    val Ink = Color(0xFFF8FAFC)
    val InkMuted = Color(0xFF94A3B8)

    val Cobalt = Color(0xFF60A5FA)
    val CobaltContainer = Color(0xFF101D33)
    val CobaltBorder = Color(0xFF2563EB)

    val Green = Color(0xFF4ADE80)
    val GreenContainer = Color(0xFF072115)
    val GreenBorder = Color(0xFF166534)

    val Red = Color(0xFFF87171)
    val RedContainer = Color(0xFF260B0E)
    val RedBorder = Color(0xFF991B1B)

    val Amber = Color(0xFFFBBF24)
    val AmberContainer = Color(0xFF241A06)
    val AmberBorder = Color(0xFF92400E)
}

/** Roles Material's color scheme has no slot for: borders of tinted states and the warning hue. */
@Immutable
data class TestudioExtendedColors(
    val hairlineStrong: Color,
    val accentBorder: Color,
    val correctBorder: Color,
    val wrongBorder: Color,
    val warning: Color,
    val warningContainer: Color,
    val warningBorder: Color
)

internal val TestudioDarkExtendedColors = TestudioExtendedColors(
    hairlineStrong = TestudioPalette.HairlineStrong,
    accentBorder = TestudioPalette.CobaltBorder,
    correctBorder = TestudioPalette.GreenBorder,
    wrongBorder = TestudioPalette.RedBorder,
    warning = TestudioPalette.Amber,
    warningContainer = TestudioPalette.AmberContainer,
    warningBorder = TestudioPalette.AmberBorder
)

val LocalTestudioColors = staticCompositionLocalOf { TestudioDarkExtendedColors }

// Semantic tokens. They keep the names the screens already use, but every one resolves through
// the active theme, so a new scheme (light, high contrast) only has to be defined in Theme.kt.

/** App canvas behind every screen. */
val BackgroundPaper: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.background
/** Cards, sheets, dialogs, menus. */
val SurfaceWhite: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.surface
/** Deck cards, badges, quiet fills inside a surface. */
val SurfaceMuted: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.surfaceVariant
/** Unfilled progress segments and other fills one step above [SurfaceMuted]. */
val SurfaceElevated: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.surfaceContainerHighest

/** Decorative hairlines: card edges, dividers. Not for control boundaries. */
val HairlineBorder: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.outlineVariant
/** Stronger decorative edge: deck cards, outlined buttons. */
val HairlineBorderStrong: Color @Composable @ReadOnlyComposable get() = LocalTestudioColors.current.hairlineStrong
/** Boundary of an unfocused text field. */
val InputBorder: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.outline

val InkPrimary: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.onSurface
val InkSecondary: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.onSurfaceVariant

/** The one accent: selection, active filters, focus. */
val CobaltAccent: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.secondary
val CobaltSoft: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.secondaryContainer
val CobaltBorder: Color @Composable @ReadOnlyComposable get() = LocalTestudioColors.current.accentBorder

val CorrectGreen: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.tertiary
val CorrectGreenBg: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.tertiaryContainer
val CorrectGreenBorder: Color @Composable @ReadOnlyComposable get() = LocalTestudioColors.current.correctBorder

val WrongRed: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.error
val WrongRedBg: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.errorContainer
val WrongRedBorder: Color @Composable @ReadOnlyComposable get() = LocalTestudioColors.current.wrongBorder

val WarningAmber: Color @Composable @ReadOnlyComposable get() = LocalTestudioColors.current.warning
val WarningAmberBg: Color @Composable @ReadOnlyComposable get() = LocalTestudioColors.current.warningContainer
val WarningAmberBorder: Color @Composable @ReadOnlyComposable get() = LocalTestudioColors.current.warningBorder
