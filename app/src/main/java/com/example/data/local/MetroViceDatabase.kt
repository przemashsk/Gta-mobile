package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        PlayerProfileEntity::class,
        VehicleConfigEntity::class,
        MissionProgressEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class MetroViceDatabase : RoomDatabase() {
    abstract fun playerProfileDao(): PlayerProfileDao
    abstract fun vehicleConfigDao(): VehicleConfigDao
    abstract fun missionProgressDao(): MissionProgressDao

    companion object {
        @Volatile
        private var INSTANCE: MetroViceDatabase? = null

        fun getInstance(context: Context): MetroViceDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MetroViceDatabase::class.java,
                    "metro_vice_offline.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
