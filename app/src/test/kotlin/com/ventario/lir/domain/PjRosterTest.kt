package com.ventario.lir.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class PjRosterTest {

    @Test
    fun roster_contains_all_shift_members() {
        assertEquals(11, PjRoster.members.size)
        assertEquals(4, PjRoster.membersFor(PjShift.TARDE).size)
        assertEquals(4, PjRoster.membersFor(PjShift.NOCHE).size)
        assertEquals(3, PjRoster.membersFor(PjShift.MANANA).size)
        assertEquals("13:00 – 22:00", PjShift.TARDE.timeRange)
        assertEquals("14:30 – 23:30", PjShift.NOCHE.timeRange)
        assertEquals("03:00 – 12:00", PjShift.MANANA.timeRange)
    }

    @Test
    fun roster_ids_are_unique_and_resolvable() {
        val ids = PjRoster.members.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        PjRoster.members.forEach { member ->
            assertEquals(member, PjRoster.memberById(member.id))
        }
        assertNull(PjRoster.memberById("no-existe"))
    }

    @Test
    fun errands_round_trip_keeps_preset_order() {
        val selected = setOf("Buscar dollys", "Enviar a carga y frío aéreo")
        val encoded = PjErrands.encode(selected)
        assertThat(encoded).isEqualTo("Enviar a carga y frío aéreo|Buscar dollys")
        assertEquals(selected, PjErrands.decode(encoded))
        assertThat(PjErrands.decode("")).isEmpty()
    }

    @Test
    fun codigo_is_one_hour_and_only_tarde_auto_starts() {
        val start = 1_000_000L
        assertThat(PjShift.TARDE.autoCodigo).isTrue()
        assertThat(PjShift.NOCHE.autoCodigo).isFalse()
        assertThat(PjShift.MANANA.autoCodigo).isFalse()
        assertThat(PjCodigo.endsAt(start)).isEqualTo(start + 3_600_000L)
        assertThat(PjCodigo.isActive(start, start)).isTrue()
        assertThat(PjCodigo.isActive(start, start + 3_599_999L)).isTrue()
        assertThat(PjCodigo.isFinished(start, start + 3_600_000L)).isTrue()
        assertThat(PjCodigo.isActive(start, start + 3_600_000L)).isFalse()
        assertThat(PjCodigo.isActive(null, start)).isFalse()
        assertThat(PjCodigo.isFinished(null, start)).isFalse()
    }

    @Test
    fun stored_codes_resolve_to_airline_and_area() {
        assertNotNull(PjRoster.airlineFromStoredCode(Airline.AIR_CANADA.name))
        assertEquals(Airline.DELTA, PjRoster.airlineFromStoredCode(Airline.DELTA.name))
        assertNull(PjRoster.airlineFromStoredCode(Airline.UNKNOWN.name))
        assertEquals(PjWorkArea.PEA, PjRoster.areaFromStoredCode("PEA"))
        assertEquals(PjWorkArea.CARGA, PjRoster.areaFromStoredCode("CARGA"))
        assertNull(PjRoster.areaFromStoredCode("BODEGA"))
    }
}
