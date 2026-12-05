package io.github.anp263.terrainmeasure.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.anp263.terrainmeasure.data.AppDatabase
import io.github.anp263.terrainmeasure.data.SettingsRepository
import io.github.anp263.terrainmeasure.data.SettingsRepository.Companion.NORTH_MODE_COMPASS
import io.github.anp263.terrainmeasure.data.Terrain
import io.github.anp263.terrainmeasure.data.TerrainCodec
import io.github.anp263.terrainmeasure.service.LocationTrackingService
import io.github.anp263.terrainmeasure.service.RecordingState
import io.github.anp263.terrainmeasure.util.AreaCalculator
import kotlinx.coroutines.launch

@Composable
fun MainScreen(
    settingsVersion: Int,
    onOpenSettings: () -> Unit,
    onOpenList: () -> Unit, onOpenMap: () -> Unit
) {
    val context = LocalContext.current
    val points by RecordingState.points.collectAsStateWithLifecycle()
    val isRecording by RecordingState.isRecording.collectAsStateWithLifecycle()
    val lastAccuracy by RecordingState.lastAccuracy.collectAsStateWithLifecycle()

    val settings = remember { SettingsRepository(context) }
    val northMode = remember(settingsVersion) { settings.northMode }
    val minAccuracy = remember(settingsVersion) { settings.minAccuracyMeters }
    val azimuth by rememberAzimuth(northMode == NORTH_MODE_COMPASS)

    val dao = remember { AppDatabase.get(context).terrainDao() }
    val scope = rememberCoroutineScope()

    var showGpsDialog by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var saveMessage by remember { mutableStateOf<String?>(null) }

    // NOUVEAU : pré-contrôle de précision
    var waitingForPrecision by remember { mutableStateOf(false) }
    var liveAccuracy by remember { mutableStateOf<Float?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        if (perms[Manifest.permission.ACCESS_FINE_LOCATION] == true) {
            waitingForPrecision = true
        }
    }

    // NOUVEAU : écoute GPS pendant l'attente de précision
    DisposableEffect(waitingForPrecision) {
        if (!waitingForPrecision) return@DisposableEffect onDispose { }
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                liveAccuracy = location.accuracy
                if (location.accuracy <= minAccuracy) {
                    waitingForPrecision = false
                    LocationTrackingService.start(context)
                }
            }
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}
        }
        try {
            lm.requestLocationUpdates(
                LocationManager.GPS_PROVIDER, 1000L, 0f, listener, Looper.getMainLooper()
            )
        } catch (e: SecurityException) {
            waitingForPrecision = false
        }
        onDispose { lm.removeUpdates(listener) }
    }

    val area = remember(points) { AreaCalculator.calculateArea(points) }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("TerrainMeasure", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            TextButton(onClick = onOpenList) { Text("Terrains") }
            TextButton(onClick = onOpenMap) { Text("Carte") }
        }

        Spacer(Modifier.height(8.dp))

        TraceView(
            points = points,
            isRecording = isRecording,
            northMode = northMode,
            azimuth = azimuth,
            modifier = Modifier.fillMaxWidth().weight(1f)
        )

        Spacer(Modifier.height(8.dp))

        val accTxt = lastAccuracy?.let { "%.1f m".format(it) } ?: "-"
        Text("Precision: $accTxt   |   Points: ${points.size}")

        if (points.size >= 3) {
            Spacer(Modifier.height(4.dp))
            val label = if (isRecording) "Surface provisoire" else "Surface"
            Text(
                "$label : %.1f m2".format(area),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }

        saveMessage?.let {
            Spacer(Modifier.height(4.dp))
            Text(it, color = MaterialTheme.colorScheme.secondary)
        }

        Spacer(Modifier.height(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (isRecording) {
                Button(onClick = { LocationTrackingService.stop(context) }, modifier = Modifier.weight(1f)) {
                    Text("Arreter")
                }
            } else {
                Button(
                    onClick = {
                        if (!isGpsEnabled(context)) {
                            showGpsDialog = true
                        } else if (context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)
                            != PackageManager.PERMISSION_GRANTED
                        ) {
                            permissionLauncher.launch(arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION,
                                Manifest.permission.POST_NOTIFICATIONS
                            ))
                        } else {
                            waitingForPrecision = true
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Demarrer") }
            }
            OutlinedButton(onClick = onOpenSettings, modifier = Modifier.weight(1f)) {
                Text("Parametres")
            }
        }

        if (!isRecording && points.size >= 3) {
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { showSaveDialog = true },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Sauvegarder ce terrain") }
        }
    }

    // NOUVEAU : boîte d'attente de précision
    if (waitingForPrecision) {
        AlertDialog(
            onDismissRequest = { waitingForPrecision = false },
            title = { Text("Attente d'une precision GPS suffisante") },
            text = {
                val acc = liveAccuracy?.let { "%.1f m".format(it) } ?: "recherche du signal..."
                Text(
                    "Precision actuelle : $acc\n" +
                    "Seuil requis : %.0f m\n\n".format(minAccuracy) +
                    "L'enregistrement demarrera automatiquement des que la precision sera bonne."
                )
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { waitingForPrecision = false }) { Text("Annuler") }
            }
        )
    }

    if (showGpsDialog) {
        AlertDialog(
            onDismissRequest = { showGpsDialog = false },
            title = { Text("GPS desactive") },
            text = { Text("Le GPS de votre telephone est desactive. Activez-le pour enregistrer une trace.") },
            confirmButton = {
                TextButton(onClick = {
                    showGpsDialog = false
                    context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                }) { Text("Ouvrir les parametres") }
            },
            dismissButton = {
                TextButton(onClick = { showGpsDialog = false }) { Text("Annuler") }
            }
        )
    }

    if (showSaveDialog) {
        SaveTerrainDialog(
            onDismiss = { showSaveDialog = false },
            onSave = { name ->
                val snapshot = points.toList()
                val a = area
                scope.launch {
                    dao.insert(
                        Terrain(
                            name = name,
                            pointsEncoded = TerrainCodec.encode(snapshot),
                            areaSquareMeters = a,
                            createdAt = System.currentTimeMillis()
                        )
                    )
                }
                saveMessage = "Terrain \"$name\" sauvegarde"
                showSaveDialog = false
            }
        )
    }
}

@Composable
private fun SaveTerrainDialog(onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sauvegarder le terrain") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nom du terrain") },
                singleLine = true
            )
        },
        confirmButton = {
            TextButton(
                onClick = { if (name.isNotBlank()) onSave(name.trim()) },
                enabled = name.isNotBlank()
            ) { Text("Sauvegarder") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        }
    )
}

private fun isGpsEnabled(context: Context): Boolean {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    return lm.isProviderEnabled(LocationManager.GPS_PROVIDER)
}