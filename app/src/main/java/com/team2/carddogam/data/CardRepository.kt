package com.team2.carddogam.data

import android.content.Context
import android.net.Uri
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.AggregateSource
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.firestore
import com.team2.carddogam.CardInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File

class CardRepository(context: Context) {
    private val appContext = context.applicationContext

    private suspend fun cardsCollection(): CollectionReference {
        val auth = Firebase.auth
        val currentUser = auth.currentUser
        val user = currentUser ?: auth.signInAnonymously().await().user
        checkNotNull(user) { "Firebase anonymous sign-in failed." }
        return Firebase.firestore
            .collection("users")
            .document(user.uid)
            .collection("cards")
    }

    suspend fun saveCard(cardInfo: CardInfo, imageUri: Uri, category: String): String {
        val collection = cardsCollection()
        val docRef = collection.document()
        val cardId = docRef.id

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

        val cardMap = mutableMapOf<String, Any?>(
            "gameId" to "pokemon",
            "category" to category,
            "imagePath" to destFile.absolutePath,
            "createdAt" to System.currentTimeMillis()
        ).apply {
            putAll(cardInfo.toFirestoreMap())
        }

        try {
            docRef.set(cardMap).await()
            return cardId
        } catch (e: Exception) {
            if (destFile.exists()) {
                destFile.delete()
            }
            Log.e(TAG, "Failed to save card to Firestore", e)
            throw e
        }
    }

    suspend fun getCards(gameId: String): List<SavedCard> {
        val collection = cardsCollection()
        val querySnapshot = collection
            .whereEqualTo("gameId", gameId)
            .get()
            .await()

        val cards = querySnapshot.documents.mapNotNull { doc ->
            val id = doc.id
            val imagePath = doc.getString("imagePath") ?: return@mapNotNull null
            val category = doc.getString("category") ?: "NoCategory"
            val nameEn = doc.getString("nameEn")
            val nameKo = doc.getString("nameKo")
            val cardKind = doc.getString("cardKind")
            val createdAt = doc.getLong("createdAt") ?: 0L
            val favorite = doc.getBoolean("favorite") ?: false
            val dexNumber = doc.getLong("dexNumber")?.toInt()

            SavedCard(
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

        return cards.sortedByDescending { it.createdAt }
    }

    // Returns null when the card does not exist (e.g. it was deleted).
    suspend fun getCard(cardId: String): SavedCardDetail? {
        val doc = cardsCollection().document(cardId).get().await()
        val data = doc.data ?: return null
        val imagePath = doc.getString("imagePath") ?: return null
        val category = doc.getString("category") ?: "NoCategory"

        return SavedCardDetail(
            id = doc.id,
            cardInfo = data.toCardInfo(),
            imagePath = imagePath,
            category = category
        )
    }

    // Only the CardInfo fields change; gameId, category, imagePath and createdAt stay the same.
    suspend fun updateCard(cardId: String, cardInfo: CardInfo) {
        val changes = cardInfo.toFirestoreMap() + ("updatedAt" to System.currentTimeMillis())
        cardsCollection().document(cardId).update(changes).await()
    }

    // Deletes the Firestore document first. If that fails it throws and the image is kept.
    // A failed image delete is only logged, because the card itself is already gone.
    suspend fun deleteCard(cardId: String, imagePath: String) {
        cardsCollection().document(cardId).delete().await()

        try {
            withContext(Dispatchers.IO) {
                val imageFile = File(imagePath)
                if (imageFile.exists() && !imageFile.delete()) {
                    Log.e(TAG, "Failed to delete image file $imagePath")
                }
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "Failed to delete image file $imagePath", e)
        }
    }

    suspend fun setFavorite(cardId: String, favorite: Boolean) {
        cardsCollection().document(cardId).update("favorite", favorite).await()
    }

    // For the widget: never signs in by itself, so it returns nothing when nobody is signed in.
    suspend fun getFavoriteCards(gameId: String): List<SavedCard> {
        if (Firebase.auth.currentUser == null) {
            return emptyList()
        }
        return getCards(gameId).filter { it.favorite }
    }

    // Counts on the server, so the cards are not downloaded.
    suspend fun getCardCount(gameId: String): Long {
        val snapshot = cardsCollection()
            .whereEqualTo("gameId", gameId)
            .count()
            .get(AggregateSource.SERVER)
            .await()
        return snapshot.count
    }

    companion object {
        private const val TAG = "CardRepository"
    }
}
