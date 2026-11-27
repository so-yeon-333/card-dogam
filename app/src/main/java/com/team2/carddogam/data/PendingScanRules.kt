package com.team2.carddogam.data

// The retry decisions, kept separate so they can be unit tested.
object PendingScanRules {

    // A photo Gemini can't read would otherwise be sent again on every app open.
    const val MAX_ATTEMPTS = 3

    fun shouldRetry(scan: PendingScanEntity): Boolean {
        return scan.status == PendingScanStatus.PENDING && scan.attempts < MAX_ATTEMPTS
    }

    // The status after one more failed try.
    fun statusAfterFailure(attemptsSoFar: Int): String {
        return if (attemptsSoFar + 1 >= MAX_ATTEMPTS) PendingScanStatus.FAILED else PendingScanStatus.PENDING
    }
}
