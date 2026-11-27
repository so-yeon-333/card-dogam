package com.team2.carddogam.data

import org.junit.Assert.assertEquals
import org.junit.Test

class CardSyncRulesTest {

    @Test
    fun downloadsOnlyCardsThePhoneHasNeverSeen() {
        val result = CardSyncRules.idsToDownload(
            remoteIds = listOf("a", "b", "c"),
            localIds = setOf("a")
        )
        assertEquals(listOf("b", "c"), result)
    }

    @Test
    fun cardWaitingToBeDeleted_isNotDownloadedAgain() {
        // "b" was deleted offline: its hidden row is still in Room, Firestore still has it.
        val result = CardSyncRules.idsToDownload(
            remoteIds = listOf("a", "b"),
            localIds = setOf("a", "b")
        )
        assertEquals(emptyList<String>(), result)
    }

    @Test
    fun emptyFirestore_downloadsNothing() {
        assertEquals(emptyList<String>(), CardSyncRules.idsToDownload(emptyList(), setOf("a")))
    }
}
