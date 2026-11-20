package com.team2.carddogam

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.team2.carddogam.databinding.ActivityLoginBinding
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

        binding.btnContinueAsGuest.setOnClickListener {
            navigateToHome()
        }

        binding.btnSignOut.setOnClickListener {
            viewModel.signOut()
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
            binding.txtSignedInUser.text = getString(R.string.signed_in_as_format, currentUser.email ?: "")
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
}
