package com.ventario.lir.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class PjSiataTest {

    @Test
    fun name_matching_uses_both_surnames_and_allows_a_different_first_name() {
        assertThat(
            PjSiata.matchesRosterName(
                "Lozano Honores, Jean",
                "LOZANO HONORES, YAIR ALEXANDER",
            ),
        ).isTrue()

        assertThat(
            PjSiata.matchesRosterName(
                "Delgado Avendaño, Luis",
                "CASTELO DELGADO, ALVARO BRUCE",
            ),
        ).isFalse()

        assertThat(
            PjSiata.matchesRosterName(
                "Pezua Cordova Brandon",
                "PEZUA CORDOVA, BRANDON",
            ),
        ).isTrue()
    }

    @Test
    fun find_match_does_not_guess_when_two_people_share_surnames() {
        val candidates = listOf(
            PjSiataPerson(dni = "1", name = "LOZANO HONORES, YAIR ALEXANDER"),
            PjSiataPerson(dni = "2", name = "LOZANO HONORES, JEAN CARLOS"),
        )
        assertThat(PjSiata.findMatch("Lozano Honores, Jean", candidates)).isNull()
    }

    @Test
    fun attendance_and_situation_are_parsed_for_the_ui() {
        assertThat(PjSiata.attendanceTime("13:57 - ")).isEqualTo("13:57")
        assertThat(PjSiata.attendanceTime(" - ")).isNull()
        assertThat(PjSiata.isDayOff("DESCANSO")).isTrue()
        assertThat(PjSiata.isPresent("A TIEMPO")).isTrue()
        assertThat(PjSiata.situationLabel("FALTA")).isEqualTo("FALTA")
        assertThat(PjSiata.situationLabel("")).isEqualTo("SIN ESTADO")
    }

    @Test
    fun roster_matches_all_real_rcOO_names() {
        val pairs = listOf(
            "Delgado Avendaño, Luis" to "DELGADO AVENDAÑO, LUIS HAROLD",
            "Lozano Honores, Jean" to "LOZANO HONORES, JEAN FRANCO MANUEL",
            "Pezua Cordova Brandon" to "PEZUA CORDOVA, BRANDON",
            "Sanchez Cotrina, Victor" to "SANCHEZ COTRINA, VICTOR ALEXANDER",
            "Pinedo Perez, Tailer" to "PINEDO PEREZ, TAILER",
            "Vasquez Arévalo, Oscar" to "VASQUEZ AREVALO, OSCAR FAUSTINO",
            "Villanueva Roncal, Harison" to "VILLANUEVA RONCAL, HARISON SAMIR",
            "Chavez Fachin, Christian" to "CHAVEZ FACHIN, CHRISTIAN JESUS",
            "Lopez Collantes, Jorge" to "LOPEZ COLLANTES, JORGE KENYI",
            "Machaca Mallqui, Jefferson" to "MACHACA MALLQUI, JEFFERSON ELMER",
            "Peña Mena, Goshua" to "PEÑA MENA, GOSHUA MICELLI LEMANUELLE",
        )
        val candidates = pairs.mapIndexed { index, (_, siataName) ->
            PjSiataPerson(dni = (index + 1).toString(), name = siataName)
        }
        pairs.forEach { (rosterName, siataName) ->
            val match = PjSiata.findMatch(rosterName, candidates)
            assertThat(match?.name).isEqualTo(siataName)
        }
    }

    @Test
    fun dni_match_ignores_formatting() {
        val candidates = listOf(
            PjSiataPerson(dni = "48740665", name = "LOZANO HONORES, YAIR ALEXANDER"),
        )
        assertThat(PjSiata.findMatchByDni("48 740 665", candidates)?.dni)
            .isEqualTo("48740665")
        assertThat(PjSiata.findMatchByDni("00000000", candidates)).isNull()
    }
}
