package com.ventario.lir.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Offline persisted PEA ramp setup report generated from a parsed LIR/CPM/LDM/Offload document.
 */
@Entity(tableName = "pea_reports")
data class PeaReportEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val createdAtEpochMs: Long,
    val airlineCode: String,
    val airlineName: String,
    val flightNumber: String,
    val flightDate: String,
    val aircraftType: String,
    val route: String,
    val peaStand: String?,
    val palletDolliesFullLocks: Int,
    val palletDolliesStandard: Int,
    val containerDollies: Int,
    val mailDollies: Int,
    val bulkCarts: Int,
    val hasOddAkeCargo: Boolean,
    val sourceType: String,
    val rawText: String,
    val serializedResultJson: String,
    val isSynced: Boolean = false,
)
