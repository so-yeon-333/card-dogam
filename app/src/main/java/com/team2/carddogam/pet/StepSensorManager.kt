package com.team2.carddogam.pet

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CancellationException

class StepSensorManager(
    private val context: Context,
    private val onStepsCalculated: (Int) -> Unit
) {
    private val sensorManager: SensorManager? =
        context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val stepSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
    private val calculator = StepCalculator()

    private var isListening = false
    private var sessionId = 0L

    val isStepSensorAvailable: Boolean
        get() = stepSensor != null

    fun hasActivityRecognitionPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACTIVITY_RECOGNITION
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private val sensorEventListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent?) {
            if (!isListening) return
            val eventSessionId = sessionId
            if (event?.sensor?.type == Sensor.TYPE_STEP_COUNTER) {
                val values = event.values
                if (values.isNotEmpty()) {
                    if (!isListening || eventSessionId != sessionId) {
                        return
                    }
                    val currentSteps = values[0].toLong()
                    val delta = calculator.calculateDelta(currentSteps)
                    if (delta > 0) {
                        if (!isListening || eventSessionId != sessionId) return
                        Log.d(TAG, "Step detected delta: $delta (raw: $currentSteps)")
                        onStepsCalculated(delta)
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
            Log.w(TAG, "Sensor listener already registered.")
            return true
        }

        if (!isStepSensorAvailable) {
            Log.w(TAG, "Step counter sensor is not available on this device.")
            return false
        }

        if (!hasActivityRecognitionPermission()) {
            Log.w(TAG, "ACTIVITY_RECOGNITION permission not granted.")
            return false
        }

        val manager = sensorManager
        val sensor = stepSensor
        if (manager == null || sensor == null) {
            Log.e(TAG, "SensorManager or StepSensor is null.")
            return false
        }

        return try {
            sessionId++ // Invalidate any stale/delayed events from previous sessions
            val registered = manager.registerListener(
                sensorEventListener,
                sensor,
                SensorManager.SENSOR_DELAY_UI
            )
            if (registered) {
                isListening = true
                calculator.resetSession()
                Log.d(TAG, "Step sensor started listening successfully (sessionId: $sessionId).")
            } else {
                Log.e(TAG, "Failed to register step sensor listener.")
            }
            registered
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "Exception occurred while registering step sensor", e)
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
                Log.d(TAG, "Step sensor stopped listening.")
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e(TAG, "Exception occurred while unregistering step sensor", e)
            }
        }
        isListening = false
        sessionId++ // Invalidate session to drop any lingering delayed events
        calculator.resetSession()
    }

    companion object {
        private const val TAG = "StepSensorManager"
    }
}
