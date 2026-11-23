package com.team2.carddogam

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.team2.carddogam.data.CardRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ReviewViewModel : ViewModel() {
    var cardInfo: CardInfo? = null
    val editedKeys = mutableSetOf<String>()

    var savedImagePath: String? = null
    var savedCategory: String? = null

    sealed interface SavedLoadState {
        object Idle : SavedLoadState
        object Loading : SavedLoadState
        object Loaded : SavedLoadState
        object NotFound : SavedLoadState
        object Error : SavedLoadState
    }

    private val _savedLoadState = MutableStateFlow<SavedLoadState>(SavedLoadState.Idle)
    val savedLoadState: StateFlow<SavedLoadState> = _savedLoadState.asStateFlow()

    fun loadSavedCard(context: Context, cardId: String) {
        val currentState = _savedLoadState.value
        if (currentState is SavedLoadState.Loading || currentState is SavedLoadState.Loaded) {
            return
        }
        _savedLoadState.value = SavedLoadState.Loading
        viewModelScope.launch {
            try {
                val repository = CardRepository(context.applicationContext)
                val card = repository.getCard(cardId)
                if (card == null) {
                    _savedLoadState.value = SavedLoadState.NotFound
                } else {
                    cardInfo = card.cardInfo
                    savedImagePath = card.imagePath
                    savedCategory = card.category
                    _savedLoadState.value = SavedLoadState.Loaded
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e(TAG, "Failed to load saved card $cardId", e)
                _savedLoadState.value = SavedLoadState.Error
            }
        }
    }

    fun setDexNumber(dexNumber: Int?) {
        val current = cardInfo ?: return
        cardInfo = current.copy(dexNumber = dexNumber)
    }

    fun applyEdit(key: String, newText: String) {
        val current = cardInfo ?: return
        cardInfo = CardInfoEditor.apply(current, key, newText)
        editedKeys.add(key)
    }

    companion object {
        private const val TAG = "ReviewViewModel"
    }
}
