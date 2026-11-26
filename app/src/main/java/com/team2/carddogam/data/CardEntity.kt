package com.team2.carddogam.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

// One saved card in Room. The list fields are separate columns; the full CardInfo is stored as JSON.
@Entity(tableName = "cards", indices = [Index("ownerUid")])
data class CardEntity(
    @PrimaryKey val id: String,
    val ownerUid: String,
    val gameId: String,
    val category: String,
    val imagePath: String,
    val createdAt: Long,
    val updatedAt: Long,
    val favorite: Boolean,
    val nameEn: String?,
    val nameKo: String?,
    val cardKind: String?,
    val dexNumber: Int?,
    val cardInfoJson: String,
    val syncState: String
)
