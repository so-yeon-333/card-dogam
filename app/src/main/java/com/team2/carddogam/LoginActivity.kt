package com.team2.carddogam

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.ClearCredentialException
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.team2.carddogam.databinding.ActivityLoginBinding
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private val viewModel: LoginViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val fromHome = intent.getBooleanExtra(LoginContract.EXTRA_FROM_HOME, false)
        val currentUser = Firebase.auth.currentUser

        if (!fromHome && currentUser != null && !currentUser.isAnonymous) {
            navigateToHome()
            return
        }

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val initialLeft = binding.main.paddingLeft
        val initialTop = binding.main.paddingTop
        val initialRight = binding.main.paddingRight
        val initialBottom = binding.main.paddingBottom

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(
                initialLeft + systemBars.left,
                initialTop + systemBars.top,
                initialRight + systemBars.right,
                initialBottom + systemBars.bottom
            )
            insets
        }

        setSupportActionBar(binding.toolbar)
        if (fromHome) {
            supportActionBar?.setDisplayHomeAsUpEnabled(true)
            binding.toolbar.setNavigationOnClickListener {
                navigateToHome()
            }
        }

        setupListeners()
        observeState()
    }

    private fun setupListeners() {
        binding.btnSignIn.setOnClickListener {
            val email = binding.editEmail.text?.toString().orEmpty()
            val password = binding.editPassword.text?.toString().orEmpty()
            viewModel.signIn(email, password)
        }

        binding.btnCreateAccount.setOnClickListener {
            val email = binding.editEmail.text?.toString().orEmpty()
            val password = binding.editPassword.text?.toString().orEmpty()
            viewModel.createAccount(email, password)
        }

        binding.btnGoogle.setOnClickListener {
            binding.btnGoogle.isEnabled = false
            lifecycleScope.launch {
                try {
                    val credentialManager = CredentialManager.create(this@LoginActivity)
                    val googleIdOption = GetSignInWithGoogleOption.Builder(getString(R.string.default_web_client_id))
                        .build()
                    val request = GetCredentialRequest.Builder()
                        .addCredentialOption(googleIdOption)
                        .build()
                    val result = credentialManager.getCredential(this@LoginActivity, request)
                    val credential = result.credential
                    if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                        val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                        val idToken = googleIdTokenCredential.idToken
                        viewModel.signInWithGoogle(idToken)
                    } else {
                        binding.txtError.text = getString(R.string.error_google_invalid_credential)
                        binding.txtError.visibility = View.VISIBLE
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: GetCredentialCancellationException) {
                    // User closed dialog -> do nothing
                } catch (e: NoCredentialException) {
                    Log.e(TAG, "No credential available", e)
                    binding.txtError.text = getString(R.string.error_google_no_account)
                    binding.txtError.visibility = View.VISIBLE
                } catch (e: GetCredentialException) {
                    Log.e(TAG, "GetCredential failed", e)
                    binding.txtError.text = getString(R.string.error_google_sign_in_failed)
                    binding.txtError.visibility = View.VISIBLE
                } catch (e: GoogleIdTokenParsingException) {
                    Log.e(TAG, "Failed to parse Google ID token", e)
                    binding.txtError.text = getString(R.string.error_google_invalid_credential)
                    binding.txtError.visibility = View.VISIBLE
                } catch (e: Exception) {
                    Log.e(TAG, "Unexpected Google sign in error", e)
                    binding.txtError.text = getString(R.string.error_google_sign_in_failed)
                    binding.txtError.visibility = View.VISIBLE
                } finally {
                    binding.btnGoogle.isEnabled = viewModel.uiState.value !is LoginViewModel.UiState.Loading
                }
            }
        }

        binding.btnContinueAsGuest.setOnClickListener {
            navigateToHome()
        }

        binding.btnSignOut.setOnClickListener {
            lifecycleScope.launch {
                try {
                    val credentialManager = CredentialManager.create(this@LoginActivity)
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: CancellationException) {
                    throw e
                } catch (e: ClearCredentialException) {
                    Log.e(TAG, "Failed to clear credential state", e)
                }
                viewModel.signOut()
            }
        }

        binding.btnBackToHome.setOnClickListener {
            navigateToHome()
        }
    }

    private fun observeState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    updateUi(state)
                }
            }
        }
    }

    private fun updateUi(state: LoginViewModel.UiState) {
        val currentUser = Firebase.auth.currentUser
        val isAnonymous = currentUser == null || currentUser.isAnonymous
        val isSignedIn = currentUser != null && !currentUser.isAnonymous

        val isLoading = state is LoginViewModel.UiState.Loading

        // Progress & button enabled states
        binding.progressIndicator.visibility = if (isLoading) View.VISIBLE else View.GONE
        binding.editEmail.isEnabled = !isLoading
        binding.editPassword.isEnabled = !isLoading
        binding.btnSignIn.isEnabled = !isLoading
        binding.btnCreateAccount.isEnabled = !isLoading
        binding.btnGoogle.isEnabled = !isLoading
        binding.btnContinueAsGuest.isEnabled = !isLoading
        binding.btnSignOut.isEnabled = !isLoading
        binding.btnBackToHome.isEnabled = !isLoading

        // Error message handling
        if (state is LoginViewModel.UiState.Error) {
            binding.txtError.text = getString(state.messageRes)
            binding.txtError.visibility = View.VISIBLE
        } else {
            binding.txtError.visibility = View.GONE
        }

        // Show/hide guest note, form vs account panel based on auth status and state
        if (isSignedIn) {
            binding.layoutAuthForm.visibility = View.GONE
            binding.txtGuestNote.visibility = View.GONE
            binding.layoutAccountPanel.visibility = View.VISIBLE
            val identifier = currentUser.email ?: currentUser.displayName ?: getString(R.string.signed_in_fallback)
            binding.txtSignedInUser.text = getString(R.string.signed_in_as_format, identifier)
        } else {
            binding.layoutAccountPanel.visibility = View.GONE
            binding.layoutAuthForm.visibility = View.VISIBLE
            binding.txtGuestNote.visibility = if (isAnonymous && currentUser != null) View.VISIBLE else View.GONE
        }

        when (state) {
            is LoginViewModel.UiState.SignedIn -> {
                navigateToHome()
            }
            is LoginViewModel.UiState.SignedOut -> {
                // Restart LoginActivity without EXTRA_FROM_HOME so Back cannot return to Home
                val intent = Intent(this, LoginActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                }
                startActivity(intent)
                finish()
            }
            else -> {}
        }
    }

    private fun navigateToHome() {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }

    companion object {
        private const val TAG = "LoginActivity"
    }
}
