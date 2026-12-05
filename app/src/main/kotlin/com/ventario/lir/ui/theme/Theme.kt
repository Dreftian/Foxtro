package com.ventario.lir.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val VentarioDarkColorScheme = darkColorScheme(
    primary = VentarioColors.CyanFullLock,
    onPrimary = VentarioColors.OledBlack,
    primaryContainer = VentarioColors.CyanFullLockGlow,
    onPrimaryContainer = VentarioColors.CyanFullLock,
    secondary = VentarioColors.EmeraldDolly,
    onSecondary = VentarioColors.OledBlack,
    secondaryContainer = VentarioColors.EmeraldDollyGlow,
    onSecondaryContainer = VentarioColors.EmeraldDolly,
    tertiary = VentarioColors.AmberAlert,
    onTertiary = VentarioColors.OledBlack,
    tertiaryContainer = VentarioColors.AmberAlertGlow,
    onTertiaryContainer = VentarioColors.AmberAlert,
    error = VentarioColors.CriticalRed,
    onError = VentarioColors.TextPrimary,
    errorContainer = VentarioColors.CriticalRedGlow,
    onErrorContainer = VentarioColors.CriticalRed,
    background = VentarioColors.OledBlack,
    onBackground = VentarioColors.TextPrimary,
    surface = VentarioColors.OledBlack,
    onSurface = VentarioColors.TextPrimary,
    surfaceVariant = VentarioColors.SurfaceElevated,
    onSurfaceVariant = VentarioColors.TextSecondary,
    surfaceContainerLowest = VentarioColors.OledBlack,
    surfaceContainerLow = VentarioColors.SurfaceDark,
    surfaceContainer = VentarioColors.SurfaceElevated,
    surfaceContainerHigh = VentarioColors.SurfaceInteractive,
    surfaceContainerHighest = VentarioColors.SurfacePressed,
    outline = VentarioColors.HairlineBright,
    outlineVariant = VentarioColors.Hairline,
)

/**
 * Crisp deceleration easing for tactile transitions and bottom sheets.
 */
val VentarioEaseOut = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)

@Composable
fun VentarioOledTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = VentarioDarkColorScheme,
        typography = VentarioTypography,
        content = content,
    )
}
