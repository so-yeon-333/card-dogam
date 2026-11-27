package com.team2.carddogam.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface PendingScanDao {

    @Query("SELECT * FROM pending_scans WHERE ownerUid = :ownerUid ORDER BY createdAt")
    suspend fun getAll(ownerUid: String): List<PendingScanEntity>

    @Query("SELECT * FROM pending_scans WHERE ownerUid = :ownerUid AND id = :id")
    suspend fun get(ownerUid: String, id: String): PendingScanEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(scan: PendingScanEntity)

    @Query(
        "UPDATE pending_scans SET status = '${PendingScanStatus.DONE}', rawJson = :rawJson " +
            "WHERE id = :id AND status = '${PendingScanStatus.PENDING}'"
    )
    suspend fun markDone(id: String, rawJson: String): Int

    @Query("UPDATE pending_scans SET attempts = attempts + 1, status = :status WHERE id = :id")
    suspend fun recordFailure(id: String, status: String)

    @Query("DELETE FROM pending_scans WHERE id = :id")
    suspend fun delete(id: String)
}
