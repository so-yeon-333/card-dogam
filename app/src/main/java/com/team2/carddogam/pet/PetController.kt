package com.team2.carddogam.pet

import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

interface PetController {
    /** null = no pet chosen yet */
    val state: StateFlow<PetState?>

    /** emits the new level once per level-up (for the in-app message) */
    val levelUps: SharedFlow<Int>

    /** create or replace the pet (replacing resets growth) */
    fun selectPet(pokemonId: Int)

    /** only NEW steps (StepSensorManager.onStepsCalculated) */
    fun onStepsAdded(deltaSteps: Int)

    /** +happiness */
    fun onShake()

    /** +fullness (tap on the artwork) */
    fun onFeed()

    /** apply time decay, e.g. when the Pet tab is shown */
    fun refresh()
}
