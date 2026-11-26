package com.team2.carddogam.data

// Where a card on the phone stands compared to Firestore.
object SyncState {
    // Firestore has the same card.
    const val SYNCED = "synced"

    // Saved or changed on the phone, not uploaded yet.
    const val PENDING_UPSERT = "pending_upsert"

    // Deleted on the phone. The row stays (hidden) until Firestore has deleted it too,
    // so a download can never bring the card back.
    const val PENDING_DELETE = "pending_delete"
}
