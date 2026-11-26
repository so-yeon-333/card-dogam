package com.team2.carddogam.data

// The sync decisions, kept separate so they can be unit tested.
object CardSyncRules {

    // Firestore cards to copy to the phone: only ids the phone has never seen.
    // localIds must include cards waiting to be deleted, so a deleted card never comes back.
    fun idsToDownload(remoteIds: Collection<String>, localIds: Set<String>): List<String> {
        return remoteIds.filter { it !in localIds }
    }
}
