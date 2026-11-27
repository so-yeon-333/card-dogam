package com.team2.carddogam.pet

import kotlin.math.sqrt

class ShakeCalculator(
    private val threshold: Float = 15.0f,
    private val peakWindowMs: Long = 500L,
    private val cooldownMs: Long = 1000L
) {
    private var lastShakeTimeMs: Long = 0L
    private val peakTimes = mutableListOf<Long>()
    private var wasAboveThreshold: Boolean = false

    fun processReading(x: Float, y: Float, z: Float, timestampMs: Long): Boolean {
        if (x.isNaN() || x.isInfinite() ||
            y.isNaN() || y.isInfinite() ||
            z.isNaN() || z.isInfinite() ||
            timestampMs < 0L
        ) {
            return false
        }

        val magnitude = sqrt((x * x + y * y + z * z).toDouble()).toFloat()
        if (magnitude.isNaN() || magnitude.isInfinite()) {
            return false
        }

        // Check cooldown
        if (lastShakeTimeMs > 0L && timestampMs - lastShakeTimeMs < cooldownMs) {
            return false
        }

        val isAbove = magnitude >= threshold

        if (isAbove) {
            if (!wasAboveThreshold) {
                // Rising edge / new peak detected
                peakTimes.add(timestampMs)
                wasAboveThreshold = true
            }
        } else {
            wasAboveThreshold = false
        }

        // Remove peaks outside the peakWindowMs
        peakTimes.removeAll { timestampMs - it > peakWindowMs }

        // Check if we have at least 2 distinct peaks within the window
        if (peakTimes.size >= 2) {
            // Check cooldown once more against lastShakeTimeMs
            if (lastShakeTimeMs == 0L || timestampMs - lastShakeTimeMs >= cooldownMs) {
                lastShakeTimeMs = timestampMs
                peakTimes.clear()
                wasAboveThreshold = false
                return true
            }
        }

        return false
    }

    fun resetSession() {
        lastShakeTimeMs = 0L
        peakTimes.clear()
        wasAboveThreshold = false
    }
}
