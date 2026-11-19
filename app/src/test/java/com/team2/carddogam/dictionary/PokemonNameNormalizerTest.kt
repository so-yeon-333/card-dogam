package com.team2.carddogam.dictionary

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PokemonNameNormalizerTest {

    @Test
    fun testNormalizer() {
        assertEquals("pikachu", PokemonNameNormalizer.toSpeciesSlug("Pikachu ex"))
        assertEquals("ditto", PokemonNameNormalizer.toSpeciesSlug("Ditto"))
        assertEquals("mr-mime", PokemonNameNormalizer.toSpeciesSlug("Mr. Mime"))
        assertEquals("farfetchd", PokemonNameNormalizer.toSpeciesSlug("Farfetch'd"))
        assertEquals("mewtwo", PokemonNameNormalizer.toSpeciesSlug("Team Rocket's Mewtwo ex"))
        assertEquals("ho-oh", PokemonNameNormalizer.toSpeciesSlug("Ethan's Ho-Oh ex"))
        assertEquals("vulpix", PokemonNameNormalizer.toSpeciesSlug("Alolan Vulpix"))
        assertEquals("flabebe", PokemonNameNormalizer.toSpeciesSlug("Flabébé"))
        assertEquals("charizard", PokemonNameNormalizer.toSpeciesSlug("Charizard VSTAR"))
        assertNull(PokemonNameNormalizer.toSpeciesSlug("   "))
    }
}
