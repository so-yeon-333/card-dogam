package com.team2.carddogam.dictionary

import java.text.Normalizer

object PokemonNameNormalizer {
    fun toSpeciesSlug(nameEn: String): String? {
        var s = nameEn.trim()
        if (s.isBlank()) return null

        // Remove owner prefix ending in "'s " or "’s "
        s = s.replace(Regex("^.*?[‘’'']s\\s+", RegexOption.IGNORE_CASE), "")

        // Remove leading "Mega " and regional words
        val leadingPrefixes = listOf("Mega ", "Alolan ", "Galarian ", "Hisuian ", "Paldean ")
        for (prefix in leadingPrefixes) {
            if (s.startsWith(prefix, ignoreCase = true)) {
                s = s.substring(prefix.length).trim()
            }
        }

        // Remove trailing card suffixes
        val trailingSuffixes = listOf(" ex", " EX", " V", " VMAX", " VSTAR", " GX")
        for (suffix in trailingSuffixes) {
            if (s.endsWith(suffix, ignoreCase = true)) {
                s = s.substring(0, s.length - suffix.length).trim()
            }
        }

        // Remove accents using NFD and combining diacritical marks
        val nfd = Normalizer.normalize(s, Normalizer.Form.NFD)
        s = nfd.replace(Regex("\\p{Mn}+"), "")

        // Lowercase
        s = s.lowercase()

        // Remove '.' and ''' and '’'
        s = s.replace(".", "").replace("'", "").replace("’", "").replace("''", "")

        // Spaces -> "-"
        s = s.replace(Regex("\\s+"), "-")

        // Collapse repeated "-"
        s = s.replace(Regex("-+"), "-")

        // Trim leading/trailing dashes
        s = s.trim('-')

        return s.ifBlank { null }
    }
}
