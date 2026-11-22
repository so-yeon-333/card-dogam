package com.team2.carddogam.data

import com.team2.carddogam.CardInfo

data class SavedCardDetail(
    val id: String,
    val cardInfo: CardInfo,
    val imagePath: String,
    val category: String
)
