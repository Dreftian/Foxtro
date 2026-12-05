package com.ventario.lir.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ventario.lir.data.local.PeaReportEntity
import com.ventario.lir.domain.Airline
import com.ventario.lir.ui.components.OledCard
import com.ventario.lir.ui.components.TelemetryBadge
import com.ventario.lir.ui.components.AirlineLogoBadge
import com.ventario.lir.ui.components.visualStyle
import com.ventario.lir.ui.theme.VentarioColors
import com.ventario.lir.ui.theme.VentarioTextStyles
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Tab 2: offline history of saved PEA reports with reopen, PDF export, and delete actions.
 */
@Composable
fun HistoryScreen(
    reports: List<PeaReportEntity>,
    confirmDelete: Boolean,
    onOpenReport: (PeaReportEntity) -> Unit,
    onExportPdf: (PeaReportEntity) -> Unit,
    onDeleteReport: (PeaReportEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    var pendingDelete by remember { mutableStateOf<PeaReportEntity?>(null) }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 340.dp),
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent),
        contentPadding = PaddingValues(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 28.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                Text(
                    text = "Historial de PEA",
                    style = MaterialTheme.typography.headlineSmall,
                    color = VentarioColors.TextPrimary,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Informes guardados en el dispositivo, disponibles sin conexión.",
                    style = MaterialTheme.typography.bodySmall,
                    color = VentarioColors.TextMuted,
                )
            }
        }

        if (reports.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                HistorySummaryStrip(reports)
            }
        }

        if (reports.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                EmptyHistoryCard()
            }
        } else {
            items(reports, key = { it.id }) { report ->
                HistoryReportCard(
                    report = report,
                    onOpen = { onOpenReport(report) },
                    onExportPdf = { onExportPdf(report) },
                    onDelete = {
                        if (confirmDelete) {
                            pendingDelete = report
                        } else {
                            onDeleteReport(report)
                        }
                    },
                )
            }
        }
    }

    pendingDelete?.let { report ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = VentarioColors.SurfaceDark,
            titleContentColor = VentarioColors.TextPrimary,
            textContentColor = VentarioColors.TextMuted,
            iconContentColor = VentarioColors.CriticalRed,
            title = { Text(text = "Eliminar informe") },
            text = {
                Text(
                    text = "Se borrará el informe ${report.flightNumber.ifBlank { "sin vuelo" }} " +
                        "del historial. Esta acción no se puede deshacer.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteReport(report)
                        pendingDelete = null
                    },
                ) {
                    Text(text = "Eliminar", color = VentarioColors.CriticalRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(text = "Cancelar", color = VentarioColors.TextSecondary)
                }
            },
        )
    }
}

@Composable
private fun HistorySummaryStrip(reports: List<PeaReportEntity>) {
    val oddAkeCount = reports.count { it.hasOddAkeCargo }
    val airlineCount = reports.map { it.airlineCode }.distinct().size
    OledCard(
        containerColor = VentarioColors.SurfaceDark,
        borderColor = VentarioColors.Hairline,
        contentPadding = PaddingValues(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            HistorySummaryStat(
                label = "Informes",
                value = reports.size.toString(),
                accent = VentarioColors.CyanFullLock,
                modifier = Modifier.weight(1f),
            )
            HistorySummaryStat(
                label = "AKE impar",
                value = oddAkeCount.toString(),
                accent = if (oddAkeCount > 0) VentarioColors.AmberAlert else VentarioColors.TextMuted,
                modifier = Modifier.weight(1f),
            )
            HistorySummaryStat(
                label = "Aerolíneas",
                value = airlineCount.toString(),
                accent = VentarioColors.EmeraldDolly,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun HistorySummaryStat(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(accent.copy(alpha = 0.08f))
            .padding(horizontal = 9.dp, vertical = 7.dp),
    ) {
        Text(
            text = value,
            style = VentarioTextStyles.KpiCompactNumber.copy(fontSize = 19.sp),
            color = accent,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = VentarioColors.TextMuted,
            maxLines = 1,
        )
    }
}

@Composable
private fun EmptyHistoryCard() {
    OledCard(
        containerColor = VentarioColors.SurfaceDark,
        borderColor = VentarioColors.Hairline,
        contentPadding = PaddingValues(20.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(VentarioColors.CyanFullLockGlow)
                    .border(1.dp, VentarioColors.CyanFullLock.copy(alpha = 0.4f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = null,
                    tint = VentarioColors.CyanFullLock,
                    modifier = Modifier.size(26.dp),
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Todavía no hay informes guardados",
                style = MaterialTheme.typography.titleSmall,
                color = VentarioColors.TextPrimary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Analiza un LIR y pulsa «Guardar» para conservar el armado de equipos en el historial.",
                style = MaterialTheme.typography.bodySmall,
                color = VentarioColors.TextMuted,
            )
        }
    }
}

@Composable
private fun HistoryReportCard(
    report: PeaReportEntity,
    onOpen: () -> Unit,
    onExportPdf: () -> Unit,
    onDelete: () -> Unit,
) {
    val airline = Airline.entries.firstOrNull { it.code == report.airlineCode } ?: Airline.UNKNOWN
    val style = airline.visualStyle()
    val dateLabel = rememberFormattedDate(report.createdAtEpochMs)

    OledCard(
        containerColor = VentarioColors.SurfaceDark,
        borderColor = style.primaryColor.copy(alpha = 0.35f),
        contentPadding = PaddingValues(0.dp),
        onClick = onOpen,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(style.primaryColor.copy(alpha = 0.08f))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (airline != Airline.UNKNOWN) {
                        AirlineLogoBadge(airline = airline, size = 34.dp)
                    } else {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(style.primaryColor.copy(alpha = 0.16f))
                                .border(1.dp, style.primaryColor.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                        ) {
                            Text(
                                text = style.shortBadge,
                                style = VentarioTextStyles.FlightIdentifier.copy(fontSize = 13.sp),
                                color = style.primaryColor,
                            )
                        }
                    }
                    Column {
                        Text(
                            text = report.flightNumber.ifBlank { "SIN VUELO" },
                            style = VentarioTextStyles.FlightIdentifier.copy(fontSize = 17.sp),
                            color = VentarioColors.TextPrimary,
                        )
                        Text(
                            text = report.airlineName,
                            style = MaterialTheme.typography.bodySmall,
                            color = VentarioColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = VentarioColors.TextMuted,
                    )
                    if (report.hasOddAkeCargo) {
                        Spacer(modifier = Modifier.height(4.dp))
                        TelemetryBadge(text = "AKE IMPAR", accentColor = VentarioColors.AmberAlert)
                    }
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HistoryKpi(
                        label = "Porta Palets",
                        value = (report.palletDolliesFullLocks + report.palletDolliesStandard).toString(),
                        detail = "${report.palletDolliesStandard} std · ${report.palletDolliesFullLocks} seg",
                        accent = VentarioColors.CyanFullLock,
                        modifier = Modifier.weight(1f),
                    )
                    HistoryKpi(
                        label = "Dollys",
                        value = report.containerDollies.toString(),
                        detail = "${report.containerDollies - report.mailDollies} + ${report.mailDollies} correo",
                        accent = VentarioColors.EmeraldDolly,
                        modifier = Modifier.weight(1f),
                    )
                    HistoryKpi(
                        label = "Bulk",
                        value = report.bulkCarts.toString(),
                        detail = if (report.bulkCarts > 0) "bodega 5" else "sin bulk",
                        accent = VentarioColors.RoseBulk,
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = report.route.ifBlank { "LIM" },
                            style = VentarioTextStyles.MonoCode,
                            color = VentarioColors.TextSecondary,
                        )
                        Text(
                            text = "PEA ${report.peaStand?.takeIf { it.isNotBlank() } ?: "—"}",
                            style = VentarioTextStyles.MonoCode,
                            color = VentarioColors.CyanFullLock,
                        )
                    }
                    Text(
                        text = report.sourceType,
                        style = MaterialTheme.typography.labelSmall,
                        color = VentarioColors.TextDim,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        TextButton(onClick = onExportPdf, contentPadding = PaddingValues(horizontal = 8.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.PictureAsPdf,
                                contentDescription = null,
                                tint = VentarioColors.AmberAlert,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "PDF", color = VentarioColors.AmberAlert)
                        }
                        TextButton(onClick = onDelete, contentPadding = PaddingValues(horizontal = 8.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = VentarioColors.CriticalRed,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "Eliminar", color = VentarioColors.CriticalRed)
                        }
                    }
                    Text(
                        text = "Abrir →",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = style.primaryColor,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onOpen)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryKpi(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    detail: String? = null,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(accent.copy(alpha = 0.08f))
            .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Text(
            text = value,
            style = VentarioTextStyles.KpiCompactNumber.copy(fontSize = 22.sp),
            color = accent,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = VentarioColors.TextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (detail != null) {
            Text(
                text = detail,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = accent.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun rememberFormattedDate(epochMs: Long): String {
    return androidx.compose.runtime.remember(epochMs) {
        runCatching {
            SimpleDateFormat("dd MMM · HH:mm", Locale("es", "PE")).format(Date(epochMs))
        }.getOrDefault("—")
    }
}
