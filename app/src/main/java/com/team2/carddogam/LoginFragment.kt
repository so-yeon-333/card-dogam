package com.team2.carddogam

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.ClearCredentialException
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.team2.carddogam.databinding.FragmentLoginBinding
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class LoginFragment : Fragment() {

    private var _binding: FragmentLoginBinding? = null
    private val viewModel: LoginViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val binding = FragmentLoginBinding.inflate(inflater, container, false)
        _binding = binding
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupListeners()
        observeState()
    }

    override fun onResume() {
        super.onResume()
        (activity as? AppCompatActivity)?.supportActionBar?.title = getString(R.string.login_title)
    }

    private fun setupListeners() {
        val binding = _binding ?: return

        binding.btnSignIn.setOnClickListener {
            val bind = _binding ?: return@setOnClickListener
            val email = bind.editEmail.text?.toString().orEmpty()
            val password = bind.editPassword.text?.toString().orEmpty()
            viewModel.signIn(email, password)
        }

        binding.btnCreateAccount.setOnClickListener {
            val bind = _binding ?: return@setOnClickListener
            val email = bind.editEmail.text?.toString().orEmpty()
            val password = bind.editPassword.text?.toString().orEmpty()
            viewModel.createAccount(email, password)
        }

        binding.btnGoogle.setOnClickListener {
            val bind = _binding ?: return@setOnClickListener
            bind.btnGoogle.isEnabled = false
            viewLifecycleOwner.lifecycleScope.launch {
                try {
                    val ctx = context ?: return@launch
                    val act = activity ?: return@launch
                    val credentialManager = CredentialManager.create(ctx)
                    val googleIdOption = GetSignInWithGoogleOption.Builder(getString(R.string.default_web_client_id))
                        .build()
                    val request = GetCredentialRequest.Builder()
                        .addCredentialOption(googleIdOption)
                        .build()
                    val result = credentialManager.getCredential(act, request)
                    val credential = result.credential
                    val b = _binding ?: return@launch
                    if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                        val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                        val idToken = googleIdTokenCredential.idToken
                        viewModel.signInWithGoogle(idToken)
                    } else {
                        b.txtError.text = getString(R.string.error_google_invalid_credential)
                        b.txtError.visibility = View.VISIBLE
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: GetCredentialCancellationException) {
                    // User closed dialog -> do nothing
                } catch (e: NoCredentialException) {
                    Log.e(TAG, "No credential available", e)
                    val b = _binding ?: return@launch
                    b.txtError.text = getString(R.string.error_google_no_account)
                    b.txtError.visibility = View.VISIBLE
                } catch (e: GetCredentialException) {
                    Log.e(TAG, "GetCredential failed", e)
                    val b = _binding ?: return@launch
                    b.txtError.text = getString(R.string.error_google_sign_in_failed)
                    b.txtError.visibility = View.VISIBLE
                } catch (e: GoogleIdTokenParsingException) {
                    Log.e(TAG, "Failed to parse Google ID token", e)
                    val b = _binding ?: return@launch
                    b.txtError.text = getString(R.string.error_google_invalid_credential)
                    b.txtError.visibility = View.VISIBLE
                } catch (e: Exception) {
                    Log.e(TAG, "Unexpected Google sign in error", e)
                    val b = _binding ?: return@launch
                    b.txtError.text = getString(R.string.error_google_sign_in_failed)
                    b.txtError.visibility = View.VISIBLE
                } finally {
                    val b = _binding ?: return@launch
                    b.btnGoogle.isEnabled = viewModel.uiState.value !is LoginViewModel.UiState.Loading
                }
            }
        }

        binding.btnContinueAsGuest.setOnClickListener {
            navigateToHome()
        }

        binding.btnSignOut.setOnClickListener {
            viewLifecycleOwner.lifecycleScope.launch {
                try {
                    val ctx = context ?: return@launch
                    val credentialManager = CredentialManager.create(ctx)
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
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    updateUi(state)
                }
            }
        }
    }

    private fun updateUi(state: LoginViewModel.UiState) {
        val binding = _binding ?: return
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
                (activity as? MainActivity)?.showLoginGate()
            }
            else -> {}
        }
    }

    private fun navigateToHome() {
        (activity as? MainActivity)?.showTab(MainContract.TAB_HOME, null)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val TAG = "LoginFragment"
    }
}
