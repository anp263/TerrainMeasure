package io.github.anp263.terrainmeasure.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [Terrain::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun terrainDao(): TerrainDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "terrain_measure_db"
                ).build().also { INSTANCE = it }
            }
    }
}