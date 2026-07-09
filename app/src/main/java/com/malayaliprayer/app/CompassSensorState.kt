package com.malayaliprayer.app

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlin.math.abs

internal data class CompassSensorState(
    val headingDegrees: Float?,
    val accuracy: CompassSensorAccuracy,
    val hasSensor: Boolean,
    val isActive: Boolean
)

internal enum class CompassSensorAccuracy {
    HIGH,
    MEDIUM,
    LOW,
    UNRELIABLE,
    UNAVAILABLE
}

@Composable
internal fun rememberCompassSensorState(): CompassSensorState {
    val context = LocalContext.current
    var headingDegrees by remember { mutableStateOf<Float?>(null) }
    var accuracy by remember { mutableStateOf(CompassSensorAccuracy.UNAVAILABLE) }
    var hasSensor by remember { mutableStateOf(false) }
    var isActive by remember { mutableStateOf(false) }

    DisposableEffect(context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val rotationVector = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        val gravity = FloatArray(3)
        val magnetic = FloatArray(3)
        var hasGravity = false
        var hasMagnetic = false

        fun updateHeading(rotationMatrix: FloatArray) {
            val adjustedMatrix = adjustedRotationMatrix(context, rotationMatrix)
            val orientation = FloatArray(3)
            SensorManager.getOrientation(adjustedMatrix, orientation)
            val heading = ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
            headingDegrees = headingDegrees?.let { smoothHeading(it, heading) } ?: heading
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        val rotationMatrix = FloatArray(9)
                        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                        updateHeading(rotationMatrix)
                    }

                    Sensor.TYPE_ACCELEROMETER -> {
                        lowPass(event.values, gravity)
                        hasGravity = true
                    }

                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        lowPass(event.values, magnetic)
                        hasMagnetic = true
                    }
                }

                if (rotationVector == null && hasGravity && hasMagnetic) {
                    val rotationMatrix = FloatArray(9)
                    if (SensorManager.getRotationMatrix(rotationMatrix, null, gravity, magnetic)) {
                        updateHeading(rotationMatrix)
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, sensorAccuracy: Int) {
                if (sensor?.type == Sensor.TYPE_MAGNETIC_FIELD || sensor?.type == Sensor.TYPE_ROTATION_VECTOR) {
                    accuracy = when (sensorAccuracy) {
                        SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> CompassSensorAccuracy.HIGH
                        SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> CompassSensorAccuracy.MEDIUM
                        SensorManager.SENSOR_STATUS_ACCURACY_LOW -> CompassSensorAccuracy.LOW
                        else -> CompassSensorAccuracy.UNRELIABLE
                    }
                }
            }
        }

        hasSensor = rotationVector != null || (accelerometer != null && magnetometer != null)
        isActive = when {
            rotationVector != null -> sensorManager.registerListener(
                listener,
                rotationVector,
                SensorManager.SENSOR_DELAY_UI
            )

            accelerometer != null && magnetometer != null -> {
                val accelActive = sensorManager.registerListener(
                    listener,
                    accelerometer,
                    SensorManager.SENSOR_DELAY_UI
                )
                val magneticActive = sensorManager.registerListener(
                    listener,
                    magnetometer,
                    SensorManager.SENSOR_DELAY_UI
                )
                accelActive && magneticActive
            }

            else -> false
        }
        accuracy = if (hasSensor && isActive) CompassSensorAccuracy.MEDIUM else CompassSensorAccuracy.UNAVAILABLE

        onDispose {
            sensorManager.unregisterListener(listener)
            isActive = false
        }
    }

    return CompassSensorState(
        headingDegrees = headingDegrees,
        accuracy = accuracy,
        hasSensor = hasSensor,
        isActive = isActive
    )
}

private fun adjustedRotationMatrix(context: Context, rotationMatrix: FloatArray): FloatArray {
    val displayRotation = (context.getSystemService(Context.WINDOW_SERVICE) as WindowManager)
        .defaultDisplay
        .rotation
    val adjusted = FloatArray(9)
    val remapped = when (displayRotation) {
        Surface.ROTATION_90 -> SensorManager.remapCoordinateSystem(
            rotationMatrix,
            SensorManager.AXIS_Y,
            SensorManager.AXIS_MINUS_X,
            adjusted
        )

        Surface.ROTATION_180 -> SensorManager.remapCoordinateSystem(
            rotationMatrix,
            SensorManager.AXIS_MINUS_X,
            SensorManager.AXIS_MINUS_Y,
            adjusted
        )

        Surface.ROTATION_270 -> SensorManager.remapCoordinateSystem(
            rotationMatrix,
            SensorManager.AXIS_MINUS_Y,
            SensorManager.AXIS_X,
            adjusted
        )

        else -> false
    }
    return if (remapped) adjusted else rotationMatrix
}

private fun lowPass(input: FloatArray, output: FloatArray) {
    val alpha = 0.15f
    input.indices.take(3).forEach { index ->
        output[index] += alpha * (input[index] - output[index])
    }
}

private fun smoothHeading(previous: Float, next: Float): Float {
    val delta = ((next - previous + 540f) % 360f) - 180f
    if (abs(delta) < 0.2f) return previous
    return (previous + delta * 0.18f + 360f) % 360f
}
