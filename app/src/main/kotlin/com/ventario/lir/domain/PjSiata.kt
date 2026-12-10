package com.ventario.lir.domain

/**
 * Read-only SIATA personnel snapshot used by the PJ tab.
 *
 * SIATA exposes a public tablet board with the crew's DNI, scheduled turn,
 * current situation (present, late, absent, day off) and check-in mark.
 * Foxtro keeps a copy only for the linked roster members and never uploads it.
 */
data class PjSiataPerson(
    val dni: String,
    val name: String,
    val category: String = "",
    val shift: String = "",
    val attendance: String = "",
    val situation: String = "",
) {
    val displayName: String get() = name.trim()
    val displayShift: String get() = shift.trim()
    val displayCategory: String get() = category.trim()
    val displaySituation: String get() = PjSiata.situationLabel(situation)
    val attendanceTime: String? get() = PjSiata.attendanceTime(attendance)
    val isDayOff: Boolean get() = PjSiata.isDayOff(situation)
}

/** Extra data returned by the per-DNI SIATA consultation. */
data class PjSiataLookup(
    val person: PjSiataPerson,
    val area: String = "",
    val leader: String = "",
    val cargo: String = "",
    val entryMark: String? = null,
    val exitMark: String? = null,
)

/**
 * Pure helpers for matching the local PJ roster against SIATA and for rendering
 * its status strings. Kept in the domain layer so it can be unit-tested offline.
 */
object PjSiata {

    /** RCOO role in the SIATA tablet board (the crew's real area). */
    const val ROLE_RCOO = 14

    /** Human-readable area stored with each linked crew member. */
    const val AREA_LABEL = "RCOO"

    /** Talma Lima company id used by the public tablet board. */
    const val COMPANY_ID = 1

    /** SIATA turn codes: 1=Día, 2=Tarde, 3=Noche, 4=Volante, 5=Descanso. */
    val TURN_CODES = listOf("1", "2", "3", "4", "5")

    fun normalize(text: String): String {
        val decomposed = java.text.Normalizer.normalize(text, java.text.Normalizer.Form.NFD)
        val builder = StringBuilder(decomposed.length)
        decomposed.forEach { char ->
            if (Character.getType(char) != Character.NON_SPACING_MARK.toInt()) {
                builder.append(char)
            }
        }
        return builder.toString()
            .uppercase()
            .replace(',', ' ')
            .replace('.', ' ')
            .replace('-', ' ')
            .replace('/', ' ')
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun tokens(text: String): List<String> =
        normalize(text).split(' ').filter { it.isNotBlank() }

    /**
     * Both surnames are enough to identify a crew member in SIATA: the system
     * may store a different first name (for example "Yair Alexander" vs "Jean").
     * When only one surname is available, the first name must also match.
     */
    fun matchesRosterName(rosterName: String, siataName: String): Boolean {
        val rosterSurnames = surnamesOf(rosterName)
        val siataSurnames = surnamesOf(siataName)
        if (rosterSurnames.isEmpty() || siataSurnames.isEmpty()) return false

        val surnamesMatch = rosterSurnames.all { it in siataSurnames }
        if (!surnamesMatch) return false
        if (rosterSurnames.size >= 2 && siataSurnames.size >= 2) return true

        val rosterGiven = givenNamesOf(rosterName)
        val siataGiven = givenNamesOf(siataName)
        return rosterGiven.isEmpty() ||
            siataGiven.isEmpty() ||
            rosterGiven.any { it in siataGiven } ||
            siataGiven.any { it in rosterGiven }
    }

    fun findMatch(rosterName: String, candidates: List<PjSiataPerson>): PjSiataPerson? {
        val matches = candidates.filter { matchesRosterName(rosterName, it.name) }
        return matches.singleOrNull()
    }

    fun findMatchByDni(dni: String, candidates: List<PjSiataPerson>): PjSiataPerson? {
        val clean = dni.filter { it.isDigit() }
        if (clean.isEmpty()) return null
        return candidates.firstOrNull { it.dni.filter { char -> char.isDigit() } == clean }
    }

    fun attendanceTime(raw: String): String? =
        Regex("""\b([0-2]?\d:[0-5]\d)\b""")
            .find(raw)
            ?.groupValues
            ?.getOrNull(1)

    fun isDayOff(situation: String): Boolean =
        normalize(situation).contains("DESCANSO")

    fun isPresent(situation: String): Boolean {
        val label = normalize(situation)
        return label == "ANTES" ||
            label == "A TIEMPO" ||
            label == "TARDE" ||
            label == "PRESENTE" ||
            label == "INGRESO"
    }

    fun situationLabel(raw: String): String {
        val label = normalize(raw)
        return when {
            label.isBlank() -> "SIN ESTADO"
            label.contains("DESCANSO") -> "DESCANSO"
            label.contains("FALTA") -> "FALTA"
            label == "ANTES" -> "ANTES"
            label == "A TIEMPO" -> "A TIEMPO"
            label == "TARDE" -> "TARDE"
            label == "PRESENTE" -> "PRESENTE"
            else -> raw.trim().uppercase()
        }
    }

    private fun surnamesOf(name: String): List<String> {
        val normalized = normalize(name)
        if (normalized.isBlank()) return emptyList()
        val beforeComma = name.substringBefore(',').trim()
        if (beforeComma.isNotEmpty() && name.contains(',')) {
            return tokens(beforeComma)
        }
        val all = tokens(normalized)
        return when {
            all.size >= 3 -> all.take(2)
            all.size == 2 -> all.take(1)
            else -> all
        }
    }

    private fun givenNamesOf(name: String): List<String> {
        val normalized = normalize(name)
        if (normalized.isBlank()) return emptyList()
        if (name.contains(',')) {
            return tokens(name.substringAfter(','))
        }
        val all = tokens(normalized)
        return if (all.size >= 3) all.drop(2) else emptyList()
    }
}
