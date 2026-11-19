package com.team2.carddogam

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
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

class ReadingViewModel : ViewModel() {

    sealed interface UiState {
        object Idle : UiState
        object Loading : UiState
        data class Success(val rawResponseText: String, val cardInfo: CardInfo) : UiState
        data class Error(val message: String) : UiState
    }

    private val _uiState = MutableStateFlow<UiState>(UiState.Idle)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    var imageUri: Uri? = null
    var category: String = "NoCategory"
    var hasNavigated: Boolean = false

    private var isReadingStarted: Boolean = false

    fun startReading(context: Context, uri: Uri, cat: String) {
        if (isReadingStarted) return
        isReadingStarted = true
        imageUri = uri
        category = cat

        _uiState.value = UiState.Loading

        viewModelScope.launch {
            try {
                val bitmap = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { inputStream ->
                        BitmapFactory.decodeStream(inputStream)
                    }
                }

                if (bitmap == null) {
                    _uiState.value = UiState.Error("Failed to decode bitmap from URI: $uri")
                    return@launch
                }

                val model = Firebase.ai(backend = GenerativeBackend.googleAI())
                    .generativeModel("gemini-3.5-flash-lite")

                val response = model.generateContent(
                    content {
                        image(bitmap)
                        text(CardPrompt.TEXT)
                    }
                )

                val rawResponseText = response.text
                if (rawResponseText == null) {
                    _uiState.value = UiState.Error("Gemini response text is null")
                    return@launch
                }

                val cardInfo = CardInfoParser.parse(rawResponseText)
                if (cardInfo != null) {
                    _uiState.value = UiState.Success(rawResponseText, cardInfo)
                } else {
                    _uiState.value = UiState.Error("Could not parse CardInfo")
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e(TAG, "Failed to read card with Gemini", e)
                _uiState.value = UiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    companion object {
        private const val TAG = "ReadingViewModel"
    }
}
