package com.ventario.lir.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PeaReportDao {

    @Query("SELECT * FROM pea_reports ORDER BY createdAtEpochMs DESC, id DESC")
    fun observeAllReports(): Flow<List<PeaReportEntity>>

    @Query("SELECT * FROM pea_reports WHERE id = :id LIMIT 1")
    suspend fun getReportById(id: Long): PeaReportEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReport(report: PeaReportEntity): Long

    @Query("DELETE FROM pea_reports WHERE id = :id")
    suspend fun deleteReportById(id: Long)

    @Query("UPDATE pea_reports SET isSynced = :synced WHERE id = :id")
    suspend fun markSynced(id: Long, synced: Boolean = true)

    @Query("SELECT * FROM station_inventory WHERE id = ${EquipmentInventoryEntity.SINGLETON_ID} LIMIT 1")
    fun observeInventory(): Flow<EquipmentInventoryEntity?>

    @Query("SELECT * FROM station_inventory WHERE id = ${EquipmentInventoryEntity.SINGLETON_ID} LIMIT 1")
    suspend fun getInventoryOnce(): EquipmentInventoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInventory(entity: EquipmentInventoryEntity)
}
