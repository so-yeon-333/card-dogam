package com.team2.carddogam

import android.graphics.BitmapFactory
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import com.team2.carddogam.data.PendingScanReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

object GeminiPendingReader : PendingScanReader {
    private const val TAG = "GeminiPendingReader"
    private const val GEMINI_TIMEOUT_MS = 20_000L

    override suspend fun read(context: android.content.Context, imagePath: String, category: String): String? {
        val bitmap = withContext(Dispatchers.IO) {
            BitmapFactory.decodeFile(imagePath)
        }
        if (bitmap == null) {
            Log.e(TAG, "Failed to decode bitmap from path: $imagePath")
            return null
        }

        val model = Firebase.ai(backend = GenerativeBackend.googleAI())
            .generativeModel("gemini-3.5-flash-lite")

        val response = withTimeoutOrNull(GEMINI_TIMEOUT_MS) {
            model.generateContent(
                content {
                    image(bitmap)
                    text(CardPrompt.TEXT)
                }
            )
        }

        val rawText = response?.text ?: return null
        if (CardInfoParser.parse(rawText) == null) {
            Log.w(TAG, "Parsed CardInfo is null for pending scan text")
            return null
        }

        return rawText
    }
}
