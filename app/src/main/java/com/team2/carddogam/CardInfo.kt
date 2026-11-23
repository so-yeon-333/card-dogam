package com.team2.carddogam

data class CardInfo(
    val cardKind: String?,          // "Pokemon", "Item", "Supporter", "Stadium", "Pokemon Tool", "Basic Energy", "Special Energy"
    val aceSpec: Boolean,
    val nameKo: String?,
    val nameEn: String?,
    val notes: String?,
    // Pokemon only (null or empty list for other cards)
    val stage: String?,
    val hp: Int?,
    val pokemonType: String?,
    val weaknessType: String?,
    val weaknessValue: String?,     // e.g. "×2"
    val resistanceType: String?,
    val resistanceValue: String?,   // e.g. "-30"
    val retreat: Int?,
    val prize: Int?,
    val special: List<String>,      // e.g. ["Pokémon ex", "Tera"]
    val rules: List<RuleBox>,
    val abilities: List<Ability>,
    val attacks: List<Attack>,
    // Trainer / Energy only
    val effectEn: String?,
    val energyType: String?,
    val dexNumber: Int? = null   // Pokédex number from PokéAPI, filled on Review
)

data class Attack(
    val cost: List<String>,         // e.g. ["Grass", "Lightning", "Metal"]
    val nameKo: String?,
    val nameEn: String?,
    val damage: String,             // "300", "30×", "120+", or "" when there is no damage
    val effectEn: String?
)

data class Ability(val nameKo: String?, val nameEn: String?, val effectEn: String?)

data class RuleBox(val label: String?, val effectEn: String?)
