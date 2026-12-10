package com.ventario.lir.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ventario.lir.domain.Airline
import com.ventario.lir.domain.AkeCargoPair
import com.ventario.lir.domain.AlertSeverity
import com.ventario.lir.domain.DocumentFormat
import com.ventario.lir.domain.GseAlert
import com.ventario.lir.domain.GseRequirementReport
import com.ventario.lir.domain.LdmCrossCheck
import com.ventario.lir.domain.LoadCategory
import com.ventario.lir.domain.ParsedLirResult
import com.ventario.lir.domain.UldItem
import com.ventario.lir.domain.UldType
import com.ventario.lir.ui.theme.VentarioColors
import com.ventario.lir.ui.theme.VentarioOledTheme
import com.ventario.lir.ui.theme.VentarioTextStyles

enum class PositionFilter(val label: String) {
    ALL("Todos"),
    CARGO_PALLETS("Carga / Palets"),
    BAGGAGE("Maletas"),
    MAIL("Correo"),
    PRIO_XFR("PRIO / XFR"),
    BULK("Bulk"),
}

/**
 * Full PEA operational dashboard displaying parsed flight header, 2x2 GSE KPI grid,
 * ramp alerts, AKE cargo pairs, interactive position breakdown, raw OCR inspection, and export actions.
 */
@Composable
fun AnalyzerDashboard(
    result: ParsedLirResult,
    dedicateMailDolly: Boolean,
    isSavedToHistory: Boolean,
    onUldItemClick: (UldItem) -> Unit,
    onSaveReport: () -> Unit,
    onCopyWhatsApp: () -> Unit,
    onExportPdf: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedFilter by remember(result.flightNumber, result.rawText) {
        mutableStateOf(PositionFilter.ALL)
    }
    var showRawText by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        FlightHeaderCard(
            result = result,
        )

        GseKpiGrid(
            report = result.gseReport,
            bulkSummaryText = buildBulkSummary(result),
            dedicateMailDolly = dedicateMailDolly,
        )

        // Action row right below KPIs for fast tarmac workflow
        DashboardActionRow(
            isSavedToHistory = isSavedToHistory,
            onSaveReport = onSaveReport,
            onCopyWhatsApp = onCopyWhatsApp,
            onExportPdf = onExportPdf,
        )

        if (result.gseReport.alerts.isNotEmpty()) {
            RampAlertsSection(alerts = result.gseReport.alerts)
        }

        if (result.gseReport.akeCargoPairs.isNotEmpty()) {
            AkeCargoPairingSection(pairs = result.gseReport.akeCargoPairs)
        }

        PositionBreakdownSection(
            items = result.items,
            bulkItems = result.bulkItems,
            selectedFilter = selectedFilter,
            onSelectFilter = { selectedFilter = it },
            onUldItemClick = onUldItemClick,
        )

        RawTextAccordionCard(
            rawText = result.rawText,
            warnings = result.warnings,
            expanded = showRawText,
            onToggle = { showRawText = !showRawText },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlightHeaderCard(
    result: ParsedLirResult,
) {
    val style = result.airline.visualStyle()
    OledCard(
        containerColor = VentarioColors.SurfaceDark,
        borderColor = style.primaryColor.copy(alpha = 0.5f),
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(style.primaryColor.copy(alpha = 0.18f))
                        .border(1.dp, style.primaryColor.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = style.shortBadge,
                        style = VentarioTextStyles.FlightIdentifier.copy(fontSize = 14.sp),
                        color = style.primaryColor,
                    )
                }
                Column {
                    Text(
                        text = result.flightNumber.ifBlank { result.airline.displayName },
                        style = VentarioTextStyles.FlightIdentifier.copy(fontSize = 20.sp, lineHeight = 24.sp),
                        color = VentarioColors.TextPrimary,
                    )
                    Text(
                        text = result.airline.displayName,
                        style = MaterialTheme.typography.bodySmall,
                        color = VentarioColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            TelemetryBadge(
                text = result.format.shortName,
                accentColor = style.primaryColor,
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Metadata pills: Route, Aircraft, Registration, Date/ETA
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            result.route?.takeIf { it.isNotBlank() }?.let {
                TelemetryBadge(text = it, accentColor = VentarioColors.TextPrimary, monospace = true)
            }
            result.aircraftType?.takeIf { it.isNotBlank() }?.let {
                TelemetryBadge(text = it, accentColor = VentarioColors.CyanFullLock, monospace = true)
            }
            result.aircraftReg?.takeIf { it.isNotBlank() }?.let {
                TelemetryBadge(text = it, accentColor = VentarioColors.TextSecondary, monospace = true)
            }
            result.flightDate?.takeIf { it.isNotBlank() }?.let {
                TelemetryBadge(text = it, accentColor = VentarioColors.TextMuted, monospace = true)
            }
            result.etaLocal?.takeIf { it.isNotBlank() }?.let {
                TelemetryBadge(text = "ETA $it", accentColor = VentarioColors.EmeraldDolly, monospace = true)
            }
        }

        Spacer(modifier = Modifier.height(9.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(VentarioColors.SurfaceElevated)
                .border(1.dp, VentarioColors.HairlineSubtle, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 7.dp),
        ) {
            Text(
                text = result.airline.operationalProfileTip,
                style = MaterialTheme.typography.bodySmall,
                color = VentarioColors.TextSecondary,
            )
        }

        result.ldmCrossCheck?.let { xcheck ->
            val parts = buildList {
                xcheck.freightWeightKg?.let { add("FRE $it kg") }
                xcheck.bagWeightKg?.let { add("BAG $it kg") }
                xcheck.mailWeightKg?.let { add("POS $it kg") }
                if (xcheck.summaryCargoPmc != null || xcheck.summaryCargoPag != null || xcheck.summaryCargoLd3 != null) {
                    val cargoParts = listOfNotNull(
                        xcheck.summaryCargoPmc?.let { "${it}PMC" },
                        xcheck.summaryCargoPag?.let { "${it}PAG" },
                        xcheck.summaryCargoLd3?.let { "${it}LD3" },
                    )
                    add("CARGO ${cargoParts.joinToString("+")}")
                }
                xcheck.summaryBagsLd3?.let { add("BAGS ${it}LD3") }
                xcheck.summaryMailLd3?.let { add("MAIL ${it}LD3") }
            }
            if (parts.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Validación LDM/BRD: ${parts.joinToString(" · ")}",
                    style = VentarioTextStyles.MonoSmall,
                    color = VentarioColors.TextMuted,
                )
            }
        }
    }
}

private val Int.sp
    get() = androidx.compose.ui.unit.TextUnit(this.toFloat(), androidx.compose.ui.unit.TextUnitType.Sp)

@Composable
private fun GseKpiGrid(
    report: GseRequirementReport,
    bulkSummaryText: String,
    dedicateMailDolly: Boolean,
) {
    val fullLockColor = if (report.inventoryDeficitCritical) {
        VentarioColors.CriticalRed
    } else {
        VentarioColors.CyanFullLock
    }
    val dollyBreakdown = buildString {
        append("${report.containerDolliesBaggage} equipaje + ${report.containerDolliesMail} correo")
        if (dedicateMailDolly && report.containerDolliesMail > 0) {
            append(" · dedicado")
        }
    }
    val cards: List<@Composable () -> Unit> = listOf(
        {
            GseKpiCard(
                title = "Porta-palets · c/ seguros",
                valueText = report.palletDolliesFullLocksRequired.toString(),
                breakdownText = "${report.palletDolliesForNarrowPallets} PLA + ${report.palletDolliesForAkeCargo} pares AKE",
                accentColor = fullLockColor,
                icon = {
                    PalletDollyFullLocksIcon(
                        modifier = Modifier.size(28.dp),
                        frameColor = fullLockColor,
                    )
                },
                badge = when {
                    report.inventoryDeficitCritical -> "DÉFICIT CRÍTICO"
                    report.hasOddAkeCargo -> "AKE IMPAR · 1/2"
                    else -> "FULL LOCKS"
                },
            )
        },
        {
            GseKpiCard(
                title = "Porta-palets · Estándar (PMC/PAG)",
                valueText = report.palletDolliesStandardRequired.toString(),
                breakdownText = buildString {
                    append("${report.palletDolliesForFullPallets} pallets completos")
                    if (report.fullDoublePalletCount > 0) {
                        append(" · ${report.fullDoublePalletCount} FULL DPL")
                    }
                },
                accentColor = VentarioColors.AmberAlert,
                icon = { PalletDollyStandardIcon(modifier = Modifier.size(28.dp)) },
                badge = if (report.palletDolliesStandardRequired > 0) "PMC/PAG" else "0 REQ.",
            )
        },
        {
            GseKpiCard(
                title = "Dollys · Maletas y correo",
                valueText = report.containerDolliesRequired.toString(),
                breakdownText = dollyBreakdown,
                accentColor = VentarioColors.EmeraldDolly,
                icon = { ContainerDollyIcon(modifier = Modifier.size(28.dp)) },
                badge = if (report.containerDolliesMail > 0) {
                    "${report.containerDolliesMail} MAIL"
                } else if (report.containerDolliesPriority > 0) {
                    "${report.containerDolliesPriority} PRIO · ${report.containerDolliesTransfer} XFR"
                } else {
                    "LD3 · AKE"
                },
            )
        },
        {
            GseKpiCard(
                title = "Carretas · Bulk",
                valueText = if (report.bulkCartsRecommended > report.bulkCartsRequired) {
                    "${report.bulkCartsRequired}–${report.bulkCartsRecommended}"
                } else {
                    report.bulkCartsRequired.toString()
                },
                breakdownText = bulkSummaryText,
                accentColor = VentarioColors.RoseBulk,
                icon = { BulkCartIcon(modifier = Modifier.size(28.dp)) },
                badge = if (report.bulkCartsRequired > 0) "BODEGA 5/50/51/52" else "BULK NIL",
            )
        },
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionEyebrowHeader(
            title = "Requerimiento exacto de equipos",
            trailing = {
                if (report.emptyUldCount > 0) {
                    TelemetryBadge(
                        text = "${report.emptyUldCount} ULD vacío",
                        accentColor = VentarioColors.TextMuted,
                    )
                }
            },
        )

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            if (maxWidth >= 600.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    cards.forEach { card ->
                        Box(modifier = Modifier.weight(1f)) { card() }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    cards.chunked(2).forEach { rowCards ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            rowCards.forEach { card ->
                                Box(modifier = Modifier.weight(1f)) { card() }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GseKpiCard(
    title: String,
    valueText: String,
    breakdownText: String,
    accentColor: Color,
    icon: @Composable () -> Unit,
    badge: String,
    modifier: Modifier = Modifier,
) {
    OledCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = VentarioColors.SurfaceDark,
        borderColor = accentColor.copy(alpha = 0.40f),
        contentPadding = PaddingValues(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentColor.copy(alpha = 0.12f))
                    .border(1.dp, accentColor.copy(alpha = 0.26f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center,
            ) {
                icon()
            }
            Text(
                text = valueText,
                style = VentarioTextStyles.KpiHeroNumber.copy(fontSize = 34.sp, lineHeight = 36.sp),
                color = accentColor,
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = VentarioColors.TextPrimary,
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = breakdownText,
            style = MaterialTheme.typography.bodySmall,
            color = VentarioColors.TextSecondary,
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(8.dp))
        TelemetryBadge(text = badge, accentColor = accentColor)
    }
}

@Composable
private fun DashboardActionRow(
    isSavedToHistory: Boolean,
    onSaveReport: () -> Unit,
    onCopyWhatsApp: () -> Unit,
    onExportPdf: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Button(
            onClick = onSaveReport,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isSavedToHistory) {
                    VentarioColors.EmeraldDollyGlow
                } else {
                    VentarioColors.CyanFullLock
                },
                contentColor = if (isSavedToHistory) {
                    VentarioColors.EmeraldDolly
                } else {
                    VentarioColors.OledBlack
                },
            ),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
        ) {
            Icon(
                imageVector = if (isSavedToHistory) Icons.Rounded.BookmarkAdded else Icons.Rounded.Save,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (isSavedToHistory) "Guardado" else "Guardar",
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        OutlinedButton(
            onClick = onCopyWhatsApp,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, VentarioColors.EmeraldDolly.copy(alpha = 0.55f)),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = null,
                tint = VentarioColors.EmeraldDolly,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Copiar",
                style = MaterialTheme.typography.labelLarge,
                color = VentarioColors.EmeraldDolly,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        OutlinedButton(
            onClick = onExportPdf,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, VentarioColors.AmberAlert.copy(alpha = 0.55f)),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.PictureAsPdf,
                contentDescription = null,
                tint = VentarioColors.AmberAlert,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "PDF",
                style = MaterialTheme.typography.labelLarge,
                color = VentarioColors.AmberAlert,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RampAlertsSection(alerts: List<GseAlert>) {
    val sortedAlerts = alerts.sortedBy {
        when (it.severity) {
            AlertSeverity.CRITICAL -> 0
            AlertSeverity.WARNING -> 1
            AlertSeverity.INFO -> 2
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionEyebrowHeader(
            title = "Alertas operativas de rampa (${sortedAlerts.size})",
        )

        sortedAlerts.forEach { alert ->
            val accent = when (alert.severity) {
                AlertSeverity.CRITICAL -> VentarioColors.CriticalRed
                AlertSeverity.WARNING -> VentarioColors.AmberAlert
                AlertSeverity.INFO -> VentarioColors.CyanFullLock
            }
            val icon = when (alert.severity) {
                AlertSeverity.CRITICAL -> Icons.Rounded.ErrorOutline
                AlertSeverity.WARNING -> Icons.Rounded.WarningAmber
                AlertSeverity.INFO -> Icons.Rounded.Info
            }
            OledCard(
                containerColor = accent.copy(alpha = 0.08f),
                borderColor = accent.copy(alpha = 0.5f),
                contentPadding = PaddingValues(13.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(19.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = alert.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = accent,
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = alert.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = VentarioColors.TextSecondary,
                        )
                        if (alert.relatedPositions.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                alert.relatedPositions.forEach { pos ->
                                    TelemetryBadge(
                                        text = pos,
                                        accentColor = accent,
                                        monospace = true,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AkeCargoPairingSection(pairs: List<AkeCargoPair>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionEyebrowHeader(
            title = "Emparejamiento AKE carga",
            trailing = {
                TelemetryBadge(
                    text = "2× = 1 full",
                    accentColor = VentarioColors.CyanFullLock,
                )
            },
        )

        pairs.forEach { pair ->
            val borderColor = if (pair.isOddSingle) {
                VentarioColors.AmberAlert.copy(alpha = 0.6f)
            } else {
                VentarioColors.CyanFullLock.copy(alpha = 0.4f)
            }
            OledCard(
                containerColor = VentarioColors.SurfaceElevated,
                borderColor = borderColor,
                contentPadding = PaddingValues(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TelemetryBadge(
                            text = "PORTA PALET #${pair.pairIndex}",
                            accentColor = if (pair.isOddSingle) {
                                VentarioColors.AmberAlert
                            } else {
                                VentarioColors.CyanFullLock
                            },
                            monospace = true,
                        )
                        if (pair.isOddSingle) {
                            TelemetryBadge(
                                text = "IMPAR · 1/2 OCUPADO",
                                accentColor = VentarioColors.AmberAlert,
                            )
                        }
                    }
                    Text(
                        text = if (pair.second != null) {
                            "${pair.first.position} + ${pair.second!!.position}"
                        } else {
                            "${pair.first.position} (suelto)"
                        },
                        style = VentarioTextStyles.MonoCode,
                        color = VentarioColors.TextPrimary,
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AkePairMemberChip(item = pair.first, modifier = Modifier.weight(1f))
                    if (pair.second != null) {
                        AkePairMemberChip(item = pair.second!!, modifier = Modifier.weight(1f))
                    } else {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(VentarioColors.AmberAlertGlow.copy(alpha = 0.45f))
                                .border(
                                    1.dp,
                                    VentarioColors.AmberAlert.copy(alpha = 0.45f),
                                    RoundedCornerShape(10.dp),
                                )
                                .padding(10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Espacio 2 libre · Seguros obligatorios",
                                style = MaterialTheme.typography.labelSmall,
                                color = VentarioColors.AmberAlert,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AkePairMemberChip(
    item: UldItem,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(VentarioColors.OledBlack)
            .border(1.dp, VentarioColors.HairlineBright, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Text(
            text = "${item.position} · ${item.uldSerial}",
            style = VentarioTextStyles.MonoCode,
            color = VentarioColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        val details = buildList {
            item.grossWeightKg?.let { add("$it kg") }
            if (item.specialCodes.isNotEmpty()) add(item.specialCodes.joinToString("."))
        }.joinToString(" · ")
        if (details.isNotEmpty()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = details,
                style = VentarioTextStyles.MonoSmall,
                color = VentarioColors.CyanFullLock,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PositionBreakdownSection(
    items: List<UldItem>,
    bulkItems: List<String>,
    selectedFilter: PositionFilter,
    onSelectFilter: (PositionFilter) -> Unit,
    onUldItemClick: (UldItem) -> Unit,
) {
    val activeItems = remember(items) {
        items.filter { it.category != LoadCategory.EMPTY_SLOT }
    }
    val filteredItems = remember(activeItems, selectedFilter) {
        when (selectedFilter) {
            PositionFilter.ALL -> activeItems
            PositionFilter.CARGO_PALLETS -> activeItems.filter {
                it.category == LoadCategory.CARGO || it.uldType.isLargePallet
            }
            PositionFilter.BAGGAGE -> activeItems.filter { it.category == LoadCategory.BAGGAGE }
            PositionFilter.MAIL -> activeItems.filter { it.category == LoadCategory.MAIL || it.isMail }
            PositionFilter.PRIO_XFR -> activeItems.filter { it.isPriority || it.isTransfer }
            PositionFilter.BULK -> activeItems.filter {
                it.uldType.isBulk || it.category == LoadCategory.MIXED_BULK
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionEyebrowHeader(
            title = "Detalle por posición / bodega (${filteredItems.size})",
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            PositionFilter.entries.forEach { filter ->
                val isSelected = filter == selectedFilter
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) VentarioColors.CyanFullLockGlow else VentarioColors.SurfaceDark,
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) VentarioColors.CyanFullLock else VentarioColors.Hairline,
                    ),
                    onClick = { onSelectFilter(filter) },
                ) {
                    Text(
                        text = filter.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSelected) VentarioColors.CyanFullLock else VentarioColors.TextSecondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    )
                }
            }
        }

        Text(
            text = "Toca un ULD para ajustar su categoría.",
            style = MaterialTheme.typography.labelSmall,
            color = VentarioColors.TextDim,
        )

        if (filteredItems.isEmpty()) {
            OledCard(
                containerColor = VentarioColors.SurfaceDark,
                borderColor = VentarioColors.Hairline,
            ) {
                Text(
                    text = "No hay posiciones registradas para el filtro \"${selectedFilter.label}\".",
                    style = MaterialTheme.typography.bodySmall,
                    color = VentarioColors.TextMuted,
                )
            }
        } else {
            filteredItems.forEach { item ->
                UldPositionCard(
                    item = item,
                    extraBulkLines = if (item.uldType.isBulk) bulkItems else emptyList(),
                    onClick = { onUldItemClick(item) },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UldPositionCard(
    item: UldItem,
    extraBulkLines: List<String>,
    onClick: () -> Unit,
) {
    val accentColor = when (item.category) {
        LoadCategory.CARGO -> VentarioColors.CyanFullLock
        LoadCategory.MAIL -> VentarioColors.AmberAlert
        LoadCategory.BAGGAGE -> VentarioColors.EmeraldDolly
        LoadCategory.MIXED_BULK -> VentarioColors.RoseBulk
        LoadCategory.EMPTY_ULD -> VentarioColors.TextMuted
        LoadCategory.EMPTY_SLOT -> VentarioColors.TextDim
    }
    val categoryLabel = when (item.category) {
        LoadCategory.CARGO -> if (item.uldType.isLargePallet) "PALLET CARGA" else "AKE CARGA"
        LoadCategory.MAIL -> "MAIL / POSTALES"
        LoadCategory.BAGGAGE -> "EQUIPAJE"
        LoadCategory.MIXED_BULK -> "BULK"
        LoadCategory.EMPTY_ULD -> "ULD VACÍO"
        LoadCategory.EMPTY_SLOT -> "NIL"
    }

    OledCard(
        containerColor = VentarioColors.SurfaceDark,
        borderColor = accentColor.copy(alpha = 0.34f),
        contentPadding = PaddingValues(13.dp),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(accentColor.copy(alpha = 0.16f))
                        .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = item.position,
                        style = VentarioTextStyles.MonoCode.copy(fontWeight = FontWeight.Bold),
                        color = accentColor,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.uldSerial.ifBlank { item.uldType.name },
                        style = VentarioTextStyles.MonoCode,
                        color = VentarioColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val meta = buildList {
                        add(item.uldType.name)
                        item.grossWeightKg?.let { add("$it kg") }
                        item.pieces?.let { add("$it pcs") }
                        item.fillPercent?.let { add("$it%") }
                    }.joinToString(" · ")
                    Text(
                        text = meta,
                        style = VentarioTextStyles.MonoSmall,
                        color = VentarioColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                TelemetryBadge(text = categoryLabel, accentColor = accentColor)
                Icon(
                    imageVector = Icons.Rounded.SwapHoriz,
                    contentDescription = "Ajustar categoría",
                    tint = VentarioColors.TextDim,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        val hasBadges = item.isMail || item.isPriority || item.isTransfer ||
            item.isManual || item.specialCodes.isNotEmpty() || !item.notes.isNullOrBlank()
        if (hasBadges) {
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (item.isMail) {
                    TelemetryBadge(text = "MAIL / POSTALES", accentColor = VentarioColors.AmberAlert)
                }
                if (item.isPriority) {
                    TelemetryBadge(text = "PRIO", accentColor = VentarioColors.VioletSpecial)
                }
                if (item.isTransfer) {
                    TelemetryBadge(text = "XFR", accentColor = VentarioColors.CyanFullLock)
                }
                if (item.isManual) {
                    TelemetryBadge(text = "MAN", accentColor = VentarioColors.TextSecondary)
                }
                item.specialCodes.forEach { code ->
                    val codeColor = when {
                        code in setOf("ICE", "ELM", "RNG", "REQ") -> VentarioColors.CriticalRed
                        code in setOf("STROLLER", "GB") -> VentarioColors.RoseBulk
                        code in setOf("WCHR", "WCMP", "WMP", "BKE", "BIKE") -> VentarioColors.VioletSpecial
                        code in setOf("CRT", "PIL", "XPH", "XPS", "PER") -> VentarioColors.CyanFullLock
                        else -> VentarioColors.TextSecondary
                    }
                    TelemetryBadge(text = code, accentColor = codeColor, monospace = true)
                }
            }
        }

        item.notes?.takeIf { it.isNotBlank() }?.let { note ->
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = note,
                style = MaterialTheme.typography.bodySmall,
                color = VentarioColors.TextSecondary,
            )
        }

        if (extraBulkLines.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(color = VentarioColors.HairlineSubtle)
            Spacer(modifier = Modifier.height(6.dp))
            extraBulkLines.forEach { line ->
                Text(
                    text = "• $line",
                    style = VentarioTextStyles.MonoSmall,
                    color = VentarioColors.TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun RawTextAccordionCard(
    rawText: String,
    warnings: List<String>,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    OledCard(
        containerColor = VentarioColors.SurfaceDark,
        borderColor = VentarioColors.Hairline,
        contentPadding = PaddingValues(13.dp),
        onClick = onToggle,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Ver texto leído (OCR / LIR)",
                style = MaterialTheme.typography.titleSmall,
                color = VentarioColors.TextSecondary,
            )
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = VentarioColors.TextMuted,
            )
        }
        AnimatedVisibility(visible = expanded) {
            Column(modifier = Modifier.padding(top = 10.dp)) {
                if (warnings.isNotEmpty()) {
                    warnings.forEach { w ->
                        Text(
                            text = "⚠ $w",
                            style = MaterialTheme.typography.bodySmall,
                            color = VentarioColors.AmberAlert,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(VentarioColors.OledBlack)
                        .border(1.dp, VentarioColors.HairlineSubtle, RoundedCornerShape(10.dp))
                        .padding(10.dp),
                ) {
                    Text(
                        text = rawText.ifBlank { "Sin texto sin procesar disponible." },
                        style = VentarioTextStyles.MonoSmall,
                        color = VentarioColors.TextSecondary,
                    )
                }
            }
        }
    }
}

private fun buildBulkSummary(result: ParsedLirResult): String {
    if (result.gseReport.bulkCartsRequired == 0) {
        return "Compartimiento NIL o vacío"
    }
    val bulkPositions = result.items.filter {
        it.uldType.isBulk || it.category == LoadCategory.MIXED_BULK
    }
    val posLabel = bulkPositions.joinToString("/") { it.position }.ifBlank { "5/50/51/52" }
    val tags = bulkPositions.flatMap { it.specialCodes }.distinct().take(4)
    return if (tags.isNotEmpty()) {
        "Bodega $posLabel · ${tags.joinToString(", ")}"
    } else {
        "Bodega $posLabel activa"
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF000000, heightDp = 1280)
@Composable
fun AnalyzerDashboardPreview() {
    val sampleUlds = listOf(
        UldItem(
            id = "12L",
            position = "12L",
            uldSerial = "AKE31079DL",
            uldType = UldType.AKE,
            category = LoadCategory.CARGO,
            grossWeightKg = 492,
            specialCodes = listOf("CARGA"),
        ),
        UldItem(
            id = "21L",
            position = "21L",
            uldSerial = "AKY17691DL",
            uldType = UldType.AKY,
            category = LoadCategory.CARGO,
            grossWeightKg = 496,
            specialCodes = listOf("CARGA"),
        ),
        UldItem(
            id = "21R",
            position = "21R",
            uldSerial = "AKY15045DL",
            uldType = UldType.AKY,
            category = LoadCategory.MAIL,
            grossWeightKg = 150,
            isMail = true,
            specialCodes = listOf("POSTALES"),
        ),
        UldItem(
            id = "22P",
            position = "22P",
            uldSerial = "PMC00961DL",
            uldType = UldType.PMC,
            category = LoadCategory.CARGO,
            grossWeightKg = 794,
        ),
        UldItem(
            id = "42R",
            position = "42R",
            uldSerial = "AKY02477DL",
            uldType = UldType.AKY,
            category = LoadCategory.BAGGAGE,
            isTransfer = true,
            isManual = true,
            specialCodes = listOf("XFR", "WCHR"),
        ),
        UldItem(
            id = "50",
            position = "50",
            uldSerial = "BULK 50",
            uldType = UldType.BULK,
            category = LoadCategory.MIXED_BULK,
            pieces = 24,
            specialCodes = listOf("STROLLER", "LB", "PB"),
            notes = "Coche de bebé + 24 bultos",
        ),
    )

    val previewResult = ParsedLirResult(
        airline = Airline.DELTA,
        format = DocumentFormat.CARGO_BRD,
        flightNumber = "DL0151",
        flightDate = "16SEP26",
        aircraftReg = "N3324",
        aircraftType = "B763",
        route = "ATL → LIM",
        etaLocal = "21:55",
        peaStand = "PEA 208",
        items = sampleUlds,
        bulkItems = listOf("50 /STROLLER · LB/12 LD/1 OB/2 OD/1 PB/8"),
        ldmCrossCheck = LdmCrossCheck(
            summaryMailLd3 = 1,
            summaryCargoPmc = 5,
            summaryCargoLd3 = 2,
            summaryBagsLd3 = 8,
        ),
        rawText = "CARGO BRD FLT 0151/16SEP26 ATL > LIM",
        gseReport = GseRequirementReport(
            palletDolliesFullLocksRequired = 1,
            palletDolliesForPallets = 5,
            palletDolliesForAkeCargo = 1,
            palletDolliesStandardRequired = 5,
            palletDolliesForNarrowPallets = 0,
            palletDolliesForFullPallets = 5,
            palletDolliesStandardFallback = 0,
            hasOddAkeCargo = false,
            akeCargoPairs = listOf(
                AkeCargoPair(
                    pairIndex = 1,
                    first = sampleUlds[0],
                    second = sampleUlds[1],
                    isOddSingle = false,
                ),
            ),
            containerDolliesRequired = 9,
            containerDolliesBaggage = 8,
            containerDolliesMail = 1,
            containerDolliesPriority = 3,
            containerDolliesTransfer = 2,
            bulkCartsRequired = 1,
            alerts = listOf(
                GseAlert(
                    severity = AlertSeverity.WARNING,
                    title = "Correo / Postales en Dolly",
                    message = "Asignar etiqueta MAIL / POSTALES al contenedor 21R · AKY15045DL.",
                    relatedPositions = listOf("21R"),
                ),
                GseAlert(
                    severity = AlertSeverity.INFO,
                    title = "Atención especial: STROLLER y WCHR",
                    message = "Entregar STROLLER en bodega 50 y verificar silla WCHR en 42R.",
                    relatedPositions = listOf("42R", "50"),
                ),
            ),
            largePalletCount = 5,
            akeCargoCount = 2,
            summaryLine = "5 Porta Palets estándar + 1 c/ seguros · 9 Dollys (1 Correo) · 1 Carreta Bulk",
        ),
    )

    VentarioOledTheme {
        Column(
            modifier = Modifier
                .background(VentarioColors.OledBlack)
                .padding(16.dp),
        ) {
            AnalyzerDashboard(
                result = previewResult,
                dedicateMailDolly = true,
                isSavedToHistory = false,
                onUldItemClick = {},
                onSaveReport = {},
                onCopyWhatsApp = {},
                onExportPdf = {},
            )
        }
    }
}
