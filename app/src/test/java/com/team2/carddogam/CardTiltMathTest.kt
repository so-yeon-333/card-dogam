package com.team2.carddogam

import android.view.Surface
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CardTiltMathTest {

    @Test
    fun portrait_keepsAxes() {
        val rates = CardTiltMath.toScreenRates(1f, 2f, Surface.ROTATION_0)
        assertEquals(ScreenRates(aroundX = 1f, aroundY = 2f), rates)
    }

    @Test
    fun landscape90_swapsAxes() {
        val rates = CardTiltMath.toScreenRates(1f, 2f, Surface.ROTATION_90)
        assertEquals(ScreenRates(aroundX = -2f, aroundY = 1f), rates)
    }

    @Test
    fun landscape270_swapsAxesTheOtherWay() {
        val rates = CardTiltMath.toScreenRates(1f, 2f, Surface.ROTATION_270)
        assertEquals(ScreenRates(aroundX = 2f, aroundY = -1f), rates)
    }

    @Test
    fun fastTurn_isLimitedToMaxAngle() {
        val angle = CardTiltMath.nextAngle(0f, 10_000f, 0.02f)
        assertEquals(CardTiltMath.MAX_ANGLE_DEGREES, angle, 0.0001f)

        val negative = CardTiltMath.nextAngle(0f, -10_000f, 0.02f)
        assertEquals(-CardTiltMath.MAX_ANGLE_DEGREES, negative, 0.0001f)
    }

    @Test
    fun holdingStill_returnsTowardsFlat() {
        var angle = 8f
        repeat(100) { angle = CardTiltMath.nextAngle(angle, 0f, 0.02f) } // 2 seconds
        assertTrue("angle should be close to 0 but was $angle", kotlin.math.abs(angle) < 0.5f)
    }

    @Test
    fun turning_movesAngleInSameDirection() {
        val angle = CardTiltMath.nextAngle(0f, 30f, 0.02f)
        assertTrue(angle > 0f)
    }
}
