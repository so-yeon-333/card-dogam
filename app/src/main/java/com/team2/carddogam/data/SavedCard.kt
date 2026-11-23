package com.team2.carddogam.data

data class SavedCard(
    val id: String,
    val nameEn: String?,
    val nameKo: String?,
    val category: String,
    val cardKind: String?,
    val imagePath: String,
    val createdAt: Long,
    val favorite: Boolean = false,
    val dexNumber: Int? = null
)
