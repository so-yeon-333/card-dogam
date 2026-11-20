package com.team2.carddogam

import android.util.Log
import android.util.Patterns
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.auth
import com.google.firebase.Firebase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class LoginViewModel : ViewModel() {

    sealed interface UiState {
        object Idle : UiState
        object Loading : UiState
        data class Error(@StringRes val messageRes: Int) : UiState
        object SignedIn : UiState
        object SignedOut : UiState
    }

    private val _uiState = MutableStateFlow<UiState>(UiState.Idle)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    fun signIn(rawEmail: String, rawPass: String) {
        val email = rawEmail.trim()
        val pass = rawPass

        if (email.isEmpty()) {
            _uiState.value = UiState.Error(R.string.error_empty_email)
            return
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            _uiState.value = UiState.Error(R.string.error_invalid_email)
            return
        }
        if (pass.length < 6) {
            _uiState.value = UiState.Error(R.string.error_short_password)
            return
        }

        _uiState.value = UiState.Loading
        viewModelScope.launch {
            try {
                Firebase.auth.signInWithEmailAndPassword(email, pass).await()
                _uiState.value = UiState.SignedIn
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e(TAG, "Failed to sign in", e)
                _uiState.value = UiState.Error(mapExceptionToMessage(e))
            }
        }
    }

    fun createAccount(rawEmail: String, rawPass: String) {
        val email = rawEmail.trim()
        val pass = rawPass

        if (email.isEmpty()) {
            _uiState.value = UiState.Error(R.string.error_empty_email)
            return
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            _uiState.value = UiState.Error(R.string.error_invalid_email)
            return
        }
        if (pass.length < 6) {
            _uiState.value = UiState.Error(R.string.error_short_password)
            return
        }

        _uiState.value = UiState.Loading
        viewModelScope.launch {
            try {
                val currentUser = Firebase.auth.currentUser
                if (currentUser != null && currentUser.isAnonymous) {
                    val credential = EmailAuthProvider.getCredential(email, pass)
                    currentUser.linkWithCredential(credential).await()
                } else {
                    Firebase.auth.createUserWithEmailAndPassword(email, pass).await()
                }
                _uiState.value = UiState.SignedIn
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e(TAG, "Failed to create account / link credential", e)
                _uiState.value = UiState.Error(mapExceptionToMessage(e))
            }
        }
    }

    fun signInWithGoogle(idToken: String) {
        _uiState.value = UiState.Loading
        viewModelScope.launch {
            try {
                val credential = GoogleAuthProvider.getCredential(idToken, null)
                val currentUser = Firebase.auth.currentUser
                if (currentUser != null && currentUser.isAnonymous) {
                    try {
                        currentUser.linkWithCredential(credential).await()
                    } catch (e: FirebaseAuthUserCollisionException) {
                        Firebase.auth.signInWithCredential(e.updatedCredential ?: credential).await()
                    }
                } else {
                    Firebase.auth.signInWithCredential(credential).await()
                }
                _uiState.value = UiState.SignedIn
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e(TAG, "Failed to sign in with Google", e)
                _uiState.value = UiState.Error(mapExceptionToMessage(e))
            }
        }
    }

    fun signOut() {
        _uiState.value = UiState.Loading
        viewModelScope.launch {
            try {
                Firebase.auth.signOut()
                _uiState.value = UiState.SignedOut
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e(TAG, "Failed to sign out", e)
                _uiState.value = UiState.Error(mapExceptionToMessage(e))
            }
        }
    }

    private fun mapExceptionToMessage(e: Exception): Int {
        return when (e) {
            is FirebaseAuthWeakPasswordException -> R.string.error_weak_password
            is FirebaseAuthInvalidCredentialsException -> R.string.error_invalid_credentials
            is FirebaseAuthInvalidUserException -> R.string.error_invalid_user
            is FirebaseAuthUserCollisionException -> R.string.error_user_collision
            is FirebaseNetworkException -> R.string.error_network
            else -> R.string.error_generic
        }
    }

    companion object {
        private const val TAG = "LoginViewModel"
    }
}
