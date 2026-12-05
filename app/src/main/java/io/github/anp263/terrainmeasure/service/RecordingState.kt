package io.github.anp263.terrainmeasure.service

import io.github.anp263.terrainmeasure.util.GeoPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object RecordingState {
    private val _points = MutableStateFlow<List<GeoPoint>>(emptyList())
    val points: StateFlow<List<GeoPoint>> = _points.asStateFlow()

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _lastAccuracy = MutableStateFlow<Float?>(null)
    val lastAccuracy: StateFlow<Float?> = _lastAccuracy.asStateFlow()

    fun addPoint(point: GeoPoint) {
        _points.value = _points.value + point
    }

    fun setRecording(recording: Boolean) {
        _isRecording.value = recording
        if (recording) {
            _points.value = emptyList()
            _lastAccuracy.value = null
        }
    }

    fun setLastAccuracy(accuracy: Float) {
        _lastAccuracy.value = accuracy
    }
}
