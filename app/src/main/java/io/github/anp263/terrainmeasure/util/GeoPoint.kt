package io.github.anp263.terrainmeasure.util

data class GeoPoint(
    val latitude: Double,
    val longitude: Double,
    val accuracy: Float,
    val timestamp: Long
)
