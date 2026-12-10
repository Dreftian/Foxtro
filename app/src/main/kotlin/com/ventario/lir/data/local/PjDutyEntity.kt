package com.ventario.lir.data.local

import androidx.room.Entity

/**
 * Offline daily record for one PJ crew member.
 * The composite key keeps one row per person per operational day.
 */
@Entity(
    tableName = "pj_duties",
    primaryKeys = ["memberId", "dutyDate"],
)
data class PjDutyEntity(
    val memberId: String,
    val dutyDate: String,
    val present: Boolean = false,
    val dayOff: Boolean = false,
    val checkInEpochMs: Long? = null,
    val codigoStartEpochMs: Long? = null,
    val airlineCode: String = "",
    val flightNumber: String = "",
    val workArea: String = "",
    val errandTags: String = "",
    val notes: String = "",
    val siataDni: String = "",
    val siataName: String = "",
    val siataArea: String = "",
    val siataCargo: String = "",
    val siataShift: String = "",
    val siataSituation: String = "",
    val siataAttendance: String = "",
    val siataCheckedAtEpochMs: Long? = null,
    val updatedAtEpochMs: Long = 0L,
)
