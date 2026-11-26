package com.team2.carddogam.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.firestore
import com.team2.carddogam.widget.FavoriteCardsWidget
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

// Brings Room and Firestore together while the app is open (no background work):
// 1. upload waiting saves/changes and waiting deletes, 2. download cards that are only in Firestore.
object CardSync {
    private const val TAG = "CardSync"
    private const val FIRESTORE_TIMEOUT_MS = 15_000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()

    private val _downloaded = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    // Sent when new cards were downloaded, so an open list can reload.
    val downloaded: SharedFlow<Unit> = _downloaded

    fun requestSync(context: Context) {
        val appContext = context.applicationContext
        scope.launch {
            try {
                syncNow(appContext)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e(TAG, "Card sync failed", e)
            }
        }
    }

    // One sync at a time. Stops early when offline or when Firestore does not answer;
    // the waiting rows stay and are tried again next time.
    private suspend fun syncNow(context: Context) = mutex.withLock {
        if (!isOnline(context)) return@withLock
        // Never signs in here: without a user there is nothing to sync.
        val user = Firebase.auth.currentUser ?: return@withLock
        val dao = CardDatabase.get(context).cardDao()
        val remote = Firebase.firestore
            .collection("users")
            .document(user.uid)
            .collection("cards")

        if (!uploadPending(dao, remote, user.uid)) return@withLock
        val added = downloadMissing(dao, remote, user.uid)
        if (added > 0) {
            _downloaded.tryEmit(Unit)
            FavoriteCardsWidget.refreshAll(context)
        }
    }

    // Returns false when Firestore did not answer in time, so the download is skipped.
    private suspend fun uploadPending(dao: CardDao, remote: CollectionReference, ownerUid: String): Boolean {
        for (card in dao.getPending(ownerUid)) {
            val doc = remote.document(card.id)
            if (card.syncState == SyncState.PENDING_DELETE) {
                withTimeoutOrNull(FIRESTORE_TIMEOUT_MS) { doc.delete().await(); true } ?: return false
                dao.removeDeleted(card.id)
            } else {
                withTimeoutOrNull(FIRESTORE_TIMEOUT_MS) { doc.set(card.toFirestoreMap()).await(); true }
                    ?: return false
                dao.markSynced(card.id, card.updatedAt)
            }
        }
        return true
    }

    // Copies cards that are only in Firestore (e.g. saved before Room, or after reinstalling).
    private suspend fun downloadMissing(dao: CardDao, remote: CollectionReference, ownerUid: String): Int {
        val snapshot = withTimeoutOrNull(FIRESTORE_TIMEOUT_MS) { remote.get(Source.SERVER).await() } ?: return 0
        val localIds = dao.getAllIds(ownerUid).toSet()
        val remoteIds = snapshot.documents.map { it.id }
        val wanted = CardSyncRules.idsToDownload(remoteIds, localIds).toSet()

        val newCards = snapshot.documents
            .filter { it.id in wanted }
            .mapNotNull { doc ->
                val data = doc.data ?: return@mapNotNull null
                cardEntityFromFirestore(doc.id, ownerUid, data)
            }
        if (newCards.isEmpty()) return 0
        return dao.insertIfMissing(newCards).count { it != -1L }
    }

    private fun isOnline(context: Context): Boolean {
        val manager = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val capabilities = manager.getNetworkCapabilities(manager.activeNetwork) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
