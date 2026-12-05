package io.github.anp263.terrainmeasure.ui

import android.graphics.Color as AndroidColor
import android.graphics.Paint
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import io.github.anp263.terrainmeasure.data.AppDatabase
import io.github.anp263.terrainmeasure.data.TerrainCodec
import io.github.anp263.terrainmeasure.util.GeoPoint
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint as OsmGeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Polyline
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TerrainDetailScreen(terrainId: Long, onBack: () -> Unit) {
    val context = LocalContext.current
    val dao = remember { AppDatabase.get(context).terrainDao() }

    var terrain by remember { mutableStateOf<io.github.anp263.terrainmeasure.data.Terrain?>(null) }
    var loaded by remember { mutableStateOf(false) }

    LaunchedEffect(terrainId) {
        terrain = dao.getById(terrainId)
        loaded = true
    }

    if (!loaded) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val t = terrain
    if (t == null) {
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            TextButton(onClick = onBack) { Text("< Retour") }
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Terrain introuvable")
            }
        }
        return
    }

    val points = remember(t) { TerrainCodec.decode(t.pointsEncoded) }
    val dateStr = remember(t) {
        SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(t.createdAt))
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) { Text("< Retour") }
            Spacer(Modifier.width(8.dp))
            Text(t.name, style = MaterialTheme.typography.titleLarge)
        }

        OsmdroidMapView(points = points, modifier = Modifier.fillMaxWidth().weight(1f))

        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Text("Surface : %.1f m2".format(t.areaSquareMeters), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text("Points : ${points.size}")
            Text("Date : $dateStr", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun OsmdroidMapView(points: List<GeoPoint>, modifier: Modifier = Modifier) {
    val context = LocalContext.current

    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            setUseDataConnection(true)
        }
    }

    val polyline = remember {
        Polyline().apply {
            outlinePaint.color = AndroidColor.BLUE
            outlinePaint.strokeWidth = 8f
            outlinePaint.style = Paint.Style.STROKE
        }
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier,
        update = { view ->
            val oPoints = points.map { OsmGeoPoint(it.latitude, it.longitude) }
            polyline.setPoints(oPoints)
            if (!view.overlays.contains(polyline)) {
                view.overlays.add(polyline)
            }
            if (oPoints.isNotEmpty()) {
                val bb = BoundingBox.fromGeoPoints(oPoints)
                bb.increaseByScale(1.3f)
                view.zoomToBoundingBox(bb, true, 50)
            }
            view.invalidate()
        }
    )

    DisposableEffect(mapView) {
        mapView.onResume()
        onDispose {
            mapView.onPause()
            mapView.onDetach()
        }
    }
}