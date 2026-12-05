package com.ventario.lir.ui.components

import androidx.compose.ui.graphics.Color
import com.ventario.lir.domain.Airline
import com.ventario.lir.ui.theme.VentarioColors

data class AirlineVisualStyle(
    val primaryColor: Color,
    val secondaryColor: Color,
    val shortBadge: String,
)

fun Airline.visualStyle(): AirlineVisualStyle = when (this) {
    Airline.DELTA -> AirlineVisualStyle(
        primaryColor = VentarioColors.DeltaRed,
        secondaryColor = Color(0xFF0B3B70),
        shortBadge = "DL",
    )
    Airline.KLM -> AirlineVisualStyle(
        primaryColor = VentarioColors.KlmCyan,
        secondaryColor = VentarioColors.CyanFullLock,
        shortBadge = "KL",
    )
    Airline.AIR_FRANCE -> AirlineVisualStyle(
        primaryColor = VentarioColors.AirFranceBlue,
        secondaryColor = VentarioColors.AirFranceRed,
        shortBadge = "AF",
    )
    Airline.AIR_CANADA -> AirlineVisualStyle(
        primaryColor = VentarioColors.AirCanadaRose,
        secondaryColor = VentarioColors.TextPrimary,
        shortBadge = "AC",
    )
    Airline.UNKNOWN -> AirlineVisualStyle(
        primaryColor = VentarioColors.UnknownSlate,
        secondaryColor = VentarioColors.TextMuted,
        shortBadge = "LIR",
    )
}
