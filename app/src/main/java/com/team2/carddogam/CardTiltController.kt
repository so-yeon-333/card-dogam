package com.team2.carddogam

import android.animation.ValueAnimator
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface
import android.view.View

// Tilts a view slightly in 3D when the phone is turned, using the gyroscope.
// Call start() in onResume and stop() in onPause, so the sensor only runs while the screen is visible.
class CardTiltController(context: Context, private val target: View) : SensorEventListener {

    private val sensorManager: SensorManager? = context.getSystemService(SensorManager::class.java)
    private val gyroscope: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)

    private var angleX = 0f
    private var angleY = 0f
    private var lastTimestampNs = 0L
    private var displayRotation = Surface.ROTATION_0

    init {
        // A far-away "camera" makes the 3D turn look natural instead of stretched.
        target.cameraDistance = CAMERA_DISTANCE * target.resources.displayMetrics.density
    }

    // False without a gyroscope, or when the user turned off animations in Accessibility settings.
    val isAvailable: Boolean
        get() = gyroscope != null && ValueAnimator.areAnimatorsEnabled()

    fun start() {
        val sensor = gyroscope ?: return
        if (!isAvailable) return

        displayRotation = target.display?.rotation ?: Surface.ROTATION_0
        lastTimestampNs = 0L
        sensorManager?.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME)
    }

    fun stop() {
        sensorManager?.unregisterListener(this)
        angleX = 0f
        angleY = 0f
        target.rotationX = 0f
        target.rotationY = 0f
    }

    override fun onSensorChanged(event: SensorEvent) {
        // The first reading only gives a start time.
        if (lastTimestampNs == 0L) {
            lastTimestampNs = event.timestamp
            return
        }
        val dtSeconds = ((event.timestamp - lastTimestampNs) / NANOS_PER_SECOND).coerceAtMost(MAX_STEP_SECONDS)
        lastTimestampNs = event.timestamp

        // Gyroscope values are radians per second around the device's X and Y axes.
        val rates = CardTiltMath.toScreenRates(
            deviceRateX = Math.toDegrees(event.values[0].toDouble()).toFloat(),
            deviceRateY = Math.toDegrees(event.values[1].toDouble()).toFloat(),
            displayRotation = displayRotation
        )
        angleX = CardTiltMath.nextAngle(angleX, rates.aroundX, dtSeconds)
        angleY = CardTiltMath.nextAngle(angleY, rates.aroundY, dtSeconds)

        target.rotationX = angleX
        target.rotationY = angleY
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    companion object {
        private const val CAMERA_DISTANCE = 8000f
        private const val NANOS_PER_SECOND = 1_000_000_000f
        // After a pause the gap between readings can be long; don't jump.
        private const val MAX_STEP_SECONDS = 0.1f
    }
}
