package io.github.anp263.terrainmeasure.ui

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.anp263.terrainmeasure.data.AppDatabase
import io.github.anp263.terrainmeasure.data.Terrain
import io.github.anp263.terrainmeasure.util.ExportFormat
import io.github.anp263.terrainmeasure.util.ExportUtils
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TerrainListScreen(
    onBack: () -> Unit,
    onSelect: (Terrain) -> Unit,
    onViewAllOnMap: () -> Unit
) {
    val context = LocalContext.current
    val dao = remember { AppDatabase.get(context).terrainDao() }
    val terrains by dao.getAll().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()

    var toDelete by remember { mutableStateOf<Terrain?>(null) }
    var exportTarget by remember { mutableStateOf<List<Terrain>?>(null) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("Retour") }
            Spacer(Modifier.width(8.dp))
            Text(
                "Mes terrains",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onViewAllOnMap) { Text("Carte") }
            TextButton(
                onClick = { if (terrains.isNotEmpty()) exportTarget = terrains },
                enabled = terrains.isNotEmpty()
            ) { Text("Exporter") }
        }

        Spacer(Modifier.height(16.dp))

        if (terrains.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Aucun terrain sauvegarde", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(terrains, key = { it.id }) { t ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onSelect(t) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(t.name, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(4.dp))
                                Text("Surface : %.1f m2".format(t.areaSquareMeters))
                                Text(
                                    formatDate(t.createdAt),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                TextButton(onClick = { exportTarget = listOf(t) }) {
                                    Text("Exporter")
                                }
                                TextButton(onClick = { toDelete = t }) {
                                    Text("Supprimer")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    toDelete?.let { t ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Supprimer le terrain") },
            text = { Text("Voulez-vous supprimer \"${t.name}\" ?") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch { dao.delete(t) }
                    toDelete = null
                }) { Text("Supprimer") }
            },
            dismissButton = {
                TextButton(onClick = { toDelete = null }) { Text("Annuler") }
            }
        )
    }

    exportTarget?.let { targets ->
        ExportDialog(
            terrains = targets,
            onDismiss = { exportTarget = null },
            onShare = { format ->
                exportTarget = null
                scope.launch {
                    try {
                        ExportUtils.exportAndShare(context, targets, format)
                    } catch (e: Exception) {
                        Toast.makeText(context, "Erreur : ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            }
        )
    }
}

@Composable
private fun ExportDialog(
    terrains: List<Terrain>,
    onDismiss: () -> Unit,
    onShare: (ExportFormat) -> Unit
) {
    var format by remember { mutableStateOf(ExportFormat.CSV) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Exporter") },
        text = {
            Column {
                Text("${terrains.size} terrain(s) a exporter")
                Spacer(Modifier.height(12.dp))
                ExportFormat.values().forEach { f ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(selected = format == f, onClick = { format = f })
                            .padding(vertical = 4.dp)
                    ) {
                        RadioButton(selected = format == f, onClick = { format = f })
                        Spacer(Modifier.width(8.dp))
                        Text(f.label)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onShare(format) }) { Text("Partager") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        }
    )
}

private fun formatDate(ts: Long): String =
    SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(ts))