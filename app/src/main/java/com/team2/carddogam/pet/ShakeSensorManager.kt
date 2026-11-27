package com.team2.carddogam.pet

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.util.Log
import kotlinx.coroutines.CancellationException

class ShakeSensorManager(
    context: Context,
    private val onShakeDetected: () -> Unit
) {
    private val sensorManager: SensorManager? =
        context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val accelerometer: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val calculator = ShakeCalculator()

    private var isListening = false
    private var sessionId = 0L

    val isShakeSensorAvailable: Boolean
        get() = accelerometer != null

    private val sensorEventListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent?) {
            if (!isListening) return
            val eventSessionId = sessionId
            if (event?.sensor?.type == Sensor.TYPE_ACCELEROMETER) {
                val values = event.values
                if (values.size >= 3) {
                    if (!isListening || eventSessionId != sessionId) {
                        return
                    }
                    val x = values[0]
                    val y = values[1]
                    val z = values[2]
                    // SensorEvent.timestamp is in nanoseconds. Convert to milliseconds.
                    val timestampMs = event.timestamp / 1_000_000L

                    val isShake = calculator.processReading(x, y, z, timestampMs)
                    if (isShake) {
                        if (!isListening || eventSessionId != sessionId) return
                        Log.d(TAG, "Shake detected!")
                        onShakeDetected()
                    }
                }
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
            // No-op
        }
    }

    fun startListening(): Boolean {
        if (isListening) {
            Log.w(TAG, "Shake sensor listener already registered.")
            return true
        }

        if (!isShakeSensorAvailable) {
            Log.w(TAG, "Accelerometer sensor is not available on this device.")
            return false
        }

        val manager = sensorManager
        val sensor = accelerometer
        if (manager == null || sensor == null) {
            Log.e(TAG, "SensorManager or Accelerometer sensor is null.")
            return false
        }

        return try {
            sessionId++ // Fixate session ID on registration to drop any stale events
            val registered = manager.registerListener(
                sensorEventListener,
                sensor,
                SensorManager.SENSOR_DELAY_UI
            )
            if (registered) {
                isListening = true
                calculator.resetSession()
                Log.d(TAG, "Shake sensor started listening successfully (sessionId: $sessionId).")
            } else {
                Log.e(TAG, "Failed to register shake sensor listener.")
            }
            registered
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "Exception occurred while registering shake sensor", e)
            false
        }
    }

    fun stopListening() {
        if (!isListening) {
            return
        }

        val manager = sensorManager
        if (manager != null) {
            try {
                manager.unregisterListener(sensorEventListener)
                Log.d(TAG, "Shake sensor stopped listening.")
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e(TAG, "Exception occurred while unregistering shake sensor", e)
            }
        }
        isListening = false
        sessionId++ // Invalidate session
        calculator.resetSession()
    }

    companion object {
        private const val TAG = "ShakeSensorManager"
    }
}
