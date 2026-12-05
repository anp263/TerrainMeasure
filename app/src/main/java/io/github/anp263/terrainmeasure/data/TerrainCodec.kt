package io.github.anp263.terrainmeasure.data

import io.github.anp263.terrainmeasure.util.GeoPoint

object TerrainCodec {

    fun encode(points: List<GeoPoint>): String =
        points.joinToString("|") {
            "${it.latitude},${it.longitude},${it.accuracy},${it.timestamp}"
        }

    fun decode(s: String): List<GeoPoint> {
        if (s.isBlank()) return emptyList()
        return s.split("|").mapNotNull { entry ->
            val p = entry.split(",")
            if (p.size != 4) null
            else runCatching {
                GeoPoint(
                    latitude = p[0].toDouble(),
                    longitude = p[1].toDouble(),
                    accuracy = p[2].toFloat(),
                    timestamp = p[3].toLong()
                )
            }.getOrNull()
        }
    }
}