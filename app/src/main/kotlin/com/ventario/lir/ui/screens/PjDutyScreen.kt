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
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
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
import androidx.compose.ui.text.input.KeyboardType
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
import com.ventario.lir.domain.PjSiata
import com.ventario.lir.domain.PjWorkArea
import com.ventario.lir.ui.components.AirlineLogoBadge
import com.ventario.lir.ui.components.OledCard
import com.ventario.lir.ui.components.TelemetryBadge
import com.ventario.lir.ui.components.visualStyle
import com.ventario.lir.ui.theme.VentarioColors
import com.ventario.lir.ui.theme.VentarioTextStyles
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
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
    siataSyncing: Boolean,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onToday: () -> Unit,
    onTogglePresence: (String) -> Unit,
    onToggleDayOff: (String) -> Unit,
    onScheduleCodigo: (String, Int, Int) -> Unit,
    onStartCodigoNow: (String) -> Unit,
    onClearCodigo: (String) -> Unit,
    onSyncSiata: () -> Unit,
    onLookupSiata: (String, String) -> Unit,
    onClearSiata: (String) -> Unit,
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

    val presentCount = duties.values.count { it.present && !it.dayOff }
    val dayOffCount = duties.values.count { it.dayOff }
    val codigoCount = duties.values.count {
        it.present && !it.dayOff && PjCodigo.isActive(it.codigoStartEpochMs, nowEpochMs)
    }
    val peaCount = duties.values.count {
        it.present && !it.dayOff && it.workArea == PjWorkArea.PEA.name
    }
    val cargaCount = duties.values.count {
        it.present && !it.dayOff && it.workArea == PjWorkArea.CARGA.name
    }
    val pendingCount = (PjRoster.members.size - presentCount - dayOffCount).coerceAtLeast(0)
    val lastSiataSync = duties.values
        .mapNotNull { it.siataCheckedAtEpochMs }
        .maxOrNull()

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

        item(key = "pj-siata") {
            PjSiataSyncCard(
                syncing = siataSyncing,
                enabled = isToday,
                lastSyncEpochMs = lastSiataSync,
                onSync = onSyncSiata,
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PjSummaryStat(
                        label = "Descanso",
                        value = dayOffCount.toString(),
                        accent = VentarioColors.VioletSpecial,
                        modifier = Modifier.weight(1f),
                    )
                    PjSummaryStat(
                        label = "Pendientes",
                        value = pendingCount.toString(),
                        accent = VentarioColors.TextMuted,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        PjShift.entries.forEach { shift ->
            val shiftMembers = PjRoster.membersFor(shift)
            val shiftPresent = shiftMembers.count {
                duties[it.id]?.present == true && duties[it.id]?.dayOff != true
            }
            val shiftDayOff = shiftMembers.count { duties[it.id]?.dayOff == true }

            item(key = "shift-${shift.name}") {
                PjShiftHeader(
                    shift = shift,
                    presentCount = shiftPresent,
                    totalCount = shiftMembers.size,
                    restCount = shiftDayOff,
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
                    isToday = isToday,
                    siataSyncing = siataSyncing,
                    onTogglePresence = { onTogglePresence(member.id) },
                    onToggleDayOff = { onToggleDayOff(member.id) },
                    onScheduleCodigo = { hour, minute ->
                        onScheduleCodigo(member.id, hour, minute)
                    },
                    onStartCodigoNow = { onStartCodigoNow(member.id) },
                    onClearCodigo = { onClearCodigo(member.id) },
                    onLookupSiata = { dni -> onLookupSiata(member.id, dni) },
                    onClearSiata = { onClearSiata(member.id) },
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
                text = "Los cambios se guardan automáticamente. El código se programa a la hora " +
                    "que elijas, dura 1 h y devuelve al personal a PEA. Marca Descanso para " +
                    "quien no labora hoy. Usa las flechas de fecha para revisar días anteriores.",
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
private fun PjSiataSyncCard(
    syncing: Boolean,
    enabled: Boolean,
    lastSyncEpochMs: Long?,
    onSync: () -> Unit,
) {
    OledCard(
        containerColor = VentarioColors.SurfaceDark,
        borderColor = VentarioColors.CyanFullLock.copy(alpha = 0.24f),
        contentPadding = PaddingValues(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = null,
                tint = VentarioColors.CyanFullLock,
                modifier = Modifier.size(20.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "SIATA · ASISTENCIA",
                    style = VentarioTextStyles.SectionEyebrow,
                    color = VentarioColors.CyanFullLock,
                )
                Text(
                    text = when {
                        !enabled -> "Disponible solo para el día de hoy."
                        lastSyncEpochMs != null -> "Última consulta: ${pjTime(lastSyncEpochMs)}"
                        else -> "DNI, turno, descanso y marca de ingreso."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = VentarioColors.TextMuted,
                )
            }
            if (syncing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = VentarioColors.CyanFullLock,
                    strokeWidth = 2.dp,
                )
            } else {
                TextButton(onClick = onSync, enabled = enabled) {
                    Text(
                        text = if (lastSyncEpochMs == null) "Sincronizar" else "Actualizar",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (enabled) {
                            VentarioColors.CyanFullLock
                        } else {
                            VentarioColors.TextDim
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun PjShiftHeader(
    shift: PjShift,
    presentCount: Int,
    totalCount: Int,
    restCount: Int,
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
        val activeTotal = (totalCount - restCount).coerceAtLeast(0)
        Column(horizontalAlignment = Alignment.End) {
            TelemetryBadge(
                text = "$presentCount / $activeTotal",
                accentColor = if (presentCount == activeTotal && activeTotal > 0) {
                    VentarioColors.EmeraldDolly
                } else {
                    accent
                },
            )
            if (restCount > 0) {
                Text(
                    text = "$restCount en descanso",
                    style = MaterialTheme.typography.labelSmall,
                    color = VentarioColors.VioletSpecial,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PjMemberCard(
    member: PjMember,
    duty: PjDutyEntity?,
    expanded: Boolean,
    nowEpochMs: Long,
    isToday: Boolean,
    siataSyncing: Boolean,
    onToggleExpanded: () -> Unit,
    onTogglePresence: () -> Unit,
    onToggleDayOff: () -> Unit,
    onScheduleCodigo: (Int, Int) -> Unit,
    onStartCodigoNow: () -> Unit,
    onClearCodigo: () -> Unit,
    onLookupSiata: (String) -> Unit,
    onClearSiata: () -> Unit,
    onAssignAirline: (Airline?) -> Unit,
    onSetFlightNumber: (String) -> Unit,
    onSetWorkArea: (PjWorkArea?) -> Unit,
    onToggleErrand: (String) -> Unit,
    onSetNotes: (String) -> Unit,
) {
    val dayOff = duty?.dayOff == true
    val present = duty?.present == true && !dayOff
    val borderColor = when {
        dayOff -> VentarioColors.VioletSpecial.copy(alpha = 0.5f)
        present -> VentarioColors.EmeraldDolly.copy(alpha = 0.45f)
        else -> VentarioColors.Hairline
    }
    val selectedErrands = remember(duty?.errandTags) {
        duty?.let { PjErrands.decode(it.errandTags) }.orEmpty()
    }
    val codigoStart = duty?.codigoStartEpochMs
    val codigoActive = present && PjCodigo.isActive(codigoStart, nowEpochMs)
    val codigoScheduled = present && PjCodigo.isScheduled(codigoStart, nowEpochMs)
    val codigoFinished = present && PjCodigo.isFinished(codigoStart, nowEpochMs)
    val siataDni = duty?.siataDni.orEmpty()
    val siataSituation = duty?.siataSituation.orEmpty()
    val siataAttendance = duty?.siataAttendance.orEmpty()
    val siataTime = PjSiata.attendanceTime(siataAttendance)
    val siataDayOff = PjSiata.isDayOff(siataSituation)
    val siataLabel = PjSiata.situationLabel(siataSituation)
    var showDniDialog by remember { mutableStateOf(false) }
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
                    when {
                        dayOff -> VentarioColors.VioletSpecial.copy(alpha = 0.07f)
                        present -> VentarioColors.EmeraldDolly.copy(alpha = 0.05f)
                        else -> Color.Transparent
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
                        text = when {
                            dayOff -> "DESCANSO"
                            present -> duty?.checkInEpochMs
                                ?.let { "PRESENTE · ${pjTime(it)}" }
                                ?: "PRESENTE"
                            else -> "PENDIENTE"
                        },
                        accentColor = when {
                            dayOff -> VentarioColors.VioletSpecial
                            present -> VentarioColors.EmeraldDolly
                            else -> VentarioColors.TextDim
                        },
                    )
                    Text(
                        text = when {
                            dayOff -> "No labora hoy"
                            assignment.isBlank() -> "Sin vuelo asignado"
                            else -> assignment
                        },
                        style = VentarioTextStyles.MonoSmall,
                        color = when {
                            dayOff -> VentarioColors.VioletSpecial
                            assignment.isBlank() -> VentarioColors.TextDim
                            else -> VentarioColors.TextSecondary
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
                            codigoScheduled -> "CÓDIGO · ${pjTime(codigoStart)}–${pjTime(PjCodigo.endsAt(codigoStart))}"
                            codigoFinished -> if (duty?.workArea == PjWorkArea.PEA.name) {
                                "CÓDIGO CUMPLIDO · PEA"
                            } else {
                                "CÓDIGO CUMPLIDO"
                            }
                            else -> "CÓDIGO"
                        },
                        accentColor = if (codigoActive || codigoScheduled) {
                            VentarioColors.AmberAlert
                        } else {
                            VentarioColors.TextDim
                        },
                    )
                }
                if (siataDni.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            text = "SIATA",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                            ),
                            color = VentarioColors.CyanFullLock,
                        )
                        Text(
                            text = when {
                                siataDayOff -> "DESCANSO"
                                siataTime != null -> "INGRESÓ $siataTime"
                                siataLabel == "FALTA" -> "FALTA"
                                else -> siataLabel
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                siataDayOff -> VentarioColors.VioletSpecial
                                siataTime != null -> VentarioColors.EmeraldDolly
                                siataLabel == "FALTA" -> VentarioColors.RoseBulk
                                else -> VentarioColors.TextMuted
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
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
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(start = 2.dp),
            ) {
                Checkbox(
                    checked = dayOff,
                    onCheckedChange = { onToggleDayOff() },
                    modifier = Modifier.size(24.dp),
                    colors = CheckboxDefaults.colors(
                        checkedColor = VentarioColors.VioletSpecial,
                        uncheckedColor = VentarioColors.TextMuted,
                        checkmarkColor = VentarioColors.OledBlack,
                    ),
                )
                Text(
                    text = "DESCANSO",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp),
                    color = if (dayOff) {
                        VentarioColors.VioletSpecial
                    } else {
                        VentarioColors.TextDim
                    },
                )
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (dayOff) {
                                VentarioColors.VioletSpecial.copy(alpha = 0.12f)
                            } else {
                                VentarioColors.SurfaceElevated
                            },
                        )
                        .border(
                            1.dp,
                            if (dayOff) {
                                VentarioColors.VioletSpecial.copy(alpha = 0.55f)
                            } else {
                                VentarioColors.Hairline
                            },
                            RoundedCornerShape(10.dp),
                        )
                        .clickable { onToggleDayOff() }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = dayOff,
                        onCheckedChange = { onToggleDayOff() },
                        colors = CheckboxDefaults.colors(
                            checkedColor = VentarioColors.VioletSpecial,
                            uncheckedColor = VentarioColors.TextMuted,
                            checkmarkColor = VentarioColors.OledBlack,
                        ),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "DESCANSO HOY",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (dayOff) {
                                VentarioColors.VioletSpecial
                            } else {
                                VentarioColors.TextSecondary
                            },
                        )
                        Text(
                            text = "No cuenta como presente ni código.",
                            style = MaterialTheme.typography.labelSmall,
                            color = VentarioColors.TextDim,
                        )
                    }
                }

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
                    present = present,
                    dayOff = dayOff,
                    isToday = isToday,
                    startEpochMs = codigoStart,
                    nowEpochMs = nowEpochMs,
                    onSchedule = onScheduleCodigo,
                    onStartNow = onStartCodigoNow,
                    onClear = onClearCodigo,
                )

                Text(
                    text = "SIATA · DNI / ASISTENCIA",
                    style = VentarioTextStyles.SectionEyebrow,
                    color = VentarioColors.TextMuted,
                )
                PjSiataSection(
                    duty = duty,
                    syncing = siataSyncing,
                    onOpenDniDialog = { showDniDialog = true },
                    onClear = onClearSiata,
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
                    text = "Los datos de SIATA se guardan solo en este dispositivo.",
                    style = MaterialTheme.typography.labelSmall,
                    color = VentarioColors.TextDim,
                )
            }
        }
    }

    if (showDniDialog) {
        PjDniDialog(
            initialDni = siataDni,
            onDismiss = { showDniDialog = false },
            onConfirm = { dni ->
                showDniDialog = false
                onLookupSiata(dni)
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PjCodigoControl(
    present: Boolean,
    dayOff: Boolean,
    isToday: Boolean,
    startEpochMs: Long?,
    nowEpochMs: Long,
    onSchedule: (Int, Int) -> Unit,
    onStartNow: () -> Unit,
    onClear: () -> Unit,
) {
    val active = present && PjCodigo.isActive(startEpochMs, nowEpochMs)
    val scheduled = present && PjCodigo.isScheduled(startEpochMs, nowEpochMs)
    val finished = present && PjCodigo.isFinished(startEpochMs, nowEpochMs)
    val accent = VentarioColors.AmberAlert
    var showPicker by remember { mutableStateOf(false) }
    val canEdit = present && !dayOff && isToday
    val status = when {
        dayOff -> "Descanso hoy · sin código"
        !present -> "Marca presente para habilitar el código"
        !isToday -> "Solo se programa para hoy"
        startEpochMs == null -> "Sin código programado"
        active -> "En código hasta ${pjTime(PjCodigo.endsAt(startEpochMs))}"
        scheduled -> "Programado · ${pjTime(startEpochMs)} a ${pjTime(PjCodigo.endsAt(startEpochMs))}"
        finished -> "Cumplido · ${pjTime(startEpochMs)} – ${pjTime(PjCodigo.endsAt(startEpochMs))}"
        else -> "Sin código programado"
    }

    Column(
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
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Column {
            Text(
                text = status,
                style = MaterialTheme.typography.labelLarge,
                color = if (active) accent else VentarioColors.TextSecondary,
            )
            Text(
                text = when {
                    dayOff -> "El descanso no genera código."
                    !present -> "Primero marca la llegada."
                    !isToday -> "Ve a hoy para programar el refrigerio."
                    startEpochMs == null -> "Elige la hora de salida a código; dura 1 h."
                    active -> "Al terminar vuelve a PEA si no tiene otra área."
                    scheduled -> "Puedes cambiarla o quitarla antes de la hora."
                    else -> "Cumplió su hora de refrigerio."
                },
                style = MaterialTheme.typography.labelSmall,
                color = VentarioColors.TextDim,
            )
        }
        if (canEdit) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PjSmallAction(
                    text = if (startEpochMs == null) "Elegir hora" else "Cambiar hora",
                    accent = accent,
                    onClick = { showPicker = true },
                )
                if (startEpochMs == null) {
                    PjSmallAction(
                        text = "Ahora",
                        accent = VentarioColors.EmeraldDolly,
                        onClick = onStartNow,
                    )
                } else {
                    PjSmallAction(
                        text = "Quitar",
                        accent = VentarioColors.TextSecondary,
                        onClick = onClear,
                    )
                }
            }
        }
    }

    if (showPicker) {
        val initial = startEpochMs?.let {
            Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalTime()
        } ?: LocalTime.now()
        val pickerState = rememberTimePickerState(
            initialHour = initial.hour,
            initialMinute = initial.minute,
            is24Hour = true,
        )
        AlertDialog(
            onDismissRequest = { showPicker = false },
            title = {
                Text(
                    text = "Hora del código",
                    color = VentarioColors.TextPrimary,
                )
            },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    TimePicker(state = pickerState)
                    Text(
                        text = "Dura 1 hora y luego vuelve a PEA.",
                        style = MaterialTheme.typography.labelSmall,
                        color = VentarioColors.TextMuted,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPicker = false
                        onSchedule(pickerState.hour, pickerState.minute)
                    },
                ) {
                    Text(text = "Programar", color = accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text(text = "Cancelar", color = VentarioColors.TextSecondary)
                }
            },
            containerColor = VentarioColors.SurfaceDark,
        )
    }
}

@Composable
private fun PjSmallAction(
    text: String,
    accent: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(accent.copy(alpha = 0.12f))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 7.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = accent,
        )
    }
}

@Composable
private fun PjSiataSection(
    duty: PjDutyEntity?,
    syncing: Boolean,
    onOpenDniDialog: () -> Unit,
    onClear: () -> Unit,
) {
    val dni = duty?.siataDni.orEmpty()
    val name = duty?.siataName.orEmpty()
    val area = duty?.siataArea.orEmpty()
    val cargo = duty?.siataCargo.orEmpty()
    val shift = duty?.siataShift.orEmpty()
    val situation = duty?.siataSituation.orEmpty()
    val attendance = duty?.siataAttendance.orEmpty()
    val attendanceTime = PjSiata.attendanceTime(attendance)
    val checkedAt = duty?.siataCheckedAtEpochMs
    val linked = dni.isNotBlank()
    val situationLabel = PjSiata.situationLabel(situation)
    val isDayOff = PjSiata.isDayOff(situation)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(VentarioColors.SurfaceElevated)
            .border(
                1.dp,
                if (linked) {
                    VentarioColors.CyanFullLock.copy(alpha = 0.35f)
                } else {
                    VentarioColors.Hairline
                },
                RoundedCornerShape(10.dp),
            )
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (!linked) {
            Text(
                text = "Sin DNI vinculado",
                style = MaterialTheme.typography.labelLarge,
                color = VentarioColors.TextSecondary,
            )
            Text(
                text = "SIATA no encontró este nombre automáticamente. Escribe su DNI " +
                    "para consultar turno, descanso y marca de ingreso.",
                style = MaterialTheme.typography.labelSmall,
                color = VentarioColors.TextDim,
            )
        } else {
            Text(
                text = name.ifBlank { "Vinculado a SIATA" },
                style = MaterialTheme.typography.labelLarge,
                color = VentarioColors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = buildString {
                    append("DNI $dni")
                    if (area.isNotBlank()) append(" · $area")
                },
                style = MaterialTheme.typography.labelSmall,
                color = VentarioColors.TextMuted,
            )
            val details = listOf(cargo, shift)
                .filter { it.isNotBlank() }
                .joinToString(" · ")
            if (details.isNotBlank()) {
                Text(
                    text = details,
                    style = MaterialTheme.typography.labelSmall,
                    color = VentarioColors.TextMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TelemetryBadge(
                    text = when {
                        isDayOff -> "DESCANSO"
                        attendanceTime != null -> "INGRESÓ $attendanceTime"
                        situationLabel == "FALTA" -> "FALTA"
                        else -> situationLabel
                    },
                    accentColor = when {
                        isDayOff -> VentarioColors.VioletSpecial
                        attendanceTime != null -> VentarioColors.EmeraldDolly
                        situationLabel == "FALTA" -> VentarioColors.RoseBulk
                        else -> VentarioColors.TextDim
                    },
                )
                if (checkedAt != null) {
                    Text(
                        text = "Actualizado ${pjTime(checkedAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = VentarioColors.TextDim,
                    )
                }
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TextButton(onClick = onOpenDniDialog, enabled = !syncing) {
                Text(
                    text = if (linked) "Cambiar DNI" else "Vincular DNI",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (syncing) VentarioColors.TextDim else VentarioColors.CyanFullLock,
                )
            }
            if (linked) {
                TextButton(onClick = onClear, enabled = !syncing) {
                    Text(
                        text = "Quitar vínculo",
                        style = MaterialTheme.typography.labelMedium,
                        color = VentarioColors.TextDim,
                    )
                }
            }
            if (syncing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    color = VentarioColors.CyanFullLock,
                    strokeWidth = 2.dp,
                )
            }
        }
    }
}

@Composable
private fun PjDniDialog(
    initialDni: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var value by remember(initialDni) { mutableStateOf(initialDni) }
    val cleanDni = value.filter { it.isDigit() }
    val valid = cleanDni.length in 6..10

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "DNI en SIATA",
                color = VentarioColors.TextPrimary,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = value,
                    onValueChange = { input ->
                        value = input.filter { it.isDigit() }.take(10)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("DNI") },
                    placeholder = { Text("Ej. 48740665") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done,
                    ),
                    colors = pjFieldColors(),
                    shape = RoundedCornerShape(10.dp),
                )
                Text(
                    text = "Se consulta el tablero público de SIATA. El dato se guarda " +
                        "solo en este equipo.",
                    style = MaterialTheme.typography.labelSmall,
                    color = VentarioColors.TextDim,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(cleanDni) },
                enabled = valid,
            ) {
                Text(
                    text = "Consultar",
                    color = if (valid) VentarioColors.CyanFullLock else VentarioColors.TextDim,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Cancelar", color = VentarioColors.TextSecondary)
            }
        },
        containerColor = VentarioColors.SurfaceDark,
    )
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
