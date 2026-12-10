package com.ventario.lir.domain

/**
 * Fixed ramp crew roster for the PJ control panel.
 * Shifts and names follow the operator's lineup for LIM (Talma / LAP).
 */
enum class PjShift(
    val label: String,
    val timeRange: String,
) {
    TARDE("Turno tarde", "13:00 – 22:00"),
    NOCHE("Turno noche", "14:30 – 23:30"),
    MANANA("Turno mañana", "03:00 – 12:00"),
}

/**
 * One-hour refreshment break ("código").
 * The operator always chooses the start time manually; the app only counts the hour
 * and returns the crew member to PEA when it ends.
 */
object PjCodigo {
    const val DURATION_MS = 60L * 60L * 1000L

    fun endsAt(startEpochMs: Long): Long = startEpochMs + DURATION_MS

    fun isActive(startEpochMs: Long?, nowEpochMs: Long): Boolean =
        startEpochMs != null &&
            nowEpochMs >= startEpochMs &&
            nowEpochMs < endsAt(startEpochMs)

    fun isFinished(startEpochMs: Long?, nowEpochMs: Long): Boolean =
        startEpochMs != null && nowEpochMs >= endsAt(startEpochMs)

    fun isScheduled(startEpochMs: Long?, nowEpochMs: Long): Boolean =
        startEpochMs != null && nowEpochMs < startEpochMs
}

data class PjMember(
    val id: String,
    val name: String,
    val shift: PjShift,
)

/** Work location assigned to a crew member for the day. */
enum class PjWorkArea(val label: String) {
    PEA("PEA"),
    CARGA("Carga"),
}

/**
 * Quick errands an operator can assign to a crew member.
 * Stored as a compact string in Room so the record survives offline.
 */
object PjErrands {
    const val SEPARATOR = "|"

    val presets = listOf(
        "Enviar a carga y frío aéreo",
        "Buscar portapalets",
        "Buscar dollys",
        "Buscar carretas bulk",
        "Apoyo en PEA",
        "Trasladar equipaje / correo",
    )

    fun encode(tags: Set<String>): String =
        presets.filter { it in tags }
            .joinToString(SEPARATOR)

    fun decode(raw: String): Set<String> =
        raw.split(SEPARATOR)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()
}

object PjRoster {

    val members: List<PjMember> = listOf(
        PjMember(
            id = "delgado-avendano-luis",
            name = "Delgado Avendaño, Luis",
            shift = PjShift.TARDE,
        ),
        PjMember(
            id = "lozano-honores-jean",
            name = "Lozano Honores, Jean",
            shift = PjShift.TARDE,
        ),
        PjMember(
            id = "pezua-cordova-brandon",
            name = "Pezua Cordova Brandon",
            shift = PjShift.TARDE,
        ),
        PjMember(
            id = "sanchez-cotrina-victor",
            name = "Sanchez Cotrina, Victor",
            shift = PjShift.TARDE,
        ),
        PjMember(
            id = "pinedo-parez-tailer",
            name = "Pinedo Perez, Tailer",
            shift = PjShift.NOCHE,
        ),
        PjMember(
            id = "vasquez-arevalo-oscar",
            name = "Vasquez Arévalo, Oscar",
            shift = PjShift.NOCHE,
        ),
        PjMember(
            id = "villanueva-roncal-harison",
            name = "Villanueva Roncal, Harison",
            shift = PjShift.NOCHE,
        ),
        PjMember(
            id = "chavez-fachin-christian",
            name = "Chavez Fachin, Christian",
            shift = PjShift.NOCHE,
        ),
        PjMember(
            id = "lopez-collantes-jorge",
            name = "Lopez Collantes, Jorge",
            shift = PjShift.MANANA,
        ),
        PjMember(
            id = "machaca-mallqui-jefferson",
            name = "Machaca Mallqui, Jefferson",
            shift = PjShift.MANANA,
        ),
        PjMember(
            id = "pena-mena-goshua",
            name = "Peña Mena, Goshua",
            shift = PjShift.MANANA,
        ),
    )

    fun membersFor(shift: PjShift): List<PjMember> =
        members.filter { it.shift == shift }

    fun memberById(id: String): PjMember? =
        members.firstOrNull { it.id == id }

    fun airlineFromStoredCode(code: String): Airline? =
        Airline.entries.firstOrNull { it.name == code && it != Airline.UNKNOWN }

    fun areaFromStoredCode(code: String): PjWorkArea? =
        PjWorkArea.entries.firstOrNull { it.name == code }
}
