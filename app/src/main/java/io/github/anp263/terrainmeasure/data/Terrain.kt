package io.github.anp263.terrainmeasure.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "terrains")
data class Terrain(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val pointsEncoded: String,
    val areaSquareMeters: Double,
    val createdAt: Long
)