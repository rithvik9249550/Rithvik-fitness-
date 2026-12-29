package com.example.ui.components

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext

/**
 * Reads device pitch & roll via TYPE_ROTATION_VECTOR (with TYPE_GYROSCOPE fallback).
 * Returns a normalized Offset in [-1f, 1f] suitable for shifting specular reflections
 * without triggering full Compose tree recomposition (read inside draw/graphicsLayer blocks).
 */
@Composable
fun rememberGyroTiltState(enabled: Boolean): State<Offset> {
    val context = LocalContext.current
    val tiltState = remember { mutableStateOf(Offset(0f, 0f)) }

    DisposableEffect(context, enabled) {
        if (!enabled) {
            tiltState.value = Offset(0f, 0f)
            return@DisposableEffect onDispose {}
        }

        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val displayManager = context.getSystemService(DisplayManager::class.java)
        val rotationSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val gyroSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)

        val rotationMatrix = FloatArray(9)
        val remappedMatrix = FloatArray(9)
        val orientation = FloatArray(3)
        var smoothX = 0f
        var smoothY = 0f
        var lastTimestamp = 0L

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val rotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation
                    ?: Surface.ROTATION_0
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                        val (axisX, axisY) = when (rotation) {
                            Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
                            Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
                            Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
                            else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
                        }
                        SensorManager.remapCoordinateSystem(rotationMatrix, axisX, axisY, remappedMatrix)
                        SensorManager.getOrientation(remappedMatrix, orientation)
                        val pitch = (orientation[1] / 0.8f).coerceIn(-1f, 1f)
                        val roll = (orientation[2] / 0.8f).coerceIn(-1f, 1f)
                        smoothX += (roll - smoothX) * 0.14f
                        smoothY += (pitch - smoothY) * 0.14f
                        tiltState.value = Offset(smoothX, smoothY)
                    }
                    Sensor.TYPE_GYROSCOPE -> {
                        if (lastTimestamp != 0L) {
                            val dt = (event.timestamp - lastTimestamp) * 1e-9f
                            val gx = event.values[1] * dt * 1.6f
                            val gy = event.values[0] * dt * 1.6f
                            smoothX = (smoothX + gx).coerceIn(-1f, 1f) * 0.96f
                            smoothY = (smoothY + gy).coerceIn(-1f, 1f) * 0.96f
                            tiltState.value = Offset(smoothX, smoothY)
                        }
                        lastTimestamp = event.timestamp
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        val registered = when {
            sensorManager == null -> false
            rotationSensor != null -> sensorManager.registerListener(
                listener,
                rotationSensor,
                SensorManager.SENSOR_DELAY_GAME
            )
            gyroSensor != null -> sensorManager.registerListener(
                listener,
                gyroSensor,
                SensorManager.SENSOR_DELAY_GAME
            )
            else -> false
        }

        onDispose {
            if (registered && sensorManager != null) {
                sensorManager.unregisterListener(listener)
            }
        }
    }

    return tiltState
}
