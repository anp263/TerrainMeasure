package io.github.anp263.terrainmeasure

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.github.anp263.terrainmeasure.ui.MainScreen
import io.github.anp263.terrainmeasure.ui.SettingsScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    var showSettings by rememberSaveable { mutableStateOf(false) }
                    var settingsVersion by rememberSaveable { mutableIntStateOf(0) }
                    if (showSettings) {
                        SettingsScreen(
                            onBack = { showSettings = false },
                            onSaved = {
                                settingsVersion++
                                showSettings = false
                            }
                        )
                    } else {
                        MainScreen(
                            settingsVersion = settingsVersion,
                            onOpenSettings = { showSettings = true }
                        )
                    }
                }
            }
        }
    }
}