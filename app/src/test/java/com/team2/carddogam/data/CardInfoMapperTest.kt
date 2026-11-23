package com.team2.carddogam.data

import com.team2.carddogam.Ability
import com.team2.carddogam.Attack
import com.team2.carddogam.CardInfo
import com.team2.carddogam.RuleBox
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CardInfoMapperTest {

    private val sampleCard = CardInfo(
        cardKind = "Pokemon",
        aceSpec = false,
        nameKo = "피카츄 ex",
        nameEn = "Pikachu ex",
        notes = null,
        stage = "Basic",
        hp = 200,
        pokemonType = "Lightning",
        weaknessType = "Fighting",
        weaknessValue = "×2",
        resistanceType = null,
        resistanceValue = null,
        retreat = 1,
        prize = 2,
        special = listOf("Pokémon ex"),
        rules = listOf(RuleBox(label = "Pokémon ex rule", effectEn = "Opponent takes 2 Prize cards.")),
        abilities = listOf(Ability(nameKo = "특성", nameEn = "Ability", effectEn = "Effect")),
        attacks = listOf(
            Attack(
                cost = listOf("Lightning", "Colorless"),
                nameKo = "백만볼트",
                nameEn = "Thunderbolt",
                damage = "120",
                effectEn = "Discard all Energy from this Pokémon."
            )
        ),
        effectEn = null,
        energyType = null,
        dexNumber = 25
    )

    @Test
    fun roundTrip_keepsAllFields() {
        val result = sampleCard.toFirestoreMap().toCardInfo()

        assertEquals(sampleCard, result)
    }

    @Test
    fun numbersStoredAsLong_becomeInt() {
        // Firestore returns whole numbers as Long.
        val map = sampleCard.toFirestoreMap() + mapOf(
            "hp" to 200L,
            "retreat" to 1L,
            "prize" to 2L
        )

        val result = map.toCardInfo()

        assertEquals(200, result.hp)
        assertEquals(1, result.retreat)
        assertEquals(2, result.prize)
    }

    @Test
    fun missingFields_becomeNullOrEmpty() {
        val result = emptyMap<String, Any?>().toCardInfo()

        assertNull(result.nameEn)
        assertNull(result.hp)
        assertNull(result.dexNumber)
        assertFalse(result.aceSpec)
        assertTrue(result.special.isEmpty())
        assertTrue(result.attacks.isEmpty())
    }

    @Test
    fun attackWithoutDamage_getsEmptyDamage() {
        val map = mapOf<String, Any?>(
            "attacks" to listOf(mapOf("nameEn" to "Tackle", "cost" to listOf("Colorless")))
        )

        val attack = map.toCardInfo().attacks.single()

        assertEquals("", attack.damage)
        assertEquals(listOf("Colorless"), attack.cost)
    }
}
