package io.github.anp263.terrainmeasure.util

import kotlin.math.abs
import kotlin.math.cos

object AreaCalculator {

    private const val EARTH_RADIUS = 6371000.0

    /** Calcule la surface en m² d'un polygone (formule de laçage après projection locale). */
    fun calculateArea(points: List<GeoPoint>): Double {
        if (points.size < 3) return 0.0
        val lat0 = points.first().latitude
        val cosLat0 = cos(Math.toRadians(lat0))
        var sum = 0.0
        for (i in points.indices) {
            val p1 = points[i]
            val p2 = points[(i + 1) % points.size]
            val x1 = Math.toRadians(p1.longitude) * EARTH_RADIUS * cosLat0
            val y1 = Math.toRadians(p1.latitude) * EARTH_RADIUS
            val x2 = Math.toRadians(p2.longitude) * EARTH_RADIUS * cosLat0
            val y2 = Math.toRadians(p2.latitude) * EARTH_RADIUS
            sum += x1 * y2 - x2 * y1
        }
        return abs(sum) / 2.0
    }
}