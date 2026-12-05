package io.github.anp263.terrainmeasure.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.location.LocationManager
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
import io.github.anp263.terrainmeasure.data.SettingsRepository
import io.github.anp263.terrainmeasure.data.SettingsRepository.Companion.NORTH_MODE_COMPASS
import io.github.anp263.terrainmeasure.service.LocationTrackingService
import io.github.anp263.terrainmeasure.service.RecordingState
import io.github.anp263.terrainmeasure.util.AreaCalculator

@Composable
fun MainScreen(settingsVersion: Int, onOpenSettings: () -> Unit) {
    val context = LocalContext.current
    val points by RecordingState.points.collectAsStateWithLifecycle()
    val isRecording by RecordingState.isRecording.collectAsStateWithLifecycle()
    val lastAccuracy by RecordingState.lastAccuracy.collectAsStateWithLifecycle()

    val settings = remember { SettingsRepository(context) }
    val northMode = remember(settingsVersion) { settings.northMode }
    val azimuth by rememberAzimuth(northMode == NORTH_MODE_COMPASS)

    var showGpsDialog by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        if (perms[Manifest.permission.ACCESS_FINE_LOCATION] == true) {
            LocationTrackingService.start(context)
        }
    }

    val area = remember(points) { AreaCalculator.calculateArea(points) }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        Text("TerrainMeasure", style = MaterialTheme.typography.titleLarge)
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

        Spacer(Modifier.height(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (isRecording) {
                Button(onClick = { LocationTrackingService.stop(context) }, modifier = Modifier.weight(1f)) {
                    Text("Arreter")
                }
            } else {
                Button(
                    onClick = {
                        if (isGpsEnabled(context)) {
                            permissionLauncher.launch(arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION,
                                Manifest.permission.POST_NOTIFICATIONS
                            ))
                        } else showGpsDialog = true
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Demarrer") }
            }
            OutlinedButton(onClick = onOpenSettings, modifier = Modifier.weight(1f)) {
                Text("Parametres")
            }
        }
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
}

private fun isGpsEnabled(context: Context): Boolean {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    return lm.isProviderEnabled(LocationManager.GPS_PROVIDER)
}