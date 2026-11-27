package com.team2.carddogam.pet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PetStateTest {

    @Test
    fun newPet_hasDefaultStats() {
        val state = PetState.newPet(25, 1000L)

        assertEquals(25, state.pokemonId)
        assertEquals(1, state.level)
        assertEquals(0, state.xp)
        assertEquals(0, state.xpInLevel)
        assertEquals(100f, state.happiness, 0.001f)
        assertEquals(100f, state.fullness, 0.001f)
        assertTrue(state.hasBonus)
    }

    @Test
    fun levelAndXpInLevel_derivedCorrectly() {
        val state = PetState(
            pokemonId = 25,
            name = "Pikachu",
            artworkUrl = null,
            xp = 250,
            happiness = 100f,
            fullness = 100f,
            totalSteps = 2500,
            leftoverSteps = 0,
            lastUpdatedAtMillis = 1000L
        )

        assertEquals(3, state.level)
        assertEquals(50, state.xpInLevel)
    }

    @Test
    fun hasBonus_falseWhenStatsBelowThreshold() {
        val state = PetState(
            pokemonId = 25,
            name = "Pikachu",
            artworkUrl = null,
            xp = 0,
            happiness = 69.9f,
            fullness = 100f,
            totalSteps = 0,
            leftoverSteps = 0,
            lastUpdatedAtMillis = 1000L
        )

        assertFalse(state.hasBonus)
    }
}
