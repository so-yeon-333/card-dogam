package com.team2.carddogam.data

import android.content.Context
import android.net.Uri
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.team2.carddogam.CardInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

// Room is the main card store, so every call works offline.
// Each change is marked as waiting, and CardSync uploads it to Firestore when the phone is online.
class CardRepository(context: Context) {
    private val appContext = context.applicationContext
    private val dao = CardDatabase.get(appContext).cardDao()

    // The signed-in user's id. Works offline when someone is already signed in (the normal case after login).
    private suspend fun ownerUid(): String {
        val auth = Firebase.auth
        val user = auth.currentUser ?: auth.signInAnonymously().await().user
        checkNotNull(user) { "Firebase anonymous sign-in failed." }
        return user.uid
    }

    suspend fun saveCard(cardInfo: CardInfo, imageUri: Uri, category: String): String {
        val ownerUid = ownerUid()
        // Made on the phone, so saving does not need Firestore.
        val cardId = UUID.randomUUID().toString()

        val destFile = withContext(Dispatchers.IO) {
            val cardsDir = File(appContext.filesDir, "cards").apply {
                if (!exists()) {
                    mkdirs()
                }
            }
            val file = File(cardsDir, "$cardId.jpg")
            appContext.contentResolver.openInputStream(imageUri)?.use { input ->
                file.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: error("Failed to open input stream for $imageUri")
            file
        }

        val now = System.currentTimeMillis()
        val entity = CardEntity(
            id = cardId,
            ownerUid = ownerUid,
            gameId = "pokemon",
            category = category,
            imagePath = destFile.absolutePath,
            createdAt = now,
            updatedAt = now,
            favorite = false,
            nameEn = null,
            nameKo = null,
            cardKind = null,
            dexNumber = null,
            cardInfoJson = "",
            syncState = SyncState.PENDING_UPSERT
        ).withCardInfo(cardInfo)

        try {
            dao.insert(entity)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            if (destFile.exists()) {
                destFile.delete()
            }
            Log.e(TAG, "Failed to save card to Room", e)
            throw e
        }
        CardSync.requestSync(appContext)
        return cardId
    }

    suspend fun getCards(gameId: String): List<SavedCard> {
        return dao.getCards(ownerUid(), gameId).map { it.toSavedCard() }
    }

    // Returns null when the card does not exist (e.g. it was deleted).
    suspend fun getCard(cardId: String): SavedCardDetail? {
        return dao.getCard(ownerUid(), cardId)?.toSavedCardDetail()
    }

    // Only the CardInfo fields change; gameId, category, imagePath and createdAt stay the same.
    suspend fun updateCard(cardId: String, cardInfo: CardInfo) {
        val card = dao.getCard(ownerUid(), cardId) ?: error("Card $cardId not found")
        dao.insert(
            card.withCardInfo(cardInfo).copy(
                updatedAt = System.currentTimeMillis(),
                syncState = SyncState.PENDING_UPSERT
            )
        )
        CardSync.requestSync(appContext)
    }

    // Hides the card at once and deletes the image and voice note. The hidden row stays until Firestore has
    // deleted the card too (CardSync), so it can never come back from a download.
    suspend fun deleteCard(cardId: String, imagePath: String) {
        val card = dao.getCard(ownerUid(), cardId) ?: return
        dao.insert(
            card.copy(
                updatedAt = System.currentTimeMillis(),
                syncState = SyncState.PENDING_DELETE
            )
        )
        CardSync.requestSync(appContext)

        try {
            withContext(Dispatchers.IO) {
                val imageFile = File(imagePath)
                if (imageFile.exists() && !imageFile.delete()) {
                    Log.e(TAG, "Failed to delete image file $imagePath")
                }
                val voiceFile = VoiceNoteFiles.noteFile(appContext.filesDir, cardId)
                if (voiceFile.exists() && !voiceFile.delete()) {
                    Log.e(TAG, "Failed to delete voice note $voiceFile")
                }
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "Failed to delete image file $imagePath", e)
        }
    }

    suspend fun setFavorite(cardId: String, favorite: Boolean) {
        val card = dao.getCard(ownerUid(), cardId) ?: error("Card $cardId not found")
        dao.insert(
            card.copy(
                favorite = favorite,
                updatedAt = System.currentTimeMillis(),
                syncState = SyncState.PENDING_UPSERT
            )
        )
        CardSync.requestSync(appContext)
    }

    // For the widget: never signs in by itself, so it returns nothing when nobody is signed in.
    suspend fun getFavoriteCards(gameId: String): List<SavedCard> {
        val user = Firebase.auth.currentUser ?: return emptyList()
        return dao.getCards(user.uid, gameId)
            .filter { it.favorite }
            .map { it.toSavedCard() }
    }

    suspend fun getCardCount(gameId: String): Long {
        return dao.countCards(ownerUid(), gameId).toLong()
    }

    companion object {
        private const val TAG = "CardRepository"
    }
}
