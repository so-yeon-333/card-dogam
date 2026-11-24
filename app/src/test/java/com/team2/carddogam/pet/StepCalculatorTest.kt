package com.team2.carddogam.pet

import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class StepCalculatorTest {

    private lateinit var calculator: StepCalculator

    @Before
    fun setUp() {
        calculator = StepCalculator()
    }

    @Test
    fun testInitialValueEstablishesBaseline() {
        val delta = calculator.calculateDelta(1000L)
        assertEquals(0, delta)
    }

    @Test
    fun testIncrementalSteps() {
        calculator.calculateDelta(1000L) // Baseline
        val delta1 = calculator.calculateDelta(1005L)
        assertEquals(5, delta1)

        val delta2 = calculator.calculateDelta(1012L)
        assertEquals(7, delta2)
    }

    @Test
    fun testDuplicateValuesIgnored() {
        calculator.calculateDelta(1000L)
        calculator.calculateDelta(1005L)

        val delta = calculator.calculateDelta(1005L)
        assertEquals(0, delta)
    }

    @Test
    fun testValueDecreaseOrResetResetsBaseline() {
        calculator.calculateDelta(1000L)
        calculator.calculateDelta(1050L)

        // Device reboot / sensor reset (value drops to 100)
        val delta = calculator.calculateDelta(100L)
        assertEquals(0, delta)

        // Next value after reset
        val deltaAfterReset = calculator.calculateDelta(105L)
        assertEquals(5, deltaAfterReset)
    }

    @Test
    fun testNegativeValuesIgnored() {
        val delta = calculator.calculateDelta(-1L)
        assertEquals(0, delta)
    }

    @Test
    fun testResetSessionScenario() {
        // Initial input 1000 -> 0
        val d1 = calculator.calculateDelta(1000L)
        assertEquals(0, d1)

        // Next input 1010 -> 10
        val d2 = calculator.calculateDelta(1010L)
        assertEquals(10, d2)

        // Call resetSession()
        calculator.resetSession()

        // Input after re-registration 1100 -> 0 (new baseline)
        val d3 = calculator.calculateDelta(1100L)
        assertEquals(0, d3)

        // Next input 1105 -> 5
        val d4 = calculator.calculateDelta(1105L)
        assertEquals(5, d4)
    }
}
