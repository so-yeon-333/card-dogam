package com.team2.carddogam.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

// A scanned card whose Gemini reading has not finished yet (e.g. it was scanned offline).
// The photo is copied to filesDir/pending, so it survives after the scanner's own copy is gone.
@Entity(tableName = "pending_scans", indices = [Index("ownerUid")])
data class PendingScanEntity(
    @PrimaryKey val id: String,
    val ownerUid: String,
    val imagePath: String,
    val category: String,
    val createdAt: Long,
    val status: String,
    // How many times the reading was tried again; it stops at PendingScanRules.MAX_ATTEMPTS.
    val attempts: Int,
    // Gemini's raw JSON answer once it is DONE, for Review to parse with CardInfoParser.
    val rawJson: String?
)

object PendingScanStatus {
    // Waiting for the internet / the next try.
    const val PENDING = "pending"

    // Gemini answered; waiting for the user to check it in Review.
    const val DONE = "done"

    // Gemini could not read it after MAX_ATTEMPTS tries.
    const val FAILED = "failed"
}
