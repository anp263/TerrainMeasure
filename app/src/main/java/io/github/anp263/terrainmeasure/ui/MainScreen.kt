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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.anp263.terrainmeasure.service.LocationTrackingService
import io.github.anp263.terrainmeasure.service.RecordingState

@Composable
fun MainScreen(onOpenSettings: () -> Unit) {
    val context = LocalContext.current
    val points by RecordingState.points.collectAsStateWithLifecycle()
    val isRecording by RecordingState.isRecording.collectAsStateWithLifecycle()
    val lastAccuracy by RecordingState.lastAccuracy.collectAsStateWithLifecycle()

    var showGpsDialog by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        if (fineGranted) {
            LocationTrackingService.start(context)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("TerrainMeasure", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(24.dp))

        val accuracyText = lastAccuracy?.let { "%.1f m".format(it) } ?: "en attente"
        Text("Precision GPS : $accuracyText")
        Spacer(modifier = Modifier.height(8.dp))
        Text("Points enregistres : ${points.size}")

        Spacer(modifier = Modifier.height(32.dp))

        if (isRecording) {
            Button(onClick = { LocationTrackingService.stop(context) }) {
                Text("Arreter")
            }
        } else {
            Button(onClick = {
                if (isGpsEnabled(context)) {
                    permissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                            Manifest.permission.POST_NOTIFICATIONS
                        )
                    )
                } else {
                    showGpsDialog = true
                }
            }) {
                Text("Demarrer")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedButton(onClick = onOpenSettings) {
            Text("Parametres")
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
                    val intent = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                    context.startActivity(intent)
                }) {
                    Text("Ouvrir les parametres")
                }
            },
            dismissButton = {
                TextButton(onClick = { showGpsDialog = false }) {
                    Text("Annuler")
                }
            }
        )
    }
}

private fun isGpsEnabled(context: Context): Boolean {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    return lm.isProviderEnabled(LocationManager.GPS_PROVIDER)
}