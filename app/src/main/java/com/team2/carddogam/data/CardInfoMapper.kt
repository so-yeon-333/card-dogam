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
        "energyType" to energyType,
        "dexNumber" to dexNumber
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

fun Map<String, Any?>.toCardInfo(): CardInfo {
    return CardInfo(
        cardKind = this["cardKind"] as? String,
        aceSpec = this["aceSpec"] as? Boolean ?: false,
        nameKo = this["nameKo"] as? String,
        nameEn = this["nameEn"] as? String,
        notes = this["notes"] as? String,
        stage = this["stage"] as? String,
        hp = (this["hp"] as? Number)?.toInt(),
        pokemonType = this["pokemonType"] as? String,
        weaknessType = this["weaknessType"] as? String,
        weaknessValue = this["weaknessValue"] as? String,
        resistanceType = this["resistanceType"] as? String,
        resistanceValue = this["resistanceValue"] as? String,
        retreat = (this["retreat"] as? Number)?.toInt(),
        prize = (this["prize"] as? Number)?.toInt(),
        special = stringList(this["special"]),
        rules = mapList(this["rules"]).map { it.toRuleBox() },
        abilities = mapList(this["abilities"]).map { it.toAbility() },
        attacks = mapList(this["attacks"]).map { it.toAttack() },
        effectEn = this["effectEn"] as? String,
        energyType = this["energyType"] as? String,
        dexNumber = (this["dexNumber"] as? Number)?.toInt()
    )
}

private fun Map<String, Any?>.toRuleBox(): RuleBox {
    return RuleBox(
        label = this["label"] as? String,
        effectEn = this["effectEn"] as? String
    )
}

private fun Map<String, Any?>.toAbility(): Ability {
    return Ability(
        nameKo = this["nameKo"] as? String,
        nameEn = this["nameEn"] as? String,
        effectEn = this["effectEn"] as? String
    )
}

private fun Map<String, Any?>.toAttack(): Attack {
    return Attack(
        cost = stringList(this["cost"]),
        nameKo = this["nameKo"] as? String,
        nameEn = this["nameEn"] as? String,
        damage = this["damage"] as? String ?: "",
        effectEn = this["effectEn"] as? String
    )
}

// Firestore gives lists back as List<Any?>, so keep only the items of the right type.
private fun stringList(value: Any?): List<String> {
    return (value as? List<*>)?.filterIsInstance<String>() ?: emptyList()
}

private fun mapList(value: Any?): List<Map<String, Any?>> {
    return (value as? List<*>)?.mapNotNull { item ->
        (item as? Map<*, *>)?.mapKeys { it.key.toString() }
    } ?: emptyList()
}
