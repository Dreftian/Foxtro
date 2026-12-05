package com.ventario.lir.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Singleton offline GSE station inventory and operator preferences for Talma / LAP LIM.
 */
@Entity(tableName = "station_inventory")
data class EquipmentInventoryEntity(
    @PrimaryKey
    val id: Int = SINGLETON_ID,
    val fullLockAvailable: Int? = null,
    val standardAvailable: Int? = null,
    val containerDolliesAvailable: Int? = null,
    val bulkCartsAvailable: Int? = null,
    val dedicateMailDolly: Boolean = false,
    val stationLabel: String = DEFAULT_STATION_LABEL,
    val supervisorName: String = "",
    val updatedAtEpochMs: Long = 0L,
) {
    companion object {
        const val SINGLETON_ID = 1
        const val DEFAULT_STATION_LABEL = "LIM · Talma / LAP"
    }
}
