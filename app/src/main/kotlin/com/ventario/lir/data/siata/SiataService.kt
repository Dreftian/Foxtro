package com.ventario.lir.data.siata

import com.ventario.lir.domain.PjSiata
import com.ventario.lir.domain.PjSiataLookup
import com.ventario.lir.domain.PjSiataPerson
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate

/**
 * Read-only client for Talma's public SIATA tablet board.
 *
 * It uses the same public JSON endpoints that feed the TV/tablet screens:
 * no operator credentials, cookies or private sessions are stored.
 */
object SiataService {

    private const val TABLET_BASE = "https://sistemas.apptalma.com/SIATATABLETV2/Services/ServicioATAService.asmx/"
    private const val CONTROL_BASE = "https://sistemas.apptalma.com/SIATA/Services/GestionControlHE.asmx/"
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 30_000

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    @Serializable
    private data class Envelope<T>(val d: T? = null)

    @Serializable
    private data class PersonDto(
        @SerialName("ID_EMPL") val dni: String? = null,
        @SerialName("NOMBRE") val name: String? = null,
        @SerialName("DE_CATE") val category: String? = null,
        @SerialName("TURNO") val shift: String? = null,
        @SerialName("ASISTENCIA") val attendance: String? = null,
        @SerialName("SITUACION") val situation: String? = null,
    )

    @Serializable
    private data class OperatorDto(
        @SerialName("NOMBRE") val name: String? = null,
        @SerialName("DE_AREA") val area: String? = null,
        @SerialName("LIDER") val leader: String? = null,
        @SerialName("CARGO") val cargo: String? = null,
        @SerialName("ID_EMPL") val dni: String? = null,
    )

    @Serializable
    private data class MarkDto(
        @SerialName("DE_TURNO") val shift: String? = null,
        @SerialName("HORARIO") val scheduled: String? = null,
        @SerialName("MARCA") val marked: String? = null,
        @SerialName("TIPO") val type: String? = null,
        @SerialName("ESTADO") val state: String? = null,
    )

    /**
     * Pulls the whole RTAR board for the configured turns and merges duplicates.
     * A single empty/failed turn does not abort the rest of the sync.
     */
    suspend fun fetchRoster(): List<PjSiataPerson> {
        val merged = LinkedHashMap<String, PjSiataPerson>()
        var lastError: Throwable? = null
        var successfulCalls = 0

        PjSiata.TURN_CODES.forEach { turn ->
            try {
                val body = """{ pCO_TIPO_TURN: "$turn", pID_ROL_TURN: ${PjSiata.ROLE_RTAR}, SITUACION: 0, pID_EMPR_AERO: ${PjSiata.COMPANY_ID} }"""
                val text = post(TABLET_BASE, "Listar_Personal_Tablet", body)
                val response = json.decodeFromString<Envelope<List<PersonDto>>>(text)
                val people = response.d.orEmpty().mapNotNull { it.toDomain() }
                people.forEach { person ->
                    val key = person.dni.ifBlank { PjSiata.normalize(person.name) }
                    if (key.isNotBlank() && key !in merged) {
                        merged[key] = person
                    }
                }
                successfulCalls++
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                lastError = error
            }
        }

        if (successfulCalls == 0) {
            throw IOException("No se pudo consultar SIATA.", lastError)
        }
        return merged.values.toList()
    }

    /**
     * Consults one DNI: identity, area, cargo and today's entry/exit marks.
     * Returns null when SIATA does not recognize the DNI.
     */
    suspend fun lookupByDni(dni: String, date: LocalDate = LocalDate.now()): PjSiataLookup? {
        val cleanDni = dni.filter { it.isDigit() }
        require(cleanDni.length in 6..10) { "El DNI debe tener entre 6 y 10 dígitos." }

        val operatorText = post(CONTROL_BASE, "validadni", """{ dni: "$cleanDni" }""")
        val operator = json.decodeFromString<Envelope<OperatorDto>>(operatorText).d
            ?.takeIf { !it.name.isNullOrBlank() }
            ?: return null

        val marks = runCatching {
            val body = """{ dni: "$cleanDni", dia: ${date.dayOfMonth}, mes: ${date.monthValue}, anio: ${date.year} }"""
            val marksText = post(CONTROL_BASE, "ObtenerMarcacionPersonalxFecha", body)
            json.decodeFromString<Envelope<List<MarkDto>>>(marksText).d.orEmpty()
        }.getOrDefault(emptyList())

        val entry = marks.firstOrNull { it.type == "CM-ENT" && !it.marked.isNullOrBlank() }
        val exit = marks.firstOrNull { it.type == "CM-SAL" && !it.marked.isNullOrBlank() }
        val shift = marks.firstOrNull { !it.shift.isNullOrBlank() }?.shift.orEmpty()
        val entryMark = entry?.marked?.let(::timeOf)
        val exitMark = exit?.marked?.let(::timeOf)

        val person = PjSiataPerson(
            dni = operator.dni?.filter { it.isDigit() } ?: cleanDni,
            name = operator.name.orEmpty().trim(),
            category = operator.cargo.orEmpty().trim(),
            shift = shift.trim(),
            attendance = entryMark.orEmpty(),
            situation = when {
                entryMark != null -> "PRESENTE"
                else -> ""
            },
        )

        return PjSiataLookup(
            person = person,
            area = operator.area.orEmpty().trim(),
            leader = operator.leader.orEmpty().trim(),
            cargo = operator.cargo.orEmpty().trim(),
            entryMark = entryMark,
            exitMark = exitMark,
        )
    }

    private fun PersonDto.toDomain(): PjSiataPerson? {
        val cleanDni = dni.orEmpty().filter { it.isDigit() }
        val cleanName = name.orEmpty().trim()
        if (cleanDni.isBlank() || cleanName.isBlank()) return null
        return PjSiataPerson(
            dni = cleanDni,
            name = cleanName,
            category = category.orEmpty().trim(),
            shift = shift.orEmpty().trim(),
            attendance = attendance.orEmpty().trim(),
            situation = situation.orEmpty().trim(),
        )
    }

    private fun timeOf(raw: String): String? =
        PjSiata.attendanceTime(raw)

    private suspend fun post(base: String, method: String, body: String): String =
        withContext(Dispatchers.IO) {
            val bytes = body.toByteArray(Charsets.UTF_8)
            val connection = (URL(base + method).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "Foxtro-Android")
            }
            try {
                connection.outputStream.use { it.write(bytes) }
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                if (code !in 200..299) {
                    throw IOException("SIATA respondió HTTP $code.")
                }
                if (text.isBlank()) {
                    throw IOException("SIATA devolvió una respuesta vacía.")
                }
                text
            } finally {
                connection.disconnect()
            }
        }
}
