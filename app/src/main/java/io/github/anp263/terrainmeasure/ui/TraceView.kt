package io.github.anp263.terrainmeasure.ui

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import io.github.anp263.terrainmeasure.data.SettingsRepository.Companion.NORTH_MODE_COMPASS
import io.github.anp263.terrainmeasure.data.SettingsRepository.Companion.NORTH_MODE_TRAVEL
import io.github.anp263.terrainmeasure.util.GeoPoint
import kotlin.math.cos

@Composable
fun TraceView(
    points: List<GeoPoint>,
    isRecording: Boolean,
    northMode: Int,
    azimuth: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        // Fond blanc, independant du theme (feuille de dessin technique)
        drawRect(Color.White, size = size)

        if (points.isEmpty()) {
            drawContext.canvas.nativeCanvas.drawText(
                "Appuyez sur Demarrer",
                size.width / 2f, size.height / 2f,
                Paint().apply {
                    color = android.graphics.Color.GRAY
                    textSize = 42f
                    textAlign = Paint.Align.CENTER
                }
            )
            return@Canvas
        }

        val earthRadius = 6371000.0
        val cosLat0 = cos(Math.toRadians(points.first().latitude))
        val xy = points.map { p ->
            Offset(
                x = (Math.toRadians(p.longitude) * earthRadius * cosLat0).toFloat(),
                y = (Math.toRadians(p.latitude) * earthRadius).toFloat()
            )
        }

        val minX = xy.minOf { it.x }
        val maxX = xy.maxOf { it.x }
        val minY = xy.minOf { it.y }
        val maxY = xy.maxOf { it.y }
        val wM = (maxX - minX).coerceAtLeast(0.01f)
        val hM = (maxY - minY).coerceAtLeast(0.01f)

        val margin = 80f
        val usableW = (size.width - margin * 2).coerceAtLeast(1f)
        val usableH = (size.height - margin * 2).coerceAtLeast(1f)
        val mPerPixel = maxOf(wM / usableW, hM / usableH, 0.02f)

        val cx = (minX + maxX) / 2f
        val cy = (minY + maxY) / 2f
        val scx = size.width / 2f
        val scy = size.height / 2f

        fun toScreen(p: Offset) = Offset(
            scx + (p.x - cx) / mPerPixel,
            scy - (p.y - cy) / mPerPixel
        )
        val sPts = xy.map { toScreen(it) }

        val rotationAngle = when (northMode) {
            NORTH_MODE_TRAVEL -> travelBearing(points)
            NORTH_MODE_COMPASS -> azimuth
            else -> 0f
        }

        rotate(degrees = -rotationAngle, pivot = Offset(scx, scy)) {
            if (!isRecording && sPts.size >= 3) {
                val closed = Path().apply {
                    moveTo(sPts[0].x, sPts[0].y)
                    for (i in 1 until sPts.size) lineTo(sPts[i].x, sPts[i].y)
                    close()
                }
                drawPath(closed, Color.Blue.copy(alpha = 0.20f))
                drawPath(closed, Color.Blue, style = Stroke(width = 5f))
            } else {
                if (sPts.size >= 2) {
                    val path = Path().apply {
                        moveTo(sPts[0].x, sPts[0].y)
                        for (i in 1 until sPts.size) lineTo(sPts[i].x, sPts[i].y)
                    }
                    drawPath(path, Color.Blue, style = Stroke(width = 5f))
                }
                drawCircle(Color.Green, radius = 10f, center = sPts.first())
                if (sPts.size > 1) drawCircle(Color.Red, radius = 10f, center = sPts.last())
            }
        }

        // Indicateur nord, oriente vers le vrai nord
        val nX = size.width - margin
        val nY = margin
        rotate(degrees = -rotationAngle, pivot = Offset(nX, nY)) {
            val arrow = Path().apply {
                moveTo(nX, nY - 25f)
                lineTo(nX - 15f, nY + 25f)
                lineTo(nX + 15f, nY + 25f)
                close()
            }
            drawPath(arrow, Color.Red)
        }
        drawContext.canvas.nativeCanvas.drawText(
            "N", nX, nY + 65f,
            Paint().apply {
                color = android.graphics.Color.BLACK
                textSize = 36f
                textAlign = Paint.Align.CENTER
            }
        )

        // Echelle dynamique, non tournee
        val targetBarPx = 120f
        val targetMeters = targetBarPx * mPerPixel
        val niceM = niceScale(targetMeters)
        val barPx = niceM / mPerPixel
        val bX = margin
        val bY = size.height - margin / 2f
        drawLine(Color.Black, Offset(bX, bY), Offset(bX + barPx, bY), strokeWidth = 5f)
        drawLine(Color.Black, Offset(bX, bY - 10f), Offset(bX, bY + 10f), strokeWidth = 3f)
        drawLine(Color.Black, Offset(bX + barPx, bY - 10f), Offset(bX + barPx, bY + 10f), strokeWidth = 3f)
        drawContext.canvas.nativeCanvas.drawText(
            formatDistance(niceM),
            bX + barPx / 2f, bY - 18f,
            Paint().apply {
                color = android.graphics.Color.BLACK
                textSize = 32f
                textAlign = Paint.Align.CENTER
            }
        )
    }
}

private fun niceScale(meters: Float): Float {
    val candidates = listOf(1f, 2f, 5f, 10f, 20f, 50f, 100f, 200f, 500f, 1000f, 2000f, 5000f, 10000f, 20000f, 50000f)
    return candidates.firstOrNull { it >= meters } ?: 50000f
}

private fun formatDistance(meters: Float): String =
    if (meters < 1000f) "${meters.toInt()} m" else "%.0f km".format(meters / 1000f)

private fun travelBearing(points: List<GeoPoint>): Float {
    if (points.size < 2) return 0f
    val idx = maxOf(0, points.size - 4)
    return bearingBetween(points[idx], points.last())
}

private fun bearingBetween(from: GeoPoint, to: GeoPoint): Float {
    val lat1 = Math.toRadians(from.latitude)
    val lat2 = Math.toRadians(to.latitude)
    val dLon = Math.toRadians(to.longitude - from.longitude)
    val y = Math.sin(dLon) * Math.cos(lat2)
    val x = Math.cos(lat1) * Math.sin(lat2) - Math.sin(lat1) * Math.cos(lat2) * Math.cos(dLon)
    return ((Math.toDegrees(Math.atan2(y, x)) + 360.0) % 360.0).toFloat()
}