package io.github.anp263.terrainmeasure.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.anp263.terrainmeasure.data.SettingsRepository
import io.github.anp263.terrainmeasure.data.SettingsRepository.Companion.NORTH_MODE_COMPASS
import io.github.anp263.terrainmeasure.data.SettingsRepository.Companion.NORTH_MODE_FIXED
import io.github.anp263.terrainmeasure.data.SettingsRepository.Companion.NORTH_MODE_TRAVEL

@Composable
fun SettingsScreen(onBack: () -> Unit, onSaved: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { SettingsRepository(context) }

    var intervalText by rememberSaveable { mutableStateOf(repo.recordingIntervalSeconds.toString()) }
    var accuracyText by rememberSaveable { mutableStateOf(repo.minAccuracyMeters.toString()) }
    var northMode by rememberSaveable { mutableIntStateOf(repo.northMode) }
    var savedMessage by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("< Retour") }
            Spacer(modifier = Modifier.width(8.dp))
            Text("Parametres", style = MaterialTheme.typography.headlineSmall)
        }

        Spacer(Modifier.height(24.dp))

        OutlinedTextField(
            value = intervalText,
            onValueChange = { intervalText = it.filter { c -> c.isDigit() } },
            label = { Text("Intervalle d'enregistrement (secondes)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(16.dp))

        OutlinedTextField(
            value = accuracyText,
            onValueChange = { accuracyText = it.filter { c -> c.isDigit() || c == '.' } },
            label = { Text("Precision GPS minimale (metres)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(24.dp))

        Text("Orientation de la carte", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))

        NorthModeOption(
            label = "Nord fixe (fleche vers le haut)",
            selected = northMode == NORTH_MODE_FIXED,
            onClick = { northMode = NORTH_MODE_FIXED }
        )
        NorthModeOption(
            label = "Sens de deplacement (haut = ou je vais)",
            selected = northMode == NORTH_MODE_TRAVEL,
            onClick = { northMode = NORTH_MODE_TRAVEL }
        )
        NorthModeOption(
            label = "Direction du telephone (haut = ou je regarde)",
            selected = northMode == NORTH_MODE_COMPASS,
            onClick = { northMode = NORTH_MODE_COMPASS }
        )

        Spacer(Modifier.height(24.dp))

        Button(
            onClick = {
                val interval = intervalText.toIntOrNull()
                val accuracy = accuracyText.toFloatOrNull()
                if (interval != null && interval > 0 && accuracy != null && accuracy > 0) {
                    repo.recordingIntervalSeconds = interval
                    repo.minAccuracyMeters = accuracy
                    repo.northMode = northMode
                    savedMessage = "Parametres enregistres"
                    onSaved()
                } else {
                    savedMessage = "Valeurs invalides"
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Enregistrer") }

        savedMessage?.let {
            Spacer(Modifier.height(16.dp))
            Text(it, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun NorthModeOption(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().selectable(selected, onClick = onClick).padding(vertical = 4.dp)
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Spacer(Modifier.width(8.dp))
        Text(label)
    }
}