package com.team2.carddogam.pet

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ShakeCalculatorTest {

    private lateinit var calculator: ShakeCalculator

    @Before
    fun setUp() {
        calculator = ShakeCalculator(threshold = 15.0f, peakWindowMs = 500L, cooldownMs = 1000L)
    }

    @Test
    fun testStationaryState() {
        // x=0, y=0, z=9.81 -> magnitude ≈ 9.81 (< 15.0)
        val result = calculator.processReading(0f, 0f, 9.81f, 1000L)
        assertFalse(result)
    }

    @Test
    fun testDifferentOrientationsStationary() {
        assertFalse(calculator.processReading(9.81f, 0f, 0f, 1000L))
        assertFalse(calculator.processReading(0f, 9.81f, 0f, 1000L))
        assertFalse(calculator.processReading(5f, 5f, 5f, 1000L)) // mag ≈ 8.66
    }

    @Test
    fun testSubThresholdMovements() {
        // magnitude ≈ 11.18 (< 15.0)
        assertFalse(calculator.processReading(10f, 0f, 5f, 1000L))
    }

    @Test
    fun testValidMultiPeakShakePattern() {
        val time = 1000L
        // Peak 1
        assertFalse(calculator.processReading(15f, 0f, 0f, time)) // mag = 15.0
        // Drop below threshold
        assertFalse(calculator.processReading(0f, 0f, 9.81f, time + 100L))
        // Peak 2 (within 500ms window)
        val shakeDetected = calculator.processReading(0f, 16f, 0f, time + 200L) // mag = 16.0
        assertTrue(shakeDetected)
    }

    @Test
    fun testSingleImpactIgnored() {
        val time = 1000L
        // Single peak only, no second peak
        assertFalse(calculator.processReading(20f, 0f, 0f, time))
        // Stays high or drops without second peak
        assertFalse(calculator.processReading(0f, 0f, 9.81f, time + 200L))
    }

    @Test
    fun testCooldownPeriod() {
        val time = 1000L
        // First valid shake
        calculator.processReading(15f, 0f, 0f, time)
        calculator.processReading(0f, 0f, 9.81f, time + 100L)
        assertTrue(calculator.processReading(0f, 16f, 0f, time + 200L)) // Shake detected at t=1200L

        // Second shake attempt within 1000ms cooldown (e.g., at t=1500L)
        calculator.processReading(15f, 0f, 0f, time + 500L)
        calculator.processReading(0f, 0f, 9.81f, time + 600L)
        val secondShake = calculator.processReading(0f, 16f, 0f, time + 700L)
        assertFalse(secondShake) // Ignored due to cooldown
    }

    @Test
    fun testCooldownExpiration() {
        val time = 1000L
        // First valid shake
        calculator.processReading(15f, 0f, 0f, time)
        calculator.processReading(0f, 0f, 9.81f, time + 100L)
        assertTrue(calculator.processReading(0f, 16f, 0f, time + 200L)) // t=1200L

        // Second shake attempt after 1000ms cooldown (e.g., at t=2300L, delta = 1100ms)
        val newTime = time + 1300L
        calculator.processReading(15f, 0f, 0f, newTime)
        calculator.processReading(0f, 0f, 9.81f, newTime + 100L)
        val secondShake = calculator.processReading(0f, 16f, 0f, newTime + 200L)
        assertTrue(secondShake) // Allowed after cooldown
    }

    @Test
    fun testContinuousHighAcceleration() {
        val time = 1000L
        // Continuous high acceleration without dropping below threshold only records 1 peak, so it does not trigger a shake
        assertFalse(calculator.processReading(15f, 0f, 0f, time)) // First peak
        assertFalse(calculator.processReading(16f, 0f, 0f, time + 50L)) // Still above, no new peak
        assertFalse(calculator.processReading(17f, 0f, 0f, time + 100L)) // Still above, no new peak
    }

    @Test
    fun testSessionReset() {
        val time = 1000L
        calculator.processReading(15f, 0f, 0f, time)
        calculator.processReading(0f, 0f, 9.81f, time + 100L)
        assertTrue(calculator.processReading(0f, 16f, 0f, time + 200L))

        calculator.resetSession()

        // After reset, cooldown is cleared, so immediate shake should be possible if peaks match
        val newTime = time + 300L
        calculator.processReading(15f, 0f, 0f, newTime)
        calculator.processReading(0f, 0f, 9.81f, newTime + 50L)
        assertTrue(calculator.processReading(0f, 16f, 0f, newTime + 100L))
    }

    @Test
    fun testAbnormalInputsAndNegativeValues() {
        // Negative values are valid direction vectors (e.g. -15 magnitude)
        assertFalse(calculator.processReading(-15f, 0f, 0f, 1000L))
        assertFalse(calculator.processReading(0f, 0f, 9.81f, 1100L))
        assertTrue(calculator.processReading(0f, -16f, 0f, 1200L))

        calculator.resetSession()

        // NaN and Infinity should be safely ignored
        assertFalse(calculator.processReading(Float.NaN, 0f, 0f, 1000L))
        assertFalse(calculator.processReading(Float.POSITIVE_INFINITY, 0f, 0f, 1000L))
        assertFalse(calculator.processReading(15f, Float.NaN, 0f, 1000L))
        assertFalse(calculator.processReading(15f, 15f, Float.NEGATIVE_INFINITY, 1000L))
        assertFalse(calculator.processReading(15f, 15f, 15f, -1L)) // negative timestamp
    }
}
