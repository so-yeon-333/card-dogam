package com.team2.carddogam.pet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class PetRulesTest {

    @Test
    fun noBonus_15steps_gives1xp_leftover5() {
        val initial = PetState.newPet(25, 0L).copy(happiness = 50f)
        val result = PetRules.addSteps(initial, 15)

        assertEquals(1, result.xp)
        assertEquals(5, result.leftoverSteps)
        assertEquals(15, result.totalSteps)
    }

    @Test
    fun leftoverCarriesOver() {
        val initial = PetState.newPet(25, 0L).copy(happiness = 50f, leftoverSteps = 5)
        val result = PetRules.addSteps(initial, 5)

        assertEquals(1, result.xp)
        assertEquals(0, result.leftoverSteps)
        assertEquals(5, result.totalSteps)
    }

    @Test
    fun bonus_doublesXp() {
        val initial = PetState.newPet(25, 0L)
        val result = PetRules.addSteps(initial, 10)

        assertEquals(2, result.xp)
        assertEquals(0, result.leftoverSteps)
        assertEquals(10, result.totalSteps)
    }

    @Test
    fun zeroOrNegativeSteps_unchanged() {
        val initial = PetState.newPet(25, 0L)
        val res1 = PetRules.addSteps(initial, 0)
        val res2 = PetRules.addSteps(initial, -10)

        assertEquals(initial, res1)
        assertEquals(initial, res2)
    }

    @Test
    fun feed_clampsAtMax() {
        val initial = PetState.newPet(25, 0L).copy(fullness = 95f)
        val result = PetRules.addFullness(initial, 10f)

        assertEquals(100f, result.fullness, 0.001f)
    }

    @Test
    fun happiness_clampsAtMin() {
        val initial = PetState.newPet(25, 0L).copy(happiness = 5f)
        val result = PetRules.addHappiness(initial, -10f)

        assertEquals(0f, result.happiness, 0.001f)
    }

    @Test
    fun levelUp() {
        val initial = PetState.newPet(25, 0L).copy(happiness = 50f, xp = 99)
        val result = PetRules.addSteps(initial, 10)

        assertEquals(100, result.xp)
        assertEquals(2, result.level)
        assertEquals(0, result.xpInLevel)
    }

    @Test
    fun decay_twoHours() {
        val initial = PetState.newPet(25, 0L)
        val result = PetRules.applyDecay(initial, 2 * 3_600_000L)

        assertEquals(90f, result.happiness, 0.001f)
        assertEquals(80f, result.fullness, 0.001f)
        assertEquals(2 * 3_600_000L, result.lastUpdatedAtMillis)
    }

    @Test
    fun decay_clampsAtZero() {
        val initial = PetState.newPet(25, 0L)
        val result = PetRules.applyDecay(initial, 100 * 3_600_000L)

        assertEquals(0f, result.happiness, 0.001f)
        assertEquals(0f, result.fullness, 0.001f)
        assertEquals(100 * 3_600_000L, result.lastUpdatedAtMillis)
    }

    @Test
    fun decay_clockBack_noChange() {
        val initial = PetState.newPet(25, 5000L)
        val result = PetRules.applyDecay(initial, 4000L)

        assertEquals(100f, result.happiness, 0.001f)
        assertEquals(100f, result.fullness, 0.001f)
        assertEquals(4000L, result.lastUpdatedAtMillis)
    }

    @Test
    fun decay_turnsOffBonus() {
        val initial = PetState.newPet(25, 0L)
        val result = PetRules.applyDecay(initial, 4 * 3_600_000L)

        assertEquals(80f, result.happiness, 0.001f)
        assertEquals(60f, result.fullness, 0.001f)
        assertFalse(result.hasBonus)
    }
}
