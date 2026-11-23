package com.team2.carddogam

import com.team2.carddogam.data.SavedCard
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CardSearchTest {

    private val pikachuCard = SavedCard(
        id = "1",
        nameEn = "Pikachu ex",
        nameKo = "피카츄 ex",
        category = "Pokemon",
        cardKind = "Pokemon",
        imagePath = "",
        createdAt = 0L,
        dexNumber = 25
    )

    private val lillieCard = SavedCard(
        id = "2",
        nameEn = null,
        nameKo = "릴리에의 결심",
        category = "Trainer",
        cardKind = "Supporter",
        imagePath = "",
        createdAt = 0L,
        dexNumber = null
    )

    @Test
    fun emptyQuery_matchesEverything() {
        assertTrue(CardSearch.matches(pikachuCard, ""))
        assertTrue(CardSearch.matches(pikachuCard, "   "))
    }

    @Test
    fun nameEnMatch() {
        assertTrue(CardSearch.matches(pikachuCard, "pika"))
        assertTrue(CardSearch.matches(pikachuCard, "PIKA"))
        assertFalse(CardSearch.matches(pikachuCard, "char"))
    }

    @Test
    fun nameKoMatch() {
        assertTrue(CardSearch.matches(pikachuCard, "피카 츄"))
        assertTrue(CardSearch.matches(lillieCard, "릴리"))
        assertFalse(CardSearch.matches(pikachuCard, "리자몽"))
    }

    @Test
    fun dexNumberMatch() {
        assertTrue(CardSearch.matches(pikachuCard, "25"))
        assertTrue(CardSearch.matches(pikachuCard, "#25"))
        assertTrue(CardSearch.matches(pikachuCard, "No.25"))
        assertFalse(CardSearch.matches(pikachuCard, "26"))
        assertFalse(CardSearch.matches(lillieCard, "25"))
    }
}
