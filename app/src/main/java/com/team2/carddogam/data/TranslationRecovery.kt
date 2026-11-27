package com.team2.carddogam.data

import android.content.Context
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.team2.carddogam.TranslationEvents
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File

// Reads one saved photo with Gemini. Returns Gemini's raw JSON, or null when it failed or timed out.
// Provided by the Reading side (Soyeon), so this class does not know about Gemini.
fun interface PendingScanReader {
    suspend fun read(context: Context, imagePath: String, category: String): String?
}

// Tries pending scans again while the app is open and online (AppOnlineTriggers), never in the background.
// When Gemini answers, the JSON is kept in Room and TranslationEvents.done(pendingId) is sent.
object TranslationRecovery {
    private const val TAG = "TranslationRecovery"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()

    // Set once by the Reading side. Until then nothing is retried.
    @Volatile
    var reader: PendingScanReader? = null

    fun requestRun(context: Context) {
        val appContext = context.applicationContext
        scope.launch {
            try {
                runNow(appContext)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e(TAG, "Pending translation retry failed", e)
            }
        }
    }

    // One run at a time, oldest scan first.
    private suspend fun runNow(context: Context) = mutex.withLock {
        val currentReader = reader ?: return@withLock
        if (!NetworkStatus.isOnline(context)) return@withLock
        val user = Firebase.auth.currentUser ?: return@withLock
        val dao = CardDatabase.get(context).pendingScanDao()

        for (scan in dao.getAll(user.uid).filter { PendingScanRules.shouldRetry(it) }) {
            if (!File(scan.imagePath).exists()) {
                Log.e(TAG, "Pending photo is missing: ${scan.imagePath}")
                dao.recordFailure(scan.id, PendingScanStatus.FAILED)
                continue
            }

            val rawJson = try {
                currentReader.read(context, scan.imagePath, scan.category)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e(TAG, "Reading pending scan ${scan.id} failed", e)
                null
            }

            if (rawJson == null) {
                // Lost the connection during the run: not the photo's fault, so don't count it. Try next time.
                if (!NetworkStatus.isOnline(context)) return@withLock
                dao.recordFailure(scan.id, PendingScanRules.statusAfterFailure(scan.attempts))
                continue
            }

            // Only send the event when this run really finished it.
            if (dao.markDone(scan.id, rawJson) > 0) {
                TranslationEvents.done(scan.id)
            }
        }
    }
}
