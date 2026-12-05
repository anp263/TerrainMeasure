package io.github.anp263.terrainmeasure.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TerrainDao {

    @Query("SELECT * FROM terrains ORDER BY createdAt DESC")
    fun getAll(): Flow<List<Terrain>>

    @Query("SELECT * FROM terrains WHERE id = :id")
    suspend fun getById(id: Long): Terrain?

    @Insert
    suspend fun insert(terrain: Terrain): Long

    @Delete
    suspend fun delete(terrain: Terrain)
}