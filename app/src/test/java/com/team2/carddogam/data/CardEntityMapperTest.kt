package com.team2.carddogam.data

import com.team2.carddogam.Ability
import com.team2.carddogam.Attack
import com.team2.carddogam.CardInfo
import com.team2.carddogam.RuleBox
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CardEntityMapperTest {

    private val info = CardInfo(
        cardKind = "Pokemon",
        aceSpec = false,
        nameKo = "피카츄",
        nameEn = "Pikachu",
        notes = null,
        stage = "Basic",
        hp = 60,
        pokemonType = "Lightning",
        weaknessType = "Fighting",
        weaknessValue = "×2",
        resistanceType = null,
        resistanceValue = null,
        retreat = 1,
        prize = null,
        special = listOf("Pokémon ex"),
        rules = listOf(RuleBox(label = "ex rule", effectEn = "Opponent takes 2 Prize cards.")),
        abilities = listOf(Ability(nameKo = null, nameEn = "Static", effectEn = "Paralyze.")),
        attacks = listOf(Attack(cost = listOf("Lightning"), nameKo = null, nameEn = "Thunder", damage = "30", effectEn = null)),
        effectEn = null,
        energyType = null,
        dexNumber = 25
    )

    @Test
    fun cardInfo_survivesJsonRoundTrip() {
        assertEquals(info, cardInfoFromJson(info.toJson()))
    }

    @Test
    fun firestoreDocument_becomesSyncedEntity() {
        val data = mapOf<String, Any?>(
            "imagePath" to "/cards/x.jpg",
            "category" to "Pokemon",
            "createdAt" to 100L,
            "favorite" to true,
            "nameEn" to "Pikachu",
            "dexNumber" to 25L
        )
        val entity = cardEntityFromFirestore("x", "uid", data)
        assertEquals(SyncState.SYNCED, entity?.syncState)
        assertEquals(100L, entity?.updatedAt)
        assertEquals(true, entity?.favorite)
        assertEquals(25, entity?.dexNumber)
    }

    @Test
    fun firestoreDocumentWithoutImage_isSkipped() {
        assertNull(cardEntityFromFirestore("x", "uid", mapOf("nameEn" to "Pikachu")))
    }
}
