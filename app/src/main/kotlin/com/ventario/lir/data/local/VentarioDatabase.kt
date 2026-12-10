package com.ventario.lir.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        PeaReportEntity::class,
        EquipmentInventoryEntity::class,
        PjDutyEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class VentarioDatabase : RoomDatabase() {

    abstract fun peaReportDao(): PeaReportDao

    abstract fun pjDutyDao(): PjDutyDao

    companion object {
        private const val DATABASE_NAME = "ventario_pea.db"

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `pj_duties` (
                        `memberId` TEXT NOT NULL,
                        `dutyDate` TEXT NOT NULL,
                        `present` INTEGER NOT NULL,
                        `checkInEpochMs` INTEGER,
                        `codigoStartEpochMs` INTEGER,
                        `airlineCode` TEXT NOT NULL,
                        `flightNumber` TEXT NOT NULL,
                        `workArea` TEXT NOT NULL,
                        `errandTags` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`memberId`, `dutyDate`)
                    )
                    """.trimIndent(),
                )
            }
        }

        @Volatile
        private var instance: VentarioDatabase? = null

        fun getInstance(context: Context): VentarioDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    VentarioDatabase::class.java,
                    DATABASE_NAME,
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
