package com.team2.carddogam.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PendingScanRulesTest {

    private fun scan(status: String, attempts: Int) = PendingScanEntity(
        id = "p1",
        ownerUid = "uid",
        imagePath = "/pending/p1.jpg",
        category = "Pokemon",
        createdAt = 0L,
        status = status,
        attempts = attempts,
        rawJson = null
    )

    @Test
    fun pendingScan_isRetried() {
        assertTrue(PendingScanRules.shouldRetry(scan(PendingScanStatus.PENDING, 0)))
    }

    @Test
    fun doneOrFailedScan_isNotRetried() {
        assertFalse(PendingScanRules.shouldRetry(scan(PendingScanStatus.DONE, 0)))
        assertFalse(PendingScanRules.shouldRetry(scan(PendingScanStatus.FAILED, 1)))
    }

    @Test
    fun scanAtMaxAttempts_isNotRetried() {
        assertFalse(PendingScanRules.shouldRetry(scan(PendingScanStatus.PENDING, PendingScanRules.MAX_ATTEMPTS)))
    }

    @Test
    fun lastAllowedFailure_marksScanFailed() {
        assertEquals(PendingScanStatus.PENDING, PendingScanRules.statusAfterFailure(0))
        assertEquals(
            PendingScanStatus.FAILED,
            PendingScanRules.statusAfterFailure(PendingScanRules.MAX_ATTEMPTS - 1)
        )
    }
}
