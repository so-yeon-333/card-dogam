package com.team2.carddogam

import com.team2.carddogam.data.SavedCard
import java.util.Locale

object CardSearch {
    private fun normalize(text: String): String {
        return text.lowercase(Locale.ROOT).filterNot { it.isWhitespace() }
    }

    // Empty query matches everything. Digits (optionally starting with "#" or "No.") match the Pokédex number.
    // Otherwise the query must be inside the Korean or English name. Case and spaces are ignored.
    fun matches(card: SavedCard, query: String): Boolean {
        val q = normalize(query)
        if (q.isEmpty()) return true

        val dexStr = q.removePrefix("#").removePrefix("no.").removePrefix("no")
        if (dexStr.isNotEmpty() && dexStr.all { it.isDigit() }) {
            val targetDex = dexStr.toIntOrNull()
            return card.dexNumber != null && card.dexNumber == targetDex
        }

        val nameKoNorm = normalize(card.nameKo.orEmpty())
        val nameEnNorm = normalize(card.nameEn.orEmpty())
        return nameKoNorm.contains(q) || nameEnNorm.contains(q)
    }
}
