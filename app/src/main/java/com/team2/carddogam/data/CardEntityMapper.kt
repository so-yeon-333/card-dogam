package com.team2.carddogam.data

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.team2.carddogam.CardInfo

private val gson = Gson()
private val mapType = object : TypeToken<Map<String, Any?>>() {}.type

// CardInfo is stored as the same map that goes to Firestore, written as JSON.
fun CardInfo.toJson(): String = gson.toJson(toFirestoreMap())

fun cardInfoFromJson(json: String): CardInfo {
    val map: Map<String, Any?> = gson.fromJson(json, mapType) ?: emptyMap()
    return map.toCardInfo()
}

fun CardEntity.toSavedCard(): SavedCard {
    return SavedCard(
        id = id,
        nameEn = nameEn,
        nameKo = nameKo,
        category = category,
        cardKind = cardKind,
        imagePath = imagePath,
        createdAt = createdAt,
        favorite = favorite,
        dexNumber = dexNumber
    )
}

fun CardEntity.toSavedCardDetail(): SavedCardDetail {
    return SavedCardDetail(
        id = id,
        cardInfo = cardInfoFromJson(cardInfoJson),
        imagePath = imagePath,
        category = category
    )
}

// A copy of the card with new CardInfo. The list columns are updated from it too.
fun CardEntity.withCardInfo(cardInfo: CardInfo): CardEntity {
    return copy(
        nameEn = cardInfo.nameEn,
        nameKo = cardInfo.nameKo,
        cardKind = cardInfo.cardKind,
        dexNumber = cardInfo.dexNumber,
        cardInfoJson = cardInfo.toJson()
    )
}

// The Firestore document, with the same fields as before Room.
fun CardEntity.toFirestoreMap(): Map<String, Any?> {
    return mutableMapOf<String, Any?>(
        "gameId" to gameId,
        "category" to category,
        "imagePath" to imagePath,
        "createdAt" to createdAt,
        "updatedAt" to updatedAt,
        "favorite" to favorite
    ).apply {
        putAll(cardInfoFromJson(cardInfoJson).toFirestoreMap())
    }
}

// A card downloaded from Firestore. Returns null without an image path, like before.
fun cardEntityFromFirestore(id: String, ownerUid: String, data: Map<String, Any?>): CardEntity? {
    val imagePath = data["imagePath"] as? String ?: return null
    val cardInfo = data.toCardInfo()
    val createdAt = (data["createdAt"] as? Number)?.toLong() ?: 0L
    return CardEntity(
        id = id,
        ownerUid = ownerUid,
        gameId = data["gameId"] as? String ?: "pokemon",
        category = data["category"] as? String ?: "NoCategory",
        imagePath = imagePath,
        createdAt = createdAt,
        updatedAt = (data["updatedAt"] as? Number)?.toLong() ?: createdAt,
        favorite = data["favorite"] as? Boolean ?: false,
        nameEn = cardInfo.nameEn,
        nameKo = cardInfo.nameKo,
        cardKind = cardInfo.cardKind,
        dexNumber = cardInfo.dexNumber,
        cardInfoJson = cardInfo.toJson(),
        syncState = SyncState.SYNCED
    )
}
