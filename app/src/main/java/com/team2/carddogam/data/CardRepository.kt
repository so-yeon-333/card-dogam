package com.team2.carddogam.data

import android.content.Context
import android.net.Uri
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.firestore
import com.team2.carddogam.CardInfo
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

            SavedCard(
                id = id,
                nameEn = nameEn,
                nameKo = nameKo,
                category = category,
                cardKind = cardKind,
                imagePath = imagePath,
                createdAt = createdAt
            )
        }

        return cards.sortedByDescending { it.createdAt }
    }

    companion object {
        private const val TAG = "CardRepository"
    }
}
