package com.team2.carddogam

import android.util.Log
import org.json.JSONArray
import org.json.JSONObject

object CardInfoParser {
    private const val TAG = "Reading"

    fun parse(raw: String): CardInfo? {
        return try {
            val cleaned = cleanJsonString(raw)
            val json = JSONObject(cleaned)

            CardInfo(
                cardKind = json.optStringOrNull("cardKind"),
                aceSpec = json.optBoolean("aceSpec", false),
                nameKo = json.optStringOrNull("nameKo"),
                nameEn = json.optStringOrNull("nameEn"),
                notes = json.optStringOrNull("notes"),
                stage = json.optStringOrNull("stage"),
                hp = json.optIntOrNull("hp"),
                pokemonType = json.optStringOrNull("pokemonType"),
                weaknessType = json.optStringOrNull("weaknessType"),
                weaknessValue = json.optStringOrNull("weaknessValue"),
                resistanceType = json.optStringOrNull("resistanceType"),
                resistanceValue = json.optStringOrNull("resistanceValue"),
                retreat = json.optIntOrNull("retreat"),
                prize = json.optIntOrNull("prize"),
                special = json.optStringList(json.optJSONArray("special")),
                rules = json.optRuleBoxList(json.optJSONArray("rules")),
                abilities = json.optAbilityList(json.optJSONArray("abilities")),
                attacks = json.optAttackList(json.optJSONArray("attacks")),
                effectEn = json.optStringOrNull("effectEn"),
                energyType = json.optStringOrNull("energyType")
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse CardInfo JSON", e)
            null
        }
    }

    private fun cleanJsonString(raw: String): String {
        var text = raw.trim()
        if (text.startsWith("```")) {
            val firstLineBreak = text.indexOf('\n')
            if (firstLineBreak != -1) {
                text = text.substring(firstLineBreak + 1)
            }
            if (text.endsWith("```")) {
                text = text.substring(0, text.length - 3)
            }
            text = text.trim()
        }
        val firstBrace = text.indexOf('{')
        val lastBrace = text.lastIndexOf('}')
        if (firstBrace != -1 && lastBrace != -1 && lastBrace > firstBrace) {
            text = text.substring(firstBrace, lastBrace + 1)
        }
        return text
    }

    private fun JSONObject.optStringOrNull(key: String): String? {
        if (!has(key) || isNull(key)) return null
        val value = optString(key, "").trim()
        return if (value.isBlank() || value.lowercase() == "null") null else value
    }

    private fun JSONObject.optIntOrNull(key: String): Int? {
        if (!has(key) || isNull(key)) return null
        val value = opt(key)
        return when (value) {
            is Number -> value.toInt()
            is String -> value.trim().toIntOrNull()
            else -> null
        }
    }

    private fun JSONObject.optBoolean(key: String, fallback: Boolean): Boolean {
        if (!has(key) || isNull(key)) return fallback
        val value = opt(key)
        return when (value) {
            is Boolean -> value
            is String -> value.trim().lowercase().toBooleanStrictOrNull() ?: fallback
            else -> fallback
        }
    }

    private fun JSONObject.optStringList(jsonArray: JSONArray?): List<String> {
        if (jsonArray == null) return emptyList()
        val list = mutableListOf<String>()
        for (i in 0 until jsonArray.length()) {
            val item = jsonArray.opt(i)
            if (item != null && item !is JSONObject && item !is JSONArray) {
                val str = item.toString().trim()
                if (str.isNotBlank() && str.lowercase() != "null") {
                    list.add(str)
                }
            }
        }
        return list
    }

    private fun JSONObject.optRuleBoxList(jsonArray: JSONArray?): List<RuleBox> {
        if (jsonArray == null) return emptyList()
        val list = mutableListOf<RuleBox>()
        for (i in 0 until jsonArray.length()) {
            val obj = jsonArray.optJSONObject(i)
            if (obj != null) {
                list.add(
                    RuleBox(
                        label = obj.optStringOrNull("label"),
                        effectEn = obj.optStringOrNull("effectEn")
                    )
                )
            }
        }
        return list
    }

    private fun JSONObject.optAbilityList(jsonArray: JSONArray?): List<Ability> {
        if (jsonArray == null) return emptyList()
        val list = mutableListOf<Ability>()
        for (i in 0 until jsonArray.length()) {
            val obj = jsonArray.optJSONObject(i)
            if (obj != null) {
                list.add(
                    Ability(
                        nameKo = obj.optStringOrNull("nameKo"),
                        nameEn = obj.optStringOrNull("nameEn"),
                        effectEn = obj.optStringOrNull("effectEn")
                    )
                )
            }
        }
        return list
    }

    private fun JSONObject.optAttackList(jsonArray: JSONArray?): List<Attack> {
        if (jsonArray == null) return emptyList()
        val list = mutableListOf<Attack>()
        for (i in 0 until jsonArray.length()) {
            val obj = jsonArray.optJSONObject(i)
            if (obj != null) {
                list.add(
                    Attack(
                        cost = obj.optStringList(obj.optJSONArray("cost")),
                        nameKo = obj.optStringOrNull("nameKo"),
                        nameEn = obj.optStringOrNull("nameEn"),
                        damage = obj.optStringOrNull("damage") ?: "",
                        effectEn = obj.optStringOrNull("effectEn")
                    )
                )
            }
        }
        return list
    }
}
