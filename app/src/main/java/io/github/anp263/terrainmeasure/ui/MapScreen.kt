package io.github.anp263.terrainmeasure.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Paint
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Bundle
import android.os.Looper
import android.view.ViewTreeObserver
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.anp263.terrainmeasure.data.AppDatabase
import io.github.anp263.terrainmeasure.data.Terrain
import io.github.anp263.terrainmeasure.data.TerrainCodec
import kotlinx.coroutines.delay
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint as OsmGeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Polyline

private val TERRAIN_COLORS = listOf(
    android.graphics.Color.RED,
    android.graphics.Color.BLUE,
    android.graphics.Color.rgb(0, 128, 0),
    android.graphics.Color.MAGENTA,
    android.graphics.Color.rgb(0, 128, 128),
    android.graphics.Color.rgb(255, 140, 0),
    android.graphics.Color.rgb(128, 0, 128),
    android.graphics.Color.rgb(165, 42, 42),
    android.graphics.Color.rgb(70, 130, 180),
    android.graphics.Color.rgb(199, 21, 133),
)

@Composable
fun MapScreen(
    focusTerrainId: Long?,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val dao = remember { AppDatabase.get(context).terrainDao() }
    val terrains by dao.getAll().collectAsStateWithLifecycle(initialValue = emptyList())

    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            minZoomLevel = 3.0
            maxZoomLevel = 21.0
        }
    }

    val polylines = remember { mutableMapOf<Long, Polyline>() }
    var isLoading by remember { mutableStateOf(true) }
    var hasNetwork by remember { mutableStateOf(isOnline(context)) }
    var viewReady by remember { mutableStateOf(false) }

    // Surveillance du reseau
    DisposableEffect(Unit) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { hasNetwork = true }
            override fun onLost(network: Network) { hasNetwork = isOnline(context) }
        }
        try { cm.registerDefaultNetworkCallback(callback) } catch (_: Exception) {}
        onDispose {
            try { cm.unregisterNetworkCallback(callback) } catch (_: Exception) {}
        }
    }

    // Loader : 3 s maximum
    LaunchedEffect(Unit) {
        delay(3000)
        isLoading = false
    }

    // Detecte quand la MapView est reellement mesuree
    DisposableEffect(mapView) {
        val listener = object : ViewTreeObserver.OnGlobalLayoutListener {
            override fun onGlobalLayout() {
                if (mapView.width > 0 && mapView.height > 0) {
                    viewReady = true
                    try { mapView.viewTreeObserver.removeOnGlobalLayoutListener(this) } catch (_: Exception) {}
                }
            }
        }
        mapView.viewTreeObserver.addOnGlobalLayoutListener(listener)
        onDispose {
            try { mapView.viewTreeObserver.removeOnGlobalLayoutListener(listener) } catch (_: Exception) {}
        }
    }

    // Charge les polylignes puis effectue le cadrage une fois la vue prete
    LaunchedEffect(terrains, focusTerrainId, viewReady) {
        if (!viewReady || terrains.isEmpty()) return@LaunchedEffect
        try {
            polylines.values.forEach { mapView.overlays.remove(it) }
            polylines.clear()

            terrains.forEachIndexed { index, terrain ->
                val pts = TerrainCodec.decode(terrain.pointsEncoded)
                if (pts.size >= 2) {
                    val poly = Polyline().apply {
                        outlinePaint.color = TERRAIN_COLORS[index % TERRAIN_COLORS.size]
                        outlinePaint.strokeWidth = 8f
                        outlinePaint.style = Paint.Style.STROKE
                        setPoints(pts.map { OsmGeoPoint(it.latitude, it.longitude) })
                    }
                    mapView.overlays.add(poly)
                    polylines[terrain.id] = poly
                }
            }
            mapView.invalidate()

            // Petit delai supplementaire pour laisser osmdroid s'initialiser
            delay(200)

            if (focusTerrainId != null) {
                terrains.find { it.id == focusTerrainId }?.let { fitTerrain(mapView, it) }
            } else {
                fitAllTerrains(mapView, terrains)
            }
        } catch (_: Exception) { }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(factory = { mapView }, modifier = Modifier.fillMaxSize())

        Surface(
            modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
            shadowElevation = 2.dp
        ) {
            Row(
                modifier = Modifier.padding(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onBack) { Text("< Retour") }
                Text(
                    "${terrains.size} terrain(s)",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }
        }

        if (isLoading) {
            Surface(
                modifier = Modifier.align(Alignment.Center),
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 3.dp)
                    Spacer(Modifier.width(12.dp))
                    Text("Chargement de la carte...")
                }
            }
        }

        if (!hasNetwork && !isLoading) {
            Surface(
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 80.dp),
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.errorContainer
            ) {
                Text(
                    "Hors ligne : les tuiles non telechargees resteront grises",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        if (!isLoading && terrains.isEmpty()) {
            Surface(
                modifier = Modifier.align(Alignment.Center),
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
            ) {
                Text("Aucun terrain enregistre", modifier = Modifier.padding(24.dp))
            }
        }

        if (terrains.isNotEmpty()) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(12.dp),
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                shadowElevation = 2.dp
            ) {
                LazyRow(
                    modifier = Modifier.padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(terrains) { index, t ->
                        AssistChip(
                            onClick = { fitTerrain(mapView, t) },
                            label = { Text(t.name) },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .background(
                                            color = Color(TERRAIN_COLORS[index % TERRAIN_COLORS.size]),
                                            shape = CircleShape
                                        )
                                )
                            }
                        )
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { centerOnMe(context, mapView) },
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 100.dp),
        ) {
            Text("Me localiser")
        }
    }

    DisposableEffect(mapView) {
        mapView.onResume()
        onDispose {
            try { mapView.onPause(); mapView.onDetach() } catch (_: Exception) {}
        }
    }
}

/**
 * Calcule explicitement le zoom et le centre, puis applique via setZoom/setCenter.
 * N'utilise PAS zoomToBoundingBox, qui depend de l'etat interne d'osmdroid et
 * produit des resultats erratiques si la vue n'est pas encore stable.
 */
private fun fitBoundingBox(mapView: MapView, bb: BoundingBox) {
    try {
        if (mapView.width == 0 || mapView.height == 0) return

        val latSpan = bb.latNorth - bb.latSouth
        val lngSpan = bb.lonEast - bb.lonWest
        val span = maxOf(latSpan, lngSpan) * 1.4  // marge 40%

        val centerLat = (bb.latNorth + bb.latSouth) / 2.0
        val centerLng = (bb.lonEast + bb.lonWest) / 2.0
        val center = OsmGeoPoint(centerLat, centerLng)

        if (span < 0.0001) {
            mapView.controller.setZoom(19.0)
            mapView.controller.setCenter(center)
            return
        }

        val zoom = when {
            span > 20.0 -> 5.0
            span > 10.0 -> 6.0
            span > 5.0 -> 8.0
            span > 2.0 -> 9.0
            span > 1.0 -> 10.0
            span > 0.5 -> 11.0
            span > 0.2 -> 12.0
            span > 0.1 -> 13.0
            span > 0.05 -> 14.0
            span > 0.02 -> 15.0
            span > 0.01 -> 16.0
            span > 0.005 -> 17.0
            span > 0.002 -> 18.0
            else -> 19.0
        }

        mapView.controller.setZoom(zoom)
        mapView.controller.setCenter(center)
        mapView.invalidate()
    } catch (_: Exception) {}
}

private fun fitTerrain(mapView: MapView, terrain: Terrain) {
    try {
        val pts = TerrainCodec.decode(terrain.pointsEncoded)
        if (pts.size < 2) return
        val bb = BoundingBox.fromGeoPoints(pts.map { OsmGeoPoint(it.latitude, it.longitude) })
        fitBoundingBox(mapView, bb)
    } catch (_: Exception) {}
}

private fun fitAllTerrains(mapView: MapView, terrains: List<Terrain>) {
    try {
        val all = mutableListOf<OsmGeoPoint>()
        terrains.forEach { t ->
            TerrainCodec.decode(t.pointsEncoded).forEach {
                all.add(OsmGeoPoint(it.latitude, it.longitude))
            }
        }
        if (all.isEmpty()) return
        val bb = BoundingBox.fromGeoPoints(all)
        fitBoundingBox(mapView, bb)
    } catch (_: Exception) {}
}

private fun centerOnMe(context: Context, mapView: MapView) {
    if (context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
        != PackageManager.PERMISSION_GRANTED) {
        Toast.makeText(context, "Permission de localisation non accordee", Toast.LENGTH_SHORT).show()
        return
    }
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    val last = try {
        lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
    } catch (_: SecurityException) { null }

    if (last != null) {
        mapView.controller.setZoom(18.0)
        mapView.controller.setCenter(OsmGeoPoint(last.latitude, last.longitude))
        return
    }

    try {
        lm.requestSingleUpdate(
            LocationManager.GPS_PROVIDER,
            object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    mapView.controller.setZoom(18.0)
                    mapView.controller.setCenter(OsmGeoPoint(location.latitude, location.longitude))
                    lm.removeUpdates(this)
                }
                override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
                override fun onProviderEnabled(provider: String) {}
                override fun onProviderDisabled(provider: String) {}
            },
            Looper.getMainLooper()
        )
    } catch (_: Exception) {}
}

private fun isOnline(context: Context): Boolean = try {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val network = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(network) ?: return false
    caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
} catch (_: Exception) { false }