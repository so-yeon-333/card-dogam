package com.team2.carddogam

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CardInfoEditorTest {

    private val sampleCard = CardInfo(
        cardKind = "Pokemon",
        aceSpec = false,
        nameKo = "피카츄",
        nameEn = "Pikachu",
        notes = "Test notes",
        stage = "Basic",
        hp = 70,
        pokemonType = "Lightning",
        weaknessType = "Fighting",
        weaknessValue = "×2",
        resistanceType = null,
        resistanceValue = null,
        retreat = 1,
        prize = 1,
        special = emptyList(),
        rules = listOf(RuleBox(label = "Rule", effectEn = "Effect 1")),
        abilities = listOf(Ability(nameKo = "특성", nameEn = "Ability", effectEn = "Effect 2")),
        attacks = listOf(
            Attack(cost = listOf("Lightning"), nameKo = "전기충격", nameEn = "Thunder Shock", damage = "30", effectEn = ""),
            Attack(cost = listOf("Colorless"), nameKo = "몸통박치기", nameEn = "Tackle", damage = "20", effectEn = "")
        ),
        effectEn = null,
        energyType = null
    )

    @Test
    fun testEditNameEn() {
        val updated = CardInfoEditor.apply(sampleCard, "nameEn", "Pikachu ex")
        assertEquals("Pikachu ex", updated.nameEn)
    }

    @Test
    fun testEditHpValid() {
        val updated = CardInfoEditor.apply(sampleCard, "hp", "120")
        assertEquals(120, updated.hp)
    }

    @Test
    fun testEditHpInvalid() {
        val updated = CardInfoEditor.apply(sampleCard, "hp", "abc")
        assertEquals(70, updated.hp)
    }

    @Test
    fun testEditSpecificAttack() {
        val updated = CardInfoEditor.apply(sampleCard, "attack.1.nameEn", "Mega Tackle")
        assertEquals("Thunder Shock", updated.attacks[0].nameEn)
        assertEquals("Mega Tackle", updated.attacks[1].nameEn)
    }

    @Test
    fun testEditAttackCost() {
        val updated = CardInfoEditor.apply(sampleCard, "attack.0.cost", "Grass, , Fire")
        assertEquals(listOf("Grass", "Fire"), updated.attacks[0].cost)
    }

    @Test
    fun testBlankNameToNull() {
        val updated = CardInfoEditor.apply(sampleCard, "nameKo", "   ")
        assertNull(updated.nameKo)
    }

    @Test
    fun testUnknownKey() {
        val updated = CardInfoEditor.apply(sampleCard, "unknown.key", "value")
        assertEquals(sampleCard, updated)
    }
}
