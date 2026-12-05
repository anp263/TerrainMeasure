package io.github.anp263.terrainmeasure.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import io.github.anp263.terrainmeasure.data.Terrain
import io.github.anp263.terrainmeasure.data.TerrainCodec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

enum class ExportFormat(val label: String, val extension: String, val mimeType: String) {
    CSV("CSV (tableur)", "csv", "text/csv"),
    KML("KML (Google Earth, QGIS)", "kml", "application/vnd.google-earth.kml+xml"),
    KMZ("KMZ (KML compresse)", "kmz", "application/vnd.google-earth.kmz"),
}

object ExportUtils {

    /** Exporte puis ouvre le partage Android. A appeler depuis un coroutine scope. */
    suspend fun exportAndShare(context: Context, terrains: List<Terrain>, format: ExportFormat) {
        if (terrains.isEmpty()) throw IllegalArgumentException("Aucun terrain a exporter")
        val file = withContext(Dispatchers.IO) { writeExport(context, terrains, format) }
        withContext(Dispatchers.Main) { shareFile(context, file, format.mimeType, terrains.size) }
    }

    private fun writeExport(context: Context, terrains: List<Terrain>, format: ExportFormat): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = if (terrains.size == 1) {
            terrains[0].name.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(30)
        } else "terrains"
        val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val file = File(dir, "${safeName}_${ts}.${format.extension}")

        when (format) {
            ExportFormat.CSV -> file.writeText(toCsv(terrains), Charsets.UTF_8)
            ExportFormat.KML -> file.writeText(toKml(terrains), Charsets.UTF_8)
            ExportFormat.KMZ -> writeKmz(file, toKml(terrains))
        }
        return file
    }

    private fun shareFile(context: Context, file: File, mimeType: String, count: Int) {
        val authority = "${context.packageName}.fileprovider"
        val uri = FileProvider.getUriForFile(context, authority, file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "TerrainMeasure - ${file.name}")
            putExtra(Intent.EXTRA_TEXT, "Export de $count terrain(s) depuis TerrainMeasure")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Partager le fichier")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    private fun toCsv(terrains: List<Terrain>): String {
        val sb = StringBuilder()
        val includeName = terrains.size > 1
        if (includeName) sb.append("terrain_name,latitude,longitude,accuracy,timestamp\n")
        else sb.append("latitude,longitude,accuracy,timestamp\n")

        for (t in terrains) {
            val pts = TerrainCodec.decode(t.pointsEncoded)
            val nameCell = if (includeName) "\"${t.name.replace("\"", "\"\"")}\"," else ""
            for (p in pts) {
                sb.append(nameCell)
                    .append(p.latitude).append(',')
                    .append(p.longitude).append(',')
                    .append(p.accuracy).append(',')
                    .append(p.timestamp).append('\n')
            }
        }
        return sb.toString()
    }

    private fun toKml(terrains: List<Terrain>): String {
        val sb = StringBuilder()
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
        sb.append("<kml xmlns=\"http://www.opengis.net/kml/2.2\">\n")
        sb.append("<Document>\n")
        sb.append("<name>TerrainMeasure</name>\n")
        sb.append("<description>Export de ${terrains.size} terrain(s)</description>\n")

        for (t in terrains) {
            val pts = TerrainCodec.decode(t.pointsEncoded)
            if (pts.isEmpty()) continue
            val nameEsc = escapeXml(t.name)
            val areaStr = "%.2f".format(Locale.US, t.areaSquareMeters)
            val lineCoords = pts.joinToString(" ") {
                "%.7f,%.7f,0".format(Locale.US, it.longitude, it.latitude)
            }
            sb.append("<Placemark>\n")
            sb.append("<name>$nameEsc</name>\n")
            sb.append("<description>Surface : $areaStr m2 - ${pts.size} points</description>\n")
            sb.append("<Style><LineStyle><color>ff0000ff</color><width>3</width></LineStyle></Style>\n")
            sb.append("<LineString><coordinates>$lineCoords</coordinates></LineString>\n")
            sb.append("</Placemark>\n")

            if (pts.size >= 3) {
                val polyCoords = lineCoords + " " +
                    "%.7f,%.7f,0".format(Locale.US, pts[0].longitude, pts[0].latitude)
                sb.append("<Placemark>\n")
                sb.append("<name>$nameEsc (surface)</name>\n")
                sb.append("<Style><PolyStyle><color>400000ff</color></PolyStyle>")
                sb.append("<LineStyle><color>ff0000ff</color><width>3</width></LineStyle></Style>\n")
                sb.append("<Polygon><outerBoundaryIs><LinearRing><coordinates>$polyCoords</coordinates></LinearRing></outerBoundaryIs></Polygon>\n")
                sb.append("</Placemark>\n")
            }
        }

        sb.append("</Document>\n")
        sb.append("</kml>\n")
        return sb.toString()
    }

    private fun writeKmz(target: File, kmlContent: String) {
        ZipOutputStream(BufferedOutputStream(FileOutputStream(target))).use { zos ->
            zos.putNextEntry(ZipEntry("doc.kml"))
            zos.write(kmlContent.toByteArray(Charsets.UTF_8))
            zos.closeEntry()
        }
    }

    private fun escapeXml(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")
}