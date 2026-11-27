package com.team2.carddogam.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface CardDao {

    // Cards waiting to be deleted are hidden everywhere in the app.
    @Query(
        "SELECT * FROM cards WHERE ownerUid = :ownerUid AND gameId = :gameId " +
            "AND syncState != '${SyncState.PENDING_DELETE}' ORDER BY createdAt DESC"
    )
    suspend fun getCards(ownerUid: String, gameId: String): List<CardEntity>

    @Query(
        "SELECT * FROM cards WHERE ownerUid = :ownerUid AND id = :id " +
            "AND syncState != '${SyncState.PENDING_DELETE}'"
    )
    suspend fun getCard(ownerUid: String, id: String): CardEntity?

    @Query(
        "SELECT COUNT(*) FROM cards WHERE ownerUid = :ownerUid AND gameId = :gameId " +
            "AND syncState != '${SyncState.PENDING_DELETE}'"
    )
    suspend fun countCards(ownerUid: String, gameId: String): Int

    // Includes cards waiting to be deleted, so the download skips them.
    @Query("SELECT id FROM cards WHERE ownerUid = :ownerUid")
    suspend fun getAllIds(ownerUid: String): List<String>

    @Query("SELECT * FROM cards WHERE ownerUid = :ownerUid AND syncState != '${SyncState.SYNCED}'")
    suspend fun getPending(ownerUid: String): List<CardEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(card: CardEntity)

    // For downloaded cards: a card that is already on the phone (also a waiting delete) is kept as it is.
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfMissing(cards: List<CardEntity>): List<Long>

    // Only marks the card synced when it was not changed again while it was uploading.
    @Query(
        "UPDATE cards SET syncState = '${SyncState.SYNCED}' " +
            "WHERE id = :id AND updatedAt = :updatedAt AND syncState = '${SyncState.PENDING_UPSERT}'"
    )
    suspend fun markSynced(id: String, updatedAt: Long)

    // Removes the hidden row after Firestore has deleted the card.
    @Query("DELETE FROM cards WHERE id = :id AND syncState = '${SyncState.PENDING_DELETE}'")
    suspend fun removeDeleted(id: String)
}
