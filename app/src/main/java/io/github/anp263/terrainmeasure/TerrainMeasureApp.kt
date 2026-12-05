package io.github.anp263.terrainmeasure

import android.app.Application
import android.content.Context
import org.osmdroid.config.Configuration

class TerrainMeasureApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Configuration.getInstance().load(
            this,
            getSharedPreferences("osmdroid", Context.MODE_PRIVATE)
        )
        Configuration.getInstance().userAgentValue = packageName
    }
}