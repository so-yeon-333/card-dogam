package com.team2.carddogam.pet

object PetRules {
    fun addSteps(state: PetState, deltaSteps: Int): PetState {
        if (deltaSteps <= 0) return state
        val total = state.leftoverSteps + deltaSteps
        var xpGain = total / PetBalance.STEPS_PER_XP
        if (state.hasBonus) {
            xpGain *= PetBalance.BONUS_MULTIPLIER
        }
        return state.copy(
            xp = state.xp + xpGain,
            leftoverSteps = total % PetBalance.STEPS_PER_XP,
            totalSteps = state.totalSteps + deltaSteps
        )
    }

    fun addHappiness(state: PetState, amount: Float): PetState {
        val newHappiness = (state.happiness + amount).coerceIn(PetBalance.MIN_STAT, PetBalance.MAX_STAT)
        return state.copy(happiness = newHappiness)
    }

    fun addFullness(state: PetState, amount: Float): PetState {
        val newFullness = (state.fullness + amount).coerceIn(PetBalance.MIN_STAT, PetBalance.MAX_STAT)
        return state.copy(fullness = newFullness)
    }
}
