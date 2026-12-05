package io.github.anp263.terrainmeasure.data

import android.content.Context
import android.content.SharedPreferences

/**
 * Stocke les paramètres utilisateur dans SharedPreferences.
 * Aucune permission particulière n'est nécessaire, c'est du stockage local privé.
 */
class SettingsRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    /** Intervalle d'enregistrement des points GPS, en secondes. */
    var recordingIntervalSeconds: Int
        get() = prefs.getInt(KEY_INTERVAL, DEFAULT_INTERVAL)
        set(value) = prefs.edit().putInt(KEY_INTERVAL, value).apply()

    /** Précision GPS minimale requise pour démarrer, en mètres. */
    var minAccuracyMeters: Float
        get() = prefs.getFloat(KEY_ACCURACY, DEFAULT_ACCURACY)
        set(value) = prefs.edit().putFloat(KEY_ACCURACY, value).apply()

    companion object {
        private const val KEY_INTERVAL = "recording_interval_seconds"
        private const val KEY_ACCURACY = "min_accuracy_meters"
        const val DEFAULT_INTERVAL = 5
        const val DEFAULT_ACCURACY = 10f
    }
}
