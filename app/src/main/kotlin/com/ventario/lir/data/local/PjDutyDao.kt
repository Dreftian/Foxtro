package com.ventario.lir.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PjDutyDao {

    @Query("SELECT * FROM pj_duties WHERE dutyDate = :dutyDate ORDER BY memberId ASC")
    fun observeDutiesForDate(dutyDate: String): Flow<List<PjDutyEntity>>

    @Query("SELECT * FROM pj_duties WHERE dutyDate = :dutyDate ORDER BY memberId ASC")
    suspend fun getDutiesForDate(dutyDate: String): List<PjDutyEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDuty(duty: PjDutyEntity)

    @Query("DELETE FROM pj_duties WHERE dutyDate = :dutyDate")
    suspend fun clearDutiesForDate(dutyDate: String)
}
