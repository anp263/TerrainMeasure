package io.github.anp263.terrainmeasure.data

import android.content.Context
import android.content.SharedPreferences

class SettingsRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var recordingIntervalSeconds: Int
        get() = prefs.getInt(KEY_INTERVAL, DEFAULT_INTERVAL)
        set(value) = prefs.edit().putInt(KEY_INTERVAL, value).apply()

    var minAccuracyMeters: Float
        get() = prefs.getFloat(KEY_ACCURACY, DEFAULT_ACCURACY)
        set(value) = prefs.edit().putFloat(KEY_ACCURACY, value).apply()

    /** Mode d'orientation de la carte (0 = fixe, 1 = deplacement, 2 = telephone). */
    var northMode: Int
        get() = prefs.getInt(KEY_NORTH_MODE, NORTH_MODE_FIXED)
        set(value) = prefs.edit().putInt(KEY_NORTH_MODE, value).apply()

    companion object {
        private const val KEY_INTERVAL = "recording_interval_seconds"
        private const val KEY_ACCURACY = "min_accuracy_meters"
        private const val KEY_NORTH_MODE = "north_mode"

        const val DEFAULT_INTERVAL = 5
        const val DEFAULT_ACCURACY = 10f

        const val NORTH_MODE_FIXED = 0
        const val NORTH_MODE_TRAVEL = 1
        const val NORTH_MODE_COMPASS = 2
    }
}