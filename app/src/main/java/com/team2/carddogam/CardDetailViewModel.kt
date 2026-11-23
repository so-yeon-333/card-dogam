package com.team2.carddogam

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.team2.carddogam.data.CardRepository
import com.team2.carddogam.data.SavedCardDetail
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class CardDetailViewModel : ViewModel() {

    sealed interface UiState {
        object Loading : UiState
        data class Loaded(val card: SavedCardDetail) : UiState
        object NotFound : UiState
        object Error : UiState
    }

    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    enum class DeleteState { Idle, Deleting, Deleted, Failed }

    private val _deleteState = MutableStateFlow(DeleteState.Idle)
    val deleteState: StateFlow<DeleteState> = _deleteState.asStateFlow()

    private var loadJob: Job? = null

    // Called every time the screen is shown, so an edit made in Review shows up when coming back.
    fun load(context: Context, cardId: String) {
        if (loadJob?.isActive == true) return
        // Don't reload a card that is being (or has been) deleted.
        if (_deleteState.value == DeleteState.Deleting || _deleteState.value == DeleteState.Deleted) return
        // Keep showing the old card while reloading, so the screen does not flicker.
        if (_uiState.value !is UiState.Loaded) {
            _uiState.value = UiState.Loading
        }
        val repository = CardRepository(context.applicationContext)
        loadJob = viewModelScope.launch {
            try {
                val card = repository.getCard(cardId)
                _uiState.value = if (card != null) UiState.Loaded(card) else UiState.NotFound
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e(TAG, "Failed to load card $cardId", e)
                if (_uiState.value !is UiState.Loaded) {
                    _uiState.value = UiState.Error
                }
            }
        }
    }

    fun delete(context: Context) {
        val card = (_uiState.value as? UiState.Loaded)?.card ?: return
        if (_deleteState.value == DeleteState.Deleting) return
        _deleteState.value = DeleteState.Deleting
        val repository = CardRepository(context.applicationContext)
        viewModelScope.launch {
            try {
                repository.deleteCard(card.id, card.imagePath)
                _deleteState.value = DeleteState.Deleted
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e(TAG, "Failed to delete card ${card.id}", e)
                _deleteState.value = DeleteState.Failed
            }
        }
    }

    // Called after the error message was shown, so it is not shown again after rotation.
    fun onDeleteFailedShown() {
        if (_deleteState.value == DeleteState.Failed) {
            _deleteState.value = DeleteState.Idle
        }
    }

    companion object {
        private const val TAG = "CardDetailViewModel"
    }
}
