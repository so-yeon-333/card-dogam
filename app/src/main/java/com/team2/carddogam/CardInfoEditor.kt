package com.team2.carddogam

object CardInfoEditor {
    fun isNumberField(key: String): Boolean {
        return key == "hp" || key == "retreat" || key == "prize"
    }

    fun apply(info: CardInfo, key: String, newText: String): CardInfo {
        val trimmed = newText.trim()
        val nullIfBlank = trimmed.ifBlank { null }

        when (key) {
            "nameKo" -> return info.copy(nameKo = nullIfBlank)
            "nameEn" -> return info.copy(nameEn = nullIfBlank)
            "notes" -> return info.copy(notes = nullIfBlank)
            "stage" -> return info.copy(stage = nullIfBlank)
            "hp" -> return info.copy(hp = trimmed.toIntOrNull() ?: info.hp)
            "pokemonType" -> return info.copy(pokemonType = nullIfBlank)
            "weaknessType" -> return info.copy(weaknessType = nullIfBlank)
            "weaknessValue" -> return info.copy(weaknessValue = nullIfBlank)
            "resistanceType" -> return info.copy(resistanceType = nullIfBlank)
            "resistanceValue" -> return info.copy(resistanceValue = nullIfBlank)
            "retreat" -> return info.copy(retreat = trimmed.toIntOrNull() ?: info.retreat)
            "prize" -> return info.copy(prize = trimmed.toIntOrNull() ?: info.prize)
            "special" -> {
                val list = if (trimmed.isBlank()) emptyList() else trimmed.split(",").map { it.trim() }.filter { it.isNotBlank() }
                return info.copy(special = list)
            }
            "effectEn" -> return info.copy(effectEn = nullIfBlank)
            "energyType" -> return info.copy(energyType = nullIfBlank)
            else -> {
                if (key.startsWith("rule.")) {
                    val parts = key.split(".")
                    if (parts.size == 3) {
                        val index = parts[1].toIntOrNull() ?: return info
                        val field = parts[2]
                        val newRules = info.rules.mapIndexed { i, rule ->
                            if (i == index) {
                                when (field) {
                                    "label" -> rule.copy(label = nullIfBlank)
                                    "effectEn" -> rule.copy(effectEn = nullIfBlank)
                                    else -> rule
                                }
                            } else rule
                        }
                        return info.copy(rules = newRules)
                    }
                } else if (key.startsWith("ability.")) {
                    val parts = key.split(".")
                    if (parts.size == 3) {
                        val index = parts[1].toIntOrNull() ?: return info
                        val field = parts[2]
                        val newAbilities = info.abilities.mapIndexed { i, ability ->
                            if (i == index) {
                                when (field) {
                                    "nameKo" -> ability.copy(nameKo = nullIfBlank)
                                    "nameEn" -> ability.copy(nameEn = nullIfBlank)
                                    "effectEn" -> ability.copy(effectEn = nullIfBlank)
                                    else -> ability
                                }
                            } else ability
                        }
                        return info.copy(abilities = newAbilities)
                    }
                } else if (key.startsWith("attack.")) {
                    val parts = key.split(".")
                    if (parts.size == 3) {
                        val index = parts[1].toIntOrNull() ?: return info
                        val field = parts[2]
                        val newAttacks = info.attacks.mapIndexed { i, attack ->
                            if (i == index) {
                                when (field) {
                                    "cost" -> {
                                        val costList = if (trimmed.isBlank()) emptyList() else trimmed.split(",").map { it.trim() }.filter { it.isNotBlank() }
                                        attack.copy(cost = costList)
                                    }
                                    "nameKo" -> attack.copy(nameKo = nullIfBlank)
                                    "nameEn" -> attack.copy(nameEn = nullIfBlank)
                                    "damage" -> attack.copy(damage = trimmed) // Attack.damage non-null String, blank -> ""
                                    "effectEn" -> attack.copy(effectEn = nullIfBlank)
                                    else -> attack
                                }
                            } else attack
                        }
                        return info.copy(attacks = newAttacks)
                    }
                }
            }
        }
        return info
    }
}
