package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [PlayerProfileEntity::class, LevelProgressEntity::class],
    version = 1,
    exportSchema = false
)
abstract class SkyDashDatabase : RoomDatabase() {
    abstract fun skyDashDao(): SkyDashDao

    companion object {
        @Volatile
        private var INSTANCE: SkyDashDatabase? = null

        fun getInstance(context: Context): SkyDashDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    SkyDashDatabase::class.java,
                    "sky_dash_db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
