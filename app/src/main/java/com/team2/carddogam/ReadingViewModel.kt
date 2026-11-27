package com.team2.carddogam

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.team2.carddogam.data.NetworkStatus
import com.team2.carddogam.data.PendingScanRepository
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

class ReadingViewModel : ViewModel() {

    sealed interface UiState {
        object Idle : UiState
        object Loading : UiState
        data class Success(val rawResponseText: String, val cardInfo: CardInfo) : UiState
        data class OcrFallback(val blocks: List<OcrBlock>, val savedForLater: Boolean = false) : UiState
        data class Error(val message: String, val savedForLater: Boolean = false) : UiState
    }

    private val _uiState = MutableStateFlow<UiState>(UiState.Idle)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    var imageUri: Uri? = null
    var category: String = "NoCategory"
    var hasNavigated: Boolean = false

    private var isReadingStarted: Boolean = false
    private var pendingId: String? = null

    fun startReading(context: Context, uri: Uri, cat: String) {
        if (isReadingStarted) return
        isReadingStarted = true
        imageUri = uri
        category = cat

        _uiState.value = UiState.Loading

        // Prepare ML Kit translator in parallel
        viewModelScope.launch {
            OcrFallback.prepareTranslator()
        }

        viewModelScope.launch {
            val bitmap = try {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { inputStream ->
                        BitmapFactory.decodeStream(inputStream)
                    }
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e(TAG, "Failed to decode bitmap", e)
                _uiState.value = UiState.Error(e.message ?: "Failed to decode bitmap")
                return@launch
            }

            if (bitmap == null) {
                val errorMsg = "Failed to decode bitmap from URI: $uri"
                Log.e(TAG, errorMsg)
                _uiState.value = UiState.Error(errorMsg)
                return@launch
            }

            var failureReason: String? = null

            try {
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

                if (response == null) {
                    failureReason = "timeout"
                } else {
                    val rawResponseText = response.text
                    if (rawResponseText == null) {
                        failureReason = "response_text_null"
                    } else {
                        Log.d("Reading", rawResponseText)
                        val cardInfo = CardInfoParser.parse(rawResponseText)
                        if (cardInfo != null) {
                            Log.d("Reading", "Parsed: $cardInfo")
                            pendingId?.let { id ->
                                try {
                                    PendingScanRepository(context).remove(id)
                                    pendingId = null
                                } catch (e: Exception) {
                                    if (e is CancellationException) throw e
                                    Log.e(TAG, "Failed to remove pending scan", e)
                                }
                            }
                            _uiState.value = UiState.Success(rawResponseText, cardInfo)
                        } else {
                            failureReason = "parse_null"
                        }
                    }
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e(TAG, "Failed to read card with Gemini", e)
                failureReason = "exception"
            }

            if (failureReason != null) {
                if (pendingId == null && !NetworkStatus.isOnline(context)) {
                    try {
                        pendingId = PendingScanRepository(context).add(uri, cat)
                        Log.d(TAG, "Saved pending scan: $pendingId")
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        Log.e(TAG, "Failed to save pending scan", e)
                    }
                }
                runOcrFallback(bitmap, failureReason, savedForLater = pendingId != null)
            }
        }
    }

    private suspend fun runOcrFallback(bitmap: Bitmap, reason: String, savedForLater: Boolean) {
        Log.w(TAG, "Gemini failed ($reason), using ML Kit OCR")
        val blocksKo = OcrFallback.readKoreanBlocks(bitmap)
        if (blocksKo.isEmpty()) {
            val errorMsg = "OCR found no text"
            Log.e(TAG, errorMsg)
            _uiState.value = UiState.Error(errorMsg, savedForLater)
        } else {
            Log.d("Reading", "OCR: $blocksKo")
            val blocks = OcrFallback.translateBlocks(blocksKo)
            Log.d("Reading", "OCR translated: $blocks")
            _uiState.value = UiState.OcrFallback(blocks, savedForLater)
        }
    }

    fun retry(context: Context) {
        val uri = imageUri ?: return
        isReadingStarted = false
        hasNavigated = false
        startReading(context, uri, category)
    }

    companion object {
        private const val TAG = "ReadingViewModel"
        private const val GEMINI_TIMEOUT_MS = 20_000L
    }
}
