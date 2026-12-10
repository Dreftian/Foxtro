package com.ventario.lir.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ventario.lir.data.local.PjDutyEntity
import com.ventario.lir.domain.Airline
import com.ventario.lir.domain.PjCodigo
import com.ventario.lir.domain.PjErrands
import com.ventario.lir.domain.PjMember
import com.ventario.lir.domain.PjRoster
import com.ventario.lir.domain.PjShift
import com.ventario.lir.domain.PjWorkArea
import com.ventario.lir.ui.components.AirlineLogoBadge
import com.ventario.lir.ui.components.OledCard
import com.ventario.lir.ui.components.TelemetryBadge
import com.ventario.lir.ui.components.visualStyle
import com.ventario.lir.ui.theme.VentarioColors
import com.ventario.lir.ui.theme.VentarioTextStyles
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

private val PjShiftAccent: (PjShift) -> Color = { shift ->
    when (shift) {
        PjShift.TARDE -> VentarioColors.CyanFullLock
        PjShift.NOCHE -> VentarioColors.VioletSpecial
        PjShift.MANANA -> VentarioColors.AmberAlert
    }
}

/**
 * Tab PJ: daily control of the ramp crew roster.
 * Presence is checked instantly and every assignment is saved offline by date.
 */
@Composable
fun PjDutyScreen(
    dateKey: String,
    isToday: Boolean,
    duties: Map<String, PjDutyEntity>,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onToday: () -> Unit,
    onTogglePresence: (String) -> Unit,
    onToggleCodigo: (String) -> Unit,
    onAssignAirline: (String, Airline?) -> Unit,
    onSetFlightNumber: (String, String) -> Unit,
    onSetWorkArea: (String, PjWorkArea?) -> Unit,
    onToggleErrand: (String, String) -> Unit,
    onSetNotes: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expandedMemberId by remember { mutableStateOf<String?>(null) }
    var nowEpochMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            nowEpochMs = System.currentTimeMillis()
        }
    }
    // Refresh immediately when a check-in or código change arrives, instead of
    // waiting up to 30 s for the next tick.
    LaunchedEffect(duties) {
        nowEpochMs = System.currentTimeMillis()
    }

    val presentCount = duties.values.count { it.present }
    val codigoCount = duties.values.count {
        it.present && PjCodigo.isActive(it.codigoStartEpochMs, nowEpochMs)
    }
    val peaCount = duties.values.count { it.present && it.workArea == PjWorkArea.PEA.name }
    val cargaCount = duties.values.count { it.present && it.workArea == PjWorkArea.CARGA.name }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent),
        contentPadding = PaddingValues(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "pj-header") {
            Column {
                Text(
                    text = "PJ · Personal de jornada",
                    style = MaterialTheme.typography.headlineSmall,
                    color = VentarioColors.TextPrimary,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Presencia, mandados y vuelo asignado del equipo de rampa. " +
                        "Cada día se guarda en el dispositivo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = VentarioColors.TextMuted,
                )
            }
        }

        item(key = "pj-date") {
            PjDateCard(
                dateKey = dateKey,
                isToday = isToday,
                onPreviousDay = onPreviousDay,
                onNextDay = onNextDay,
                onToday = onToday,
            )
        }

        item(key = "pj-summary") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PjSummaryStat(
                        label = "Presentes",
                        value = "$presentCount/${PjRoster.members.size}",
                        accent = VentarioColors.EmeraldDolly,
                        modifier = Modifier.weight(1f),
                    )
                    PjSummaryStat(
                        label = "En código",
                        value = codigoCount.toString(),
                        accent = VentarioColors.AmberAlert,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PjSummaryStat(
                        label = "En PEA",
                        value = peaCount.toString(),
                        accent = VentarioColors.CyanFullLock,
                        modifier = Modifier.weight(1f),
                    )
                    PjSummaryStat(
                        label = "En carga",
                        value = cargaCount.toString(),
                        accent = VentarioColors.AmberAlert,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        PjShift.entries.forEach { shift ->
            val shiftMembers = PjRoster.membersFor(shift)
            val shiftPresent = shiftMembers.count { duties[it.id]?.present == true }

            item(key = "shift-${shift.name}") {
                PjShiftHeader(
                    shift = shift,
                    presentCount = shiftPresent,
                    totalCount = shiftMembers.size,
                )
            }

            items(shiftMembers, key = { it.id }) { member ->
                PjMemberCard(
                    member = member,
                    duty = duties[member.id],
                    expanded = expandedMemberId == member.id,
                    onToggleExpanded = {
                        expandedMemberId = if (expandedMemberId == member.id) null else member.id
                    },
                    nowEpochMs = nowEpochMs,
                    onTogglePresence = { onTogglePresence(member.id) },
                    onToggleCodigo = { onToggleCodigo(member.id) },
                    onAssignAirline = { airline -> onAssignAirline(member.id, airline) },
                    onSetFlightNumber = { flight -> onSetFlightNumber(member.id, flight) },
                    onSetWorkArea = { area -> onSetWorkArea(member.id, area) },
                    onToggleErrand = { errand -> onToggleErrand(member.id, errand) },
                    onSetNotes = { notes -> onSetNotes(member.id, notes) },
                )
            }
        }

        item(key = "pj-footer") {
            Text(
                text = "Los cambios se guardan automáticamente. El código del turno 13:00–22:00 " +
                    "se activa al marcar presente, dura 1 h y devuelve al personal a PEA. " +
                    "Usa las flechas de fecha para revisar días anteriores.",
                style = MaterialTheme.typography.labelSmall,
                color = VentarioColors.TextDim,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun PjDateCard(
    dateKey: String,
    isToday: Boolean,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onToday: () -> Unit,
) {
    val parsedDate = remember(dateKey) {
        runCatching { LocalDate.parse(dateKey) }.getOrNull()
    }
    val label = remember(parsedDate) {
        parsedDate?.format(DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale("es", "PE")))
            ?.replaceFirstChar { it.uppercase(Locale("es", "PE")) }
            ?: dateKey
    }

    OledCard(
        containerColor = VentarioColors.SurfaceDark,
        borderColor = VentarioColors.CyanFullLock.copy(alpha = 0.28f),
        contentPadding = PaddingValues(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PjDayArrow(
                icon = Icons.Rounded.ChevronLeft,
                contentDescription = "Día anterior",
                onClick = onPreviousDay,
            )
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium,
                    color = VentarioColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (isToday) "HOY" else "Registro histórico · editable",
                    style = VentarioTextStyles.TelemetryTag.copy(fontSize = 9.sp),
                    color = if (isToday) VentarioColors.EmeraldDolly else VentarioColors.TextMuted,
                )
            }
            PjDayArrow(
                icon = Icons.Rounded.ChevronRight,
                contentDescription = "Día siguiente",
                onClick = onNextDay,
            )
        }
        if (!isToday) {
            TextButton(
                onClick = onToday,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Text(
                    text = "Volver a hoy",
                    color = VentarioColors.CyanFullLock,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
private fun PjDayArrow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(VentarioColors.SurfaceElevated)
            .border(1.dp, VentarioColors.HairlineBright, RoundedCornerShape(11.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = VentarioColors.TextSecondary,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun PjSummaryStat(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(accent.copy(alpha = 0.08f))
            .border(1.dp, accent.copy(alpha = 0.24f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Text(
            text = value,
            style = VentarioTextStyles.KpiCompactNumber.copy(fontSize = 21.sp),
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
private fun PjShiftHeader(
    shift: PjShift,
    presentCount: Int,
    totalCount: Int,
) {
    val accent = PjShiftAccent(shift)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(30.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(accent),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = shift.label.uppercase(),
                style = VentarioTextStyles.SectionEyebrow,
                color = accent,
            )
            Text(
                text = shift.timeRange,
                style = MaterialTheme.typography.titleSmall,
                color = VentarioColors.TextPrimary,
            )
        }
        TelemetryBadge(
            text = "$presentCount / $totalCount",
            accentColor = if (presentCount == totalCount) {
                VentarioColors.EmeraldDolly
            } else {
                accent
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PjMemberCard(
    member: PjMember,
    duty: PjDutyEntity?,
    expanded: Boolean,
    nowEpochMs: Long,
    onToggleExpanded: () -> Unit,
    onTogglePresence: () -> Unit,
    onToggleCodigo: () -> Unit,
    onAssignAirline: (Airline?) -> Unit,
    onSetFlightNumber: (String) -> Unit,
    onSetWorkArea: (PjWorkArea?) -> Unit,
    onToggleErrand: (String) -> Unit,
    onSetNotes: (String) -> Unit,
) {
    val present = duty?.present == true
    val borderColor = if (present) {
        VentarioColors.EmeraldDolly.copy(alpha = 0.45f)
    } else {
        VentarioColors.Hairline
    }
    val selectedErrands = remember(duty?.errandTags) {
        duty?.let { PjErrands.decode(it.errandTags) }.orEmpty()
    }
    val codigoStart = duty?.codigoStartEpochMs
    val codigoActive = present && PjCodigo.isActive(codigoStart, nowEpochMs)
    val codigoFinished = present && PjCodigo.isFinished(codigoStart, nowEpochMs)
    val airline = PjRoster.airlineFromStoredCode(duty?.airlineCode.orEmpty())
    val workArea = PjRoster.areaFromStoredCode(duty?.workArea.orEmpty())
    val assignment = buildList {
        airline?.let { carrier ->
            val flight = duty?.flightNumber.orEmpty().trim()
            add(
                if (flight.isNotEmpty()) {
                    "${pjAirlineShortLabel(carrier)} $flight"
                } else {
                    pjAirlineShortLabel(carrier)
                },
            )
        }
        workArea?.let { add(it.label) }
    }.joinToString(" · ")

    OledCard(
        containerColor = VentarioColors.SurfaceDark,
        borderColor = borderColor,
        contentPadding = PaddingValues(0.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    if (present) {
                        VentarioColors.EmeraldDolly.copy(alpha = 0.05f)
                    } else {
                        Color.Transparent
                    },
                )
                .clickable(onClick = onToggleExpanded)
                .padding(start = 2.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = present,
                onCheckedChange = { onTogglePresence() },
                colors = CheckboxDefaults.colors(
                    checkedColor = VentarioColors.EmeraldDolly,
                    uncheckedColor = VentarioColors.TextMuted,
                    checkmarkColor = VentarioColors.OledBlack,
                ),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = member.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = VentarioColors.TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    TelemetryBadge(
                        text = if (present) {
                            duty?.checkInEpochMs?.let { "PRESENTE · ${pjTime(it)}" } ?: "PRESENTE"
                        } else {
                            "PENDIENTE"
                        },
                        accentColor = if (present) {
                            VentarioColors.EmeraldDolly
                        } else {
                            VentarioColors.TextDim
                        },
                    )
                    Text(
                        text = assignment.ifBlank { "Sin vuelo asignado" },
                        style = VentarioTextStyles.MonoSmall,
                        color = if (assignment.isBlank()) {
                            VentarioColors.TextDim
                        } else {
                            VentarioColors.TextSecondary
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (codigoStart != null && present) {
                    Spacer(modifier = Modifier.height(3.dp))
                    TelemetryBadge(
                        text = when {
                            codigoActive -> "CÓDIGO · hasta ${pjTime(PjCodigo.endsAt(codigoStart))}"
                            codigoFinished -> if (duty?.workArea == PjWorkArea.PEA.name) {
                                "CÓDIGO CUMPLIDO · PEA"
                            } else {
                                "CÓDIGO CUMPLIDO"
                            }
                            else -> "CÓDIGO PROGRAMADO"
                        },
                        accentColor = if (codigoActive) {
                            VentarioColors.AmberAlert
                        } else {
                            VentarioColors.TextDim
                        },
                    )
                }
                if (selectedErrands.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "Mandados: ${selectedErrands.joinToString(" · ")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = VentarioColors.VioletSpecial,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!duty?.notes.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Nota: ${duty?.notes.orEmpty()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = VentarioColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(
                imageVector = Icons.Rounded.ExpandMore,
                contentDescription = if (expanded) "Ocultar asignación" else "Editar asignación",
                tint = if (expanded) VentarioColors.CyanFullLock else VentarioColors.TextMuted,
                modifier = Modifier
                    .size(22.dp)
                    .padding(start = 2.dp),
            )
        }

        if (expanded) {
            HorizontalDivider(color = VentarioColors.Hairline, thickness = 1.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                Text(
                    text = "AEROLÍNEA / VUELO",
                    style = VentarioTextStyles.SectionEyebrow,
                    color = VentarioColors.TextMuted,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PjAirlines.forEach { carrier ->
                        PjAirlineChip(
                            airline = carrier,
                            selected = airline == carrier,
                            onClick = {
                                onAssignAirline(if (airline == carrier) null else carrier)
                            },
                        )
                    }
                }

                OutlinedTextField(
                    value = duty?.flightNumber.orEmpty(),
                    onValueChange = onSetFlightNumber,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("N.º de vuelo") },
                    placeholder = { Text("Ej. DL151 · AF500 · KL743 · AC0088") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        imeAction = ImeAction.Done,
                    ),
                    colors = pjFieldColors(),
                    shape = RoundedCornerShape(10.dp),
                )

                Text(
                    text = "DESTINO OPERATIVO",
                    style = VentarioTextStyles.SectionEyebrow,
                    color = VentarioColors.TextMuted,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PjWorkArea.entries.forEach { area ->
                        val accent = when (area) {
                            PjWorkArea.PEA -> VentarioColors.CyanFullLock
                            PjWorkArea.CARGA -> VentarioColors.AmberAlert
                        }
                        val selected = workArea == area
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (selected) {
                                        accent.copy(alpha = 0.15f)
                                    } else {
                                        VentarioColors.SurfaceElevated
                                    },
                                )
                                .border(
                                    1.dp,
                                    if (selected) accent.copy(alpha = 0.65f) else VentarioColors.Hairline,
                                    RoundedCornerShape(10.dp),
                                )
                                .clickable { onSetWorkArea(if (selected) null else area) }
                                .padding(vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(14.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            Text(
                                text = area.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) accent else VentarioColors.TextSecondary,
                            )
                        }
                    }
                }

                Text(
                    text = "CÓDIGO / REFRIGERIO",
                    style = VentarioTextStyles.SectionEyebrow,
                    color = VentarioColors.TextMuted,
                )
                PjCodigoControl(
                    shift = member.shift,
                    present = present,
                    startEpochMs = codigoStart,
                    nowEpochMs = nowEpochMs,
                    onToggle = onToggleCodigo,
                )

                Text(
                    text = "MANDADOS",
                    style = VentarioTextStyles.SectionEyebrow,
                    color = VentarioColors.TextMuted,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PjErrands.presets.forEach { errand ->
                        PjErrandChip(
                            label = errand,
                            selected = errand in selectedErrands,
                            onClick = { onToggleErrand(errand) },
                        )
                    }
                }

                OutlinedTextField(
                    value = duty?.notes.orEmpty(),
                    onValueChange = onSetNotes,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Otros mandados / observaciones") },
                    placeholder = {
                        Text("Ej. llevar dolly a PEA 12, apoyar descarga en bodega 51...")
                    },
                    minLines = 2,
                    maxLines = 4,
                    colors = pjFieldColors(),
                    shape = RoundedCornerShape(10.dp),
                )

                Text(
                    text = "Se guarda automáticamente en este dispositivo.",
                    style = MaterialTheme.typography.labelSmall,
                    color = VentarioColors.TextDim,
                )
            }
        }
    }
}

@Composable
private fun PjCodigoControl(
    shift: PjShift,
    present: Boolean,
    startEpochMs: Long?,
    nowEpochMs: Long,
    onToggle: () -> Unit,
) {
    val active = present && PjCodigo.isActive(startEpochMs, nowEpochMs)
    val finished = present && PjCodigo.isFinished(startEpochMs, nowEpochMs)
    val accent = VentarioColors.AmberAlert
    val status = when {
        !present -> "Marca presente para habilitar el código"
        startEpochMs == null -> "Sin código registrado"
        active -> "En código hasta ${pjTime(PjCodigo.endsAt(startEpochMs))}"
        finished -> "Cumplido · ${pjTime(startEpochMs)} – ${pjTime(PjCodigo.endsAt(startEpochMs))}"
        else -> "Código programado"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (active) accent.copy(alpha = 0.12f) else VentarioColors.SurfaceElevated,
            )
            .border(
                1.dp,
                if (active) accent.copy(alpha = 0.55f) else VentarioColors.Hairline,
                RoundedCornerShape(10.dp),
            )
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = status,
                style = MaterialTheme.typography.labelLarge,
                color = if (active) accent else VentarioColors.TextSecondary,
            )
            Text(
                text = when {
                    !present -> "El código se registra después de marcar llegada"
                    shift.autoCodigo -> "Automático al marcar presente · 1 h y vuelve a PEA"
                    else -> "Manual · 1 h · tú confirmas el retorno a PEA"
                },
                style = MaterialTheme.typography.labelSmall,
                color = VentarioColors.TextDim,
            )
        }
        if (present) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (startEpochMs == null) {
                            accent.copy(alpha = 0.18f)
                        } else {
                            VentarioColors.OledBlack
                        },
                    )
                    .border(
                        1.dp,
                        if (startEpochMs == null) {
                            accent.copy(alpha = 0.65f)
                        } else {
                            VentarioColors.HairlineBright
                        },
                        RoundedCornerShape(8.dp),
                    )
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 11.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = if (startEpochMs == null) "Activar" else "Quitar",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (startEpochMs == null) accent else VentarioColors.TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun PjAirlineChip(
    airline: Airline,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val style = airline.visualStyle()
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(
                if (selected) {
                    style.primaryColor.copy(alpha = 0.18f)
                } else {
                    VentarioColors.SurfaceElevated
                },
            )
            .border(
                1.dp,
                if (selected) style.primaryColor.copy(alpha = 0.7f) else VentarioColors.Hairline,
                RoundedCornerShape(9.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        AirlineLogoBadge(airline = airline, size = 18.dp)
        Text(
            text = pjAirlineShortLabel(airline),
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) style.primaryColor else VentarioColors.TextSecondary,
            maxLines = 1,
        )
    }
}

@Composable
private fun PjErrandChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(
                if (selected) {
                    VentarioColors.VioletSpecial.copy(alpha = 0.16f)
                } else {
                    VentarioColors.SurfaceElevated
                },
            )
            .border(
                1.dp,
                if (selected) {
                    VentarioColors.VioletSpecial.copy(alpha = 0.65f)
                } else {
                    VentarioColors.Hairline
                },
                RoundedCornerShape(9.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = VentarioColors.VioletSpecial,
                modifier = Modifier.size(13.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) {
                VentarioColors.VioletSpecial
            } else {
                VentarioColors.TextSecondary
            },
            maxLines = 1,
        )
    }
}

@Composable
private fun pjFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = VentarioColors.OledBlack,
    unfocusedContainerColor = VentarioColors.OledBlack,
    focusedBorderColor = VentarioColors.CyanFullLock,
    unfocusedBorderColor = VentarioColors.HairlineBright,
    focusedTextColor = VentarioColors.TextPrimary,
    unfocusedTextColor = VentarioColors.TextPrimary,
    focusedLabelColor = VentarioColors.CyanFullLock,
    unfocusedLabelColor = VentarioColors.TextMuted,
    focusedPlaceholderColor = VentarioColors.TextDim,
    unfocusedPlaceholderColor = VentarioColors.TextDim,
)

private val PjAirlines = listOf(
    Airline.DELTA,
    Airline.AIR_FRANCE,
    Airline.KLM,
    Airline.AIR_CANADA,
)

private fun pjAirlineShortLabel(airline: Airline): String = when (airline) {
    Airline.DELTA -> "DELTA"
    Airline.AIR_FRANCE -> "AIRFRANCE"
    Airline.KLM -> "KLM"
    Airline.AIR_CANADA -> "CANADA"
    Airline.UNKNOWN -> "OTRA"
}

private fun pjTime(epochMs: Long): String = runCatching {
    SimpleDateFormat("HH:mm", Locale("es", "PE")).format(Date(epochMs))
}.getOrDefault("—")
