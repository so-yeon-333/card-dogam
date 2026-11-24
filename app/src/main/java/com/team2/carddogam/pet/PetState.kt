package com.team2.carddogam.pet

data class PetState(
    val pokemonId: Int,            // Pokédex number of the chosen card
    val name: String?,             // from PokéAPI, null until loaded
    val artworkUrl: String?,       // PokéAPI official artwork, null until loaded / offline
    val xp: Int,                   // total XP; level is derived, never stored
    val happiness: Float,          // 0..100
    val fullness: Float,           // 0..100
    val totalSteps: Int,           // steps counted for this pet
    val leftoverSteps: Int,        // steps not yet turned into XP (fewer than STEPS_PER_XP)
    val lastUpdatedAtMillis: Long  // for time decay
) {
    val level: Int get() = 1 + xp / PetBalance.XP_PER_LEVEL
    val xpInLevel: Int get() = xp % PetBalance.XP_PER_LEVEL
    val hasBonus: Boolean get() = happiness >= PetBalance.BONUS_MIN_STAT && fullness >= PetBalance.BONUS_MIN_STAT

    companion object {
        fun newPet(pokemonId: Int, nowMillis: Long): PetState {
            return PetState(
                pokemonId = pokemonId,
                name = null,
                artworkUrl = null,
                xp = 0,
                happiness = PetBalance.MAX_STAT,
                fullness = PetBalance.MAX_STAT,
                totalSteps = 0,
                leftoverSteps = 0,
                lastUpdatedAtMillis = nowMillis
            )
        }
    }
}
