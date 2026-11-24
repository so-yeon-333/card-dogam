package com.team2.carddogam

import android.view.Surface

// How fast the phone turns around the screen's X axis (left-right line) and Y axis (top-bottom line).
data class ScreenRates(val aroundX: Float, val aroundY: Float)

// Small calculations for the card tilt effect, kept separate so they can be unit tested.
object CardTiltMath {

    // The card never tilts more than this.
    const val MAX_ANGLE_DEGREES = 15f

    // How much of the phone's turn is passed to the card (0.7 = 70 %).
    private const val SENSITIVITY = 0.7f

    // How fast the card returns to flat (part of the angle removed per second).
    private const val RETURN_PER_SECOND = 2f

    // The gyroscope reports device axes. Swap them to screen axes when the screen is rotated
    // (the same mapping as Android's "Accelerometer Play" sample).
    fun toScreenRates(deviceRateX: Float, deviceRateY: Float, displayRotation: Int): ScreenRates {
        return when (displayRotation) {
            Surface.ROTATION_90 -> ScreenRates(aroundX = -deviceRateY, aroundY = deviceRateX)
            Surface.ROTATION_180 -> ScreenRates(aroundX = -deviceRateX, aroundY = -deviceRateY)
            Surface.ROTATION_270 -> ScreenRates(aroundX = deviceRateY, aroundY = -deviceRateX)
            else -> ScreenRates(aroundX = deviceRateX, aroundY = deviceRateY)
        }
    }

    // New angle = old angle + turn during this step, then pulled a little back towards 0, then limited.
    fun nextAngle(angle: Float, rateDegreesPerSecond: Float, dtSeconds: Float): Float {
        val turned = angle + rateDegreesPerSecond * SENSITIVITY * dtSeconds
        val pulledBack = turned - turned * RETURN_PER_SECOND * dtSeconds
        return pulledBack.coerceIn(-MAX_ANGLE_DEGREES, MAX_ANGLE_DEGREES)
    }
}
