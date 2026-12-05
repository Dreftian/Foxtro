package com.ventario.lir.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ventario.lir.domain.Airline
import com.ventario.lir.ui.theme.VentarioColors
import com.ventario.lir.ui.theme.VentarioTextStyles

data class SampleFlightPill(
    val id: String,
    val flightCode: String,
    val airline: Airline,
    val hint: String,
)

val DefaultSampleFlights = listOf(
    SampleFlightPill("AC0088", "AC0088", Airline.AIR_CANADA, "Offload PDF"),
    SampleFlightPill("KL743", "KL743", Airline.KLM, "CPM carga"),
    SampleFlightPill("AF500", "AF500", Airline.AIR_FRANCE, "CPM dollys"),
    SampleFlightPill("DL0151", "DL0151", Airline.DELTA, "CARGO BRD"),
)

/**
 * Welcome-state import deck: four equal capture actions plus the four verified offline flights.
 */
@Composable
fun AnalyzerInputDeck(
    isProcessing: Boolean,
    onCaptureCamera: () -> Unit,
    onPickGallery: () -> Unit,
    onPickDocument: () -> Unit,
    onOpenPasteDialog: () -> Unit,
    onSelectSample: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        FoxtroSectionHeader(
            title = "Importar documento",
            trailing = {
                if (isProcessing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = VentarioColors.CyanFullLock,
                    )
                } else {
                    Text(
                        text = "PDF · Foto · Texto",
                        style = MaterialTheme.typography.labelSmall,
                        color = VentarioColors.TextDim,
                    )
                }
            },
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ImportActionTile(
                title = "Cámara",
                subtitle = "OCR offline",
                icon = Icons.Rounded.CameraAlt,
                accent = VentarioColors.CyanFullLock,
                enabled = !isProcessing,
                onClick = onCaptureCamera,
                modifier = Modifier.weight(1f),
            )
            ImportActionTile(
                title = "Galería",
                subtitle = "Imagen",
                icon = Icons.Rounded.PhotoLibrary,
                accent = VentarioColors.EmeraldDolly,
                enabled = !isProcessing,
                onClick = onPickGallery,
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ImportActionTile(
                title = "PDF / TXT",
                subtitle = "Offload",
                icon = Icons.Rounded.PictureAsPdf,
                accent = VentarioColors.AmberAlert,
                enabled = !isProcessing,
                onClick = onPickDocument,
                modifier = Modifier.weight(1f),
            )
            ImportActionTile(
                title = "Pegar",
                subtitle = "CPM · LDM",
                icon = Icons.Rounded.ContentPaste,
                accent = VentarioColors.VioletSpecial,
                enabled = !isProcessing,
                onClick = onOpenPasteDialog,
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(modifier = Modifier.height(2.dp))

        FoxtroSectionHeader(
            title = "Vuelos de prueba",
            trailing = {
                Text(
                    text = "1 toque",
                    style = MaterialTheme.typography.labelSmall,
                    color = VentarioColors.TextDim,
                )
            },
        )

        DefaultSampleFlights.chunked(2).forEach { sampleRow ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                sampleRow.forEach { sample ->
                    SampleFlightChip(
                        sample = sample,
                        enabled = !isProcessing,
                        onClick = { onSelectSample(sample.id) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (sampleRow.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ImportActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.height(56.dp),
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = if (enabled) 0.06f else 0.03f),
        border = BorderStroke(1.dp, accent.copy(alpha = if (enabled) 0.32f else 0.14f)),
        onClick = onClick,
        enabled = enabled,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = if (enabled) 0.14f else 0.06f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) accent else accent.copy(alpha = 0.4f),
                    modifier = Modifier.size(17.dp),
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.5.sp),
                    color = if (enabled) VentarioColors.TextPrimary else VentarioColors.TextMuted,
                    maxLines = 1,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = VentarioColors.TextDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SampleFlightChip(
    sample: SampleFlightPill,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = sample.airline.visualStyle()
    Surface(
        modifier = modifier.height(42.dp),
        shape = RoundedCornerShape(12.dp),
        color = VentarioColors.SurfaceDark,
        border = BorderStroke(1.dp, style.primaryColor.copy(alpha = 0.32f)),
        onClick = onClick,
        enabled = enabled,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .background(style.primaryColor.copy(alpha = 0.16f))
                    .padding(horizontal = 5.dp, vertical = 2.dp),
            ) {
                Text(
                    text = style.shortBadge,
                    style = VentarioTextStyles.MonoSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                    ),
                    color = style.primaryColor,
                )
            }
            Column {
                Text(
                    text = sample.flightCode,
                    style = VentarioTextStyles.MonoCode.copy(fontSize = 12.sp, lineHeight = 14.sp),
                    color = VentarioColors.TextPrimary,
                    maxLines = 1,
                )
                Text(
                    text = sample.hint,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, lineHeight = 11.sp),
                    color = VentarioColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Collapsed import strip shown above an active analysis: four equal one-tap sources plus clear.
 */
@Composable
fun QuickImportSection(
    isProcessing: Boolean,
    onCaptureCamera: () -> Unit,
    onPickGallery: () -> Unit,
    onPickDocument: () -> Unit,
    onOpenPasteDialog: () -> Unit,
    onClearResult: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FoxtroSectionHeader(
            title = "Nuevo análisis",
            trailing = {
                Text(
                    text = "Limpiar",
                    style = MaterialTheme.typography.labelMedium,
                    color = VentarioColors.CyanFullLock,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onClearResult)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            },
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            QuickSourceAction("Cámara", Icons.Rounded.CameraAlt, VentarioColors.CyanFullLock, isProcessing, onCaptureCamera, Modifier.weight(1f))
            QuickSourceAction("Foto", Icons.Rounded.PhotoLibrary, VentarioColors.EmeraldDolly, isProcessing, onPickGallery, Modifier.weight(1f))
            QuickSourceAction("PDF", Icons.Rounded.PictureAsPdf, VentarioColors.AmberAlert, isProcessing, onPickDocument, Modifier.weight(1f))
            QuickSourceAction("Pegar", Icons.Rounded.ContentPaste, VentarioColors.VioletSpecial, isProcessing, onOpenPasteDialog, Modifier.weight(1f))
        }
    }
}

@Composable
private fun QuickSourceAction(
    label: String,
    icon: ImageVector,
    accent: Color,
    isProcessing: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = 0.07f))
            .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
            .clickable(enabled = !isProcessing, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = accent,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, lineHeight = 11.sp),
            color = VentarioColors.TextSecondary,
            maxLines = 1,
        )
    }
}

/**
 * Compact three-step promise used on the phone welcome state.
 */
@Composable
fun WelcomeStepsStrip(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        listOf(
            "1" to "Captura",
            "2" to "Calcula",
            "3" to "Guarda",
        ).forEach { (number, label) ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(VentarioColors.SurfaceDark)
                    .border(1.dp, VentarioColors.Hairline, RoundedCornerShape(12.dp))
                    .padding(vertical = 9.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = number,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = VentarioColors.CyanFullLock,
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = VentarioColors.TextSecondary,
                )
            }
        }
    }
}

/**
 * Four verified armado rules, linking to the full manual in the Equipos tab.
 */
@Composable
fun QuickRulesCard(modifier: Modifier = Modifier) {
    OledCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = VentarioColors.SurfaceDark,
        borderColor = VentarioColors.CyanFullLock.copy(alpha = 0.28f),
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            FoxtroIconTile(
                icon = Icons.Rounded.Shield,
                accent = VentarioColors.CyanFullLock,
                size = 32.dp,
                iconSize = 17.dp,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Reglas de armado",
                    style = MaterialTheme.typography.titleSmall,
                    color = VentarioColors.TextPrimary,
                )
                Text(
                    text = "Verificadas · Talma / LAP LIM",
                    style = MaterialTheme.typography.labelSmall,
                    color = VentarioColors.TextMuted,
                )
            }
            Text(
                text = "Equipos →",
                style = MaterialTheme.typography.labelMedium,
                color = VentarioColors.CyanFullLock,
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        RuleLine("AKE carga", "2 unidades por porta-palets full locks", VentarioColors.CyanFullLock)
        RuleLine("AKE impar", "Alerta: 1 espacio queda libre", VentarioColors.AmberAlert)
        RuleLine("Maletas / XFR", "1 dolly por cada AKE", VentarioColors.EmeraldDolly)
        RuleLine("Bulk 5/50/51/52", "1 carreta base; 2.ª si hay segregación", VentarioColors.RoseBulk)
    }
}

@Composable
private fun RuleLine(label: String, description: String, accent: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(accent),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = accent,
            modifier = Modifier.width(92.dp),
            maxLines = 1,
        )
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = VentarioColors.TextSecondary,
            modifier = Modifier.weight(1f),
        )
    }
}

/**
 * Full welcome panel for wide layouts where the right pane has room to breathe.
 */
@Composable
fun WelcomePanel(modifier: Modifier = Modifier) {
    OledCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = VentarioColors.SurfaceDark,
        borderColor = VentarioColors.CyanFullLock.copy(alpha = 0.32f),
        contentPadding = PaddingValues(22.dp),
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(VentarioColors.CyanFullLockGlow)
                .border(1.dp, VentarioColors.CyanFullLock.copy(alpha = 0.45f), RoundedCornerShape(15.dp)),
            contentAlignment = Alignment.Center,
        ) {
            FoxtroMark(modifier = Modifier.size(27.dp))
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Armado de PEA en segundos",
            style = MaterialTheme.typography.headlineSmall,
            color = VentarioColors.TextPrimary,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Carga el LIR, CPM/LDM u offload de Delta, KLM, Air France o Air Canada. " +
                "Foxtro detecta la aerolínea, cuenta el equipo exacto y marca las alertas de rampa.",
            style = MaterialTheme.typography.bodySmall,
            color = VentarioColors.TextMuted,
        )
        Spacer(modifier = Modifier.height(16.dp))
        WelcomeStepsStrip()
        Spacer(modifier = Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                Airline.DELTA,
                Airline.KLM,
                Airline.AIR_FRANCE,
                Airline.AIR_CANADA,
            ).forEach { airline ->
                val style = airline.visualStyle()
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(style.primaryColor.copy(alpha = 0.12f))
                        .border(1.dp, style.primaryColor.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = style.shortBadge,
                        style = VentarioTextStyles.MonoSmall.copy(fontWeight = FontWeight.Bold),
                        color = style.primaryColor,
                    )
                }
            }
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "100% offline",
                style = MaterialTheme.typography.labelSmall,
                color = VentarioColors.EmeraldDolly,
            )
        }
    }
}
