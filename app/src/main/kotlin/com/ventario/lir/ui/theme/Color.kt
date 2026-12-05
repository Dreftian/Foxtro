package com.ventario.lir.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Pure OLED Black & high-contrast ramp telemetry palette.
 * Designed for night/tarmac legibility at LIM (Talma / LAP) with zero grey background bleed.
 */
object VentarioColors {
    // Pure OLED Canvas & Layered Surfaces
    val OledBlack = Color(0xFF000000)
    val SurfaceDark = Color(0xFF0A0E14)
    val SurfaceElevated = Color(0xFF101620)
    val SurfaceInteractive = Color(0xFF161F2E)
    val SurfacePressed = Color(0xFF1C273A)

    // Crisp 1.dp Hairline Borders
    val Hairline = Color(0xFF1F2937)
    val HairlineBright = Color(0xFF283548)
    val HairlineSubtle = Color(0xFF151C26)

    // Typography Hierarchy
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFFCBD5E1)
    val TextMuted = Color(0xFF94A3B8)
    val TextDim = Color(0xFF64748B)

    // Ramp Telemetry Accents
    val CyanFullLock = Color(0xFF38BDF8)         // Porta Palets c/ Todos los Seguros
    val CyanFullLockGlow = Color(0xFF0C2D42)
    val AmberAlert = Color(0xFFF59E0B)           // Correo / Postales, Estándar, Impar AKE
    val AmberAlertGlow = Color(0xFF362205)
    val EmeraldDolly = Color(0xFF10B981)         // Dollys de Maletas, Offline Listo
    val EmeraldDollyGlow = Color(0xFF062E22)
    val RoseBulk = Color(0xFFFB7185)             // Carretas Bulk, STROLLER
    val RoseBulkGlow = Color(0xFF3A0D18)
    val VioletSpecial = Color(0xFFA855F7)        // PRIO, WCHR, BKE, Special Handling
    val VioletSpecialGlow = Color(0xFF291142)
    val CriticalRed = Color(0xFFEF4444)          // Déficit crítico de seguros completos / DGR
    val CriticalRedGlow = Color(0xFF3B0B0B)

    // Airline Identity Colors
    val DeltaRed = Color(0xFFE31837)
    val KlmCyan = Color(0xFF00A1DE)
    val AirFranceBlue = Color(0xFF3B82F6)
    val AirFranceRed = Color(0xFFEF4444)
    val AirCanadaRose = Color(0xFFF43F5E)
    val UnknownSlate = Color(0xFF64748B)

    // Talma identity (Foxtro monogram)
    val TalmaGreen = Color(0xFF8CC63F)
    val TalmaNavy = Color(0xFF1B2E6B)
}
