package com.team2.carddogam.data

import com.team2.carddogam.Ability
import com.team2.carddogam.Attack
import com.team2.carddogam.CardInfo
import com.team2.carddogam.RuleBox

fun CardInfo.toFirestoreMap(): Map<String, Any?> {
    return mapOf(
        "cardKind" to cardKind,
        "aceSpec" to aceSpec,
        "nameKo" to nameKo,
        "nameEn" to nameEn,
        "notes" to notes,
        "stage" to stage,
        "hp" to hp,
        "pokemonType" to pokemonType,
        "weaknessType" to weaknessType,
        "weaknessValue" to weaknessValue,
        "resistanceType" to resistanceType,
        "resistanceValue" to resistanceValue,
        "retreat" to retreat,
        "prize" to prize,
        "special" to special,
        "rules" to rules.map { it.toFirestoreMap() },
        "abilities" to abilities.map { it.toFirestoreMap() },
        "attacks" to attacks.map { it.toFirestoreMap() },
        "effectEn" to effectEn,
        "energyType" to energyType
    )
}

fun RuleBox.toFirestoreMap(): Map<String, Any?> {
    return mapOf(
        "label" to label,
        "effectEn" to effectEn
    )
}

fun Ability.toFirestoreMap(): Map<String, Any?> {
    return mapOf(
        "nameKo" to nameKo,
        "nameEn" to nameEn,
        "effectEn" to effectEn
    )
}

fun Attack.toFirestoreMap(): Map<String, Any?> {
    return mapOf(
        "cost" to cost,
        "nameKo" to nameKo,
        "nameEn" to nameEn,
        "damage" to damage,
        "effectEn" to effectEn
    )
}
