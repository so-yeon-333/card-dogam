package com.team2.carddogam.pet

object PetRules {
    private const val MILLIS_PER_HOUR = 3_600_000f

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

    fun applyDecay(state: PetState, nowMillis: Long): PetState {
        if (nowMillis <= state.lastUpdatedAtMillis) {
            return state.copy(lastUpdatedAtMillis = nowMillis)
        }
        val hours = (nowMillis - state.lastUpdatedAtMillis) / MILLIS_PER_HOUR
        val happiness = (state.happiness - PetBalance.HAPPINESS_DECAY_PER_HOUR * hours).coerceIn(PetBalance.MIN_STAT, PetBalance.MAX_STAT)
        val fullness = (state.fullness - PetBalance.FULLNESS_DECAY_PER_HOUR * hours).coerceIn(PetBalance.MIN_STAT, PetBalance.MAX_STAT)
        return state.copy(
            happiness = happiness,
            fullness = fullness,
            lastUpdatedAtMillis = nowMillis
        )
    }
}
