package com.ventario.lir.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        PeaReportEntity::class,
        EquipmentInventoryEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class VentarioDatabase : RoomDatabase() {

    abstract fun peaReportDao(): PeaReportDao

    companion object {
        private const val DATABASE_NAME = "ventario_pea.db"

        @Volatile
        private var instance: VentarioDatabase? = null

        fun getInstance(context: Context): VentarioDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    VentarioDatabase::class.java,
                    DATABASE_NAME,
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
