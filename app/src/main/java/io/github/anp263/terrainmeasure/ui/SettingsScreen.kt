package io.github.anp263.terrainmeasure.ui

import androidx.compose.foundation.layout.*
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

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { SettingsRepository(context) }

    var intervalText by rememberSaveable {
        mutableStateOf(repo.recordingIntervalSeconds.toString())
    }
    var accuracyText by rememberSaveable {
        mutableStateOf(repo.minAccuracyMeters.toString())
    }
    var savedMessage by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("< Retour") }
            Spacer(modifier = Modifier.width(8.dp))
            Text("Parametres", style = MaterialTheme.typography.headlineSmall)
        }

        Spacer(modifier = Modifier.height(24.dp))

        OutlinedTextField(
            value = intervalText,
            onValueChange = { intervalText = it.filter { c -> c.isDigit() } },
            label = { Text("Intervalle d'enregistrement (secondes)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = accuracyText,
            onValueChange = { accuracyText = it.filter { c -> c.isDigit() || c == '.' } },
            label = { Text("Precision GPS minimale (metres)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = {
                val interval = intervalText.toIntOrNull()
                val accuracy = accuracyText.toFloatOrNull()
                if (interval != null && interval > 0 && accuracy != null && accuracy > 0) {
                    repo.recordingIntervalSeconds = interval
                    repo.minAccuracyMeters = accuracy
                    savedMessage = "Parametres enregistres"
                } else {
                    savedMessage = "Valeurs invalides"
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Enregistrer")
        }

        savedMessage?.let {
            Spacer(modifier = Modifier.height(16.dp))
            Text(it, color = MaterialTheme.colorScheme.primary)
        }
    }
}
