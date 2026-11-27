package com.team2.carddogam.data

import android.content.Context
import android.net.Uri
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

// Scans waiting for Gemini, stored in Room. Used by Reading (add), Review (get / remove)
// and TranslationRecovery (tries them again when the app is open and online).
class PendingScanRepository(context: Context) {
    private val appContext = context.applicationContext
    private val dao = CardDatabase.get(appContext).pendingScanDao()

    private suspend fun ownerUid(): String {
        val auth = Firebase.auth
        val user = auth.currentUser ?: auth.signInAnonymously().await().user
        checkNotNull(user) { "Firebase anonymous sign-in failed." }
        return user.uid
    }

    // Saves the photo and returns the new pendingId. TranslationRecovery reads it later.
    suspend fun add(imageUri: Uri, category: String): String {
        val ownerUid = ownerUid()
        val pendingId = UUID.randomUUID().toString()

        val destFile = withContext(Dispatchers.IO) {
            val dir = File(appContext.filesDir, PENDING_DIR).apply {
                if (!exists()) {
                    mkdirs()
                }
            }
            val file = File(dir, "$pendingId.jpg")
            appContext.contentResolver.openInputStream(imageUri)?.use { input ->
                file.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: error("Failed to open input stream for $imageUri")
            file
        }

        try {
            dao.insert(
                PendingScanEntity(
                    id = pendingId,
                    ownerUid = ownerUid,
                    imagePath = destFile.absolutePath,
                    category = category,
                    createdAt = System.currentTimeMillis(),
                    status = PendingScanStatus.PENDING,
                    attempts = 0,
                    rawJson = null
                )
            )
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            destFile.delete()
            Log.e(TAG, "Failed to save pending scan", e)
            throw e
        }
        TranslationRecovery.requestRun(appContext)
        return pendingId
    }

    // Returns null when the scan does not exist (e.g. it was already saved or removed).
    suspend fun get(pendingId: String): PendingScanEntity? {
        return dao.get(ownerUid(), pendingId)
    }

    suspend fun getAll(): List<PendingScanEntity> {
        return dao.getAll(ownerUid())
    }

    // Call after the card was saved from Review, or when the user discards the scan.
    // Deletes the pending photo too (saveCard has already copied it).
    suspend fun remove(pendingId: String) {
        val scan = dao.get(ownerUid(), pendingId) ?: return
        dao.delete(pendingId)
        try {
            withContext(Dispatchers.IO) {
                val file = File(scan.imagePath)
                if (file.exists() && !file.delete()) {
                    Log.e(TAG, "Failed to delete pending image ${scan.imagePath}")
                }
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "Failed to delete pending image ${scan.imagePath}", e)
        }
    }

    companion object {
        private const val TAG = "PendingScanRepository"
        private const val PENDING_DIR = "pending"
    }
}
