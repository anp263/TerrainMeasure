package io.github.anp263.terrainmeasure

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.github.anp263.terrainmeasure.ui.MainScreen
import io.github.anp263.terrainmeasure.ui.theme.TerrainMeasureTheme
import io.github.anp263.terrainmeasure.ui.MapScreen
import io.github.anp263.terrainmeasure.ui.SettingsScreen
import io.github.anp263.terrainmeasure.ui.TerrainListScreen

enum class Screen { MAIN, SETTINGS, LIST, MAP }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            TerrainMeasureTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    var screen by rememberSaveable { mutableStateOf(Screen.MAIN) }
                    var settingsVersion by rememberSaveable { mutableIntStateOf(0) }
                    var focusTerrainId by rememberSaveable { mutableStateOf<Long?>(null) }

                    when (screen) {
                        Screen.MAIN -> MainScreen(
                            settingsVersion = settingsVersion,
                            onOpenSettings = { screen = Screen.SETTINGS },
                            onOpenList = { screen = Screen.LIST },
                            onOpenMap = { focusTerrainId = null; screen = Screen.MAP }
                        )
                        Screen.SETTINGS -> SettingsScreen(
                            onBack = { screen = Screen.MAIN },
                            onSaved = { settingsVersion++; screen = Screen.MAIN }
                        )
                        Screen.LIST -> TerrainListScreen(
                            onBack = { screen = Screen.MAIN },
                            onSelect = { t -> focusTerrainId = t.id; screen = Screen.MAP },
                            onViewAllOnMap = { focusTerrainId = null; screen = Screen.MAP }
                        )
                        Screen.MAP -> MapScreen(
                            focusTerrainId = focusTerrainId,
                            onBack = { focusTerrainId = null; screen = Screen.LIST }
                        )
                    }
                }
            }
        }
    }
}