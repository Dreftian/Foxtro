package com.ventario.lir.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ventario.lir.domain.Airline
import com.ventario.lir.ui.theme.VentarioColors
import com.ventario.lir.ui.theme.VentarioOledTheme
import com.ventario.lir.ui.theme.VentarioTextStyles

private data class GseGuideSpec(
    val title: String,
    val badge: String,
    val accent: Color,
    val rules: String,
    val icon: @Composable () -> Unit,
)

private data class AirlineProfileSpec(
    val airline: Airline,
    val accent: Color,
    val format: String,
    val rampNote: String,
)

private data class LirCodeSpec(
    val code: String,
    val meaning: String,
    val accent: Color,
)

/**
 * Visual manual of GSE equipment, AKE cargo pairing rules, airline profiles, and LIR/SHC codes
 * verified against Talma / LAP Lima (LIM) ramp operations.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ManualGuideSection(
    modifier: Modifier = Modifier,
) {
    val gseSpecs = listOf(
        GseGuideSpec(
            title = "Porta-palets con todos los seguros",
            badge = "PLA + AKE/AKY CARGA",
            accent = VentarioColors.CyanFullLock,
            rules = "1 por cada PLA (media paleta de 60.4\") y 1 por cada par (2 u.) de AKE/AKY de carga. " +
                "Los seguros centrales abatibles traban ambos contenedores; si hay conteo impar, el último AKE ocupa 1 completo con alerta. " +
                "Los PMC/PAG completos no van en este equipo.",
            icon = { PalletDollyFullLocksIcon(modifier = Modifier.size(34.dp)) },
        ),
        GseGuideSpec(
            title = "Porta-palets estándar",
            badge = "PMC / PAG COMPLETOS",
            accent = VentarioColors.AmberAlert,
            rules = "1 por cada pallet completo PMC/PAG. Es el equipo base para pallets completos. " +
                "KLM/AF FULL DPL o 2DPL = 2 pallets completos equivalentes que van juntos en 1 dolly grande " +
                "(1 porta-palets estándar, no 2). PROHIBIDO para AKE/AKY de carga y para PLA: " +
                "ambos exigen porta-palets con todos los seguros.",
            icon = { PalletDollyStandardIcon(modifier = Modifier.size(34.dp)) },
        ),
        GseGuideSpec(
            title = "Dollys portacontenedores",
            badge = "EQUIPAJE · XFR · CORREO",
            accent = VentarioColors.EmeraldDolly,
            rules = "1 Dolly por cada AKE/AKY de equipaje (B, LCL, BB, BF, BT, BY), conexión (XFR) y correo (M, POSTALES, MAIL). " +
                "Los AKE con correo siempre suman a Dollys y se destacan con etiqueta MAIL / POSTALES.",
            icon = { ContainerDollyIcon(modifier = Modifier.size(34.dp)) },
        ),
        GseGuideSpec(
            title = "Carretas para el Bulk",
            badge = "BODEGA 5 / 50 / 51 / 52",
            accent = VentarioColors.RoseBulk,
            rules = "1 Carreta base cuando el compartimiento bulk tiene contenido distinto de NIL. " +
                "Agrupa STROLLER, sillas de ruedas (WCHR/WCMP), GB (por confirmar), DOC, INM MAIL y carga suelta. " +
                "Si mezcla equipaje con carga/correo/DOC, evaluar una 2.ª carreta de segregación.",
            icon = { BulkCartIcon(modifier = Modifier.size(34.dp)) },
        ),
    )

    val airlineSpecs = listOf(
        AirlineProfileSpec(
            airline = Airline.KLM,
            accent = VentarioColors.KlmCyan,
            format = "IATA CPM + LDM (Altéa FM)",
            rampNote = "Predominancia de pallets y AKEs de carga. Puede transportar ULDs del pool AFKL (matrículas AF). " +
                "FULL DPL = 2 pallets completos en 1 dolly grande.",
        ),
        AirlineProfileSpec(
            airline = Airline.AIR_FRANCE,
            accent = VentarioColors.AirFranceBlue,
            format = "IATA CPM + LDM (Altéa FM)",
            rampNote = "Predominancia de dollys de equipaje y correo (/M). Atención: /CX es carga express, no contenedor vacío (/X). " +
                "FULL DPL = 2 pallets completos en 1 dolly grande.",
        ),
        AirlineProfileSpec(
            airline = Airline.DELTA,
            accent = VentarioColors.DeltaRed,
            format = "CARGO BRD (>JLCC)",
            rampNote = "Usa - CARGA, - POSTALES (en Dolly), - LCL, - PRIO LCL, - XFR, WCHR y 50 /STROLLER con resumen inferior.",
        ),
        AirlineProfileSpec(
            airline = Airline.AIR_CANADA,
            accent = VentarioColors.AirCanadaRose,
            format = "Descarga de llegada (EDNO)",
            rampNote = "Diagrama FWD/AFT con pallets PLA/PMC [C], contenedores [B]/[BF PRIO] y Bulk 51 (GB, DOC, INM MAIL, BT INT).",
        ),
    )

    val codeSpecs = listOf(
        LirCodeSpec("AKE + C / CARGA", "2 AKE de carga = 1 porta-palets con todos los seguros", VentarioColors.CyanFullLock),
        LirCodeSpec("FULL DPL / 2DPL", "KLM/AF: 2 pallets completos equivalentes → 1 dolly grande (1 porta-palets estándar)", VentarioColors.CyanFullLock),
        LirCodeSpec("FR / LM / LB / LD / LG / PB / PD / PG / OB / OD / OG", "Delta: carga kg / correo kg / equipaje local, prioritario u offline. Una línea = un ULD.", VentarioColors.EmeraldDolly),
        LirCodeSpec("[C] / [B] / [BF]", "Air Canada: carga / equipaje / equipaje prioritario dentro del ULD.", VentarioColors.AirCanadaRose),
        LirCodeSpec("M / POSTALES", "Correo en AKE/AKY → se asigna en Dolly", VentarioColors.AmberAlert),
        LirCodeSpec("CX", "Carga express en CPM AF/KL; no confundir con X (vacío)", VentarioColors.CyanFullLock),
        LirCodeSpec("X (solo) / NIL", "X = ULD vacío; NIL/N = posición vacía (0 GSE)", VentarioColors.TextMuted),
        LirCodeSpec("LCL", "Equipaje local destino LIM (Delta)", VentarioColors.EmeraldDolly),
        LirCodeSpec("B / BB / BY / BC", "AF/KL: local, economy y business. El sufijo (0/1/2) es un subtipo, no una cantidad.", VentarioColors.EmeraldDolly),
        LirCodeSpec("E / COMAT", "Equipo extra de aerolínea; no es carga. En AKE/AKY sigue ocupando 1 dolly.", VentarioColors.TextMuted),
        LirCodeSpec("BF / PRIO / PB", "Equipaje prioritario (AF/KL BF, AC [BF], Delta PB/PD)", VentarioColors.VioletSpecial),
        LirCodeSpec("BT / BT2 / XFR", "Equipaje en conexión / transferencia", VentarioColors.CyanFullLock),
        LirCodeSpec("STROLLER", "Coche de bebé en bodega Bulk o puerta", VentarioColors.RoseBulk),
        LirCodeSpec("WCHR / WCMP", "Silla de ruedas asistida / manual", VentarioColors.VioletSpecial),
        LirCodeSpec("BKE / BIKE", "Bicicleta dentro de contenedor / bulk", VentarioColors.VioletSpecial),
        LirCodeSpec("CRT / PIL / XPH", "Cadena fría controlada / Pharma (+15 °C a +25 °C)", VentarioColors.CyanFullLock),
        LirCodeSpec("ICE / ELM / RNG", "Hielo seco / Litio / Gas DGR (revisión rampa)", VentarioColors.CriticalRed),
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SectionEyebrowHeader(title = "Manual visual GSE · Talma / LAP LIM")

        gseSpecs.forEach { spec ->
            OledCard(
                containerColor = VentarioColors.SurfaceDark,
                borderColor = spec.accent.copy(alpha = 0.35f),
                contentPadding = PaddingValues(14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(spec.accent.copy(alpha = 0.12f))
                            .border(1.dp, spec.accent.copy(alpha = 0.3f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        spec.icon()
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = spec.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = VentarioColors.TextPrimary,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        TelemetryBadge(text = spec.badge, accentColor = spec.accent)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = spec.rules,
                    style = MaterialTheme.typography.bodySmall,
                    color = VentarioColors.TextSecondary,
                )
            }
        }

        // Visual pairing rule card
        OledCard(
            containerColor = VentarioColors.SurfaceElevated,
            borderColor = VentarioColors.CyanFullLock.copy(alpha = 0.45f),
            contentPadding = PaddingValues(14.dp),
        ) {
            Text(
                text = "Regla de Emparejamiento AKE de Carga",
                style = MaterialTheme.typography.titleSmall,
                color = VentarioColors.CyanFullLock,
            )
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(VentarioColors.OledBlack)
                    .border(1.dp, VentarioColors.HairlineBright, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "12L + 12R (AKE Carga)",
                    style = VentarioTextStyles.MonoCode,
                    color = VentarioColors.TextPrimary,
                )
                Text(
                    text = "→ 1 Porta Palet c/ Seguros",
                    style = VentarioTextStyles.MonoCode,
                    color = VentarioColors.CyanFullLock,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Fórmula: estándar = 1 por PMC/PAG completo (FULL DPL = 2 pallets en 1 dolly grande); full-lock = 1 por PLA + ⌈AKE/AKY carga ÷ 2⌉. Si el número de AKE/AKY de carga es impar, el contenedor suelto ocupa 1 full-lock propio (1/2 ocupado) y dispara alerta explícita.",
                style = MaterialTheme.typography.bodySmall,
                color = VentarioColors.TextSecondary,
            )
        }

        Spacer(modifier = Modifier.height(4.dp))
        SectionEyebrowHeader(title = "Perfiles operativos por aerolínea")

        airlineSpecs.forEach { airline ->
            OledCard(
                containerColor = VentarioColors.SurfaceDark,
                borderColor = VentarioColors.Hairline,
                contentPadding = PaddingValues(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AirlineWordmark(airline = airline.airline, height = 13.dp)
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = airline.format,
                        style = VentarioTextStyles.MonoSmall,
                        color = VentarioColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = airline.rampNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = VentarioColors.TextSecondary,
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        SectionEyebrowHeader(title = "Diccionario de códigos LIR / SHC")

        OledCard(
            containerColor = VentarioColors.SurfaceDark,
            borderColor = VentarioColors.Hairline,
            contentPadding = PaddingValues(14.dp),
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                codeSpecs.forEach { item ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(VentarioColors.SurfaceElevated)
                            .border(1.dp, VentarioColors.HairlineSubtle, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            TelemetryBadge(
                                text = item.code,
                                accentColor = item.accent,
                                monospace = true,
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = item.meaning,
                            style = MaterialTheme.typography.bodySmall,
                            color = VentarioColors.TextSecondary,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = VentarioColors.Hairline)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Referencia verificada para operaciones de asistencia en tierra Talma / LAP — Aeropuerto Internacional Jorge Chávez (LIM).",
                style = MaterialTheme.typography.labelSmall,
                color = VentarioColors.TextDim,
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000)
@Composable
private fun ManualGuidePreview() {
    VentarioOledTheme {
        Column(
            modifier = Modifier
                .background(VentarioColors.OledBlack)
                .padding(16.dp),
        ) {
            ManualGuideSection()
        }
    }
}
