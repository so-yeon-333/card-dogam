package com.team2.carddogam

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import com.team2.carddogam.data.AppOnlineTriggers
import com.team2.carddogam.data.PendingScanRepository
import com.team2.carddogam.data.PendingScanStatus
import com.team2.carddogam.databinding.ActivityMainBinding
import com.team2.carddogam.pet.PetCore
import com.team2.carddogam.pet.ShakeSensorManager
import com.team2.carddogam.pet.StepSensorManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.io.File

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private var stepSensorManager: StepSensorManager? = null
    private var shakeSensorManager: ShakeSensorManager? = null
    private var navigationBarInset = 0

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            Log.d(TAG, "POST_NOTIFICATIONS permission granted")
        } else {
            Log.w(TAG, "POST_NOTIFICATIONS permission denied by user")
        }
    }

    private fun updateBottomPadding() {
        binding.main.updatePadding(bottom = if (binding.bottomNav.visibility == View.VISIBLE) 0 else navigationBarInset)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            navigationBarInset = systemBars.bottom
            updateBottomPadding()
            insets
        }
        setSupportActionBar(binding.toolbar)
        PetCore.init(applicationContext)
        stepSensorManager = StepSensorManager(this) { steps -> PetCore.onStepsAdded(steps) }
        shakeSensorManager = ShakeSensorManager(this) { PetCore.onShake() }

        binding.btnAddCard.setOnClickListener {
            checkAndRequestNotificationPermission()
            openScreen(AddCardFragment.newInstance(null))
        }

        lifecycleScope.launch {
            TranslationEvents.completed.collect { pendingId ->
                if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                    handleTranslationCompleted(pendingId)
                }
            }
        }

        binding.bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> {
                    showTab(MainContract.TAB_HOME, null)
                    true
                }
                R.id.nav_collection -> {
                    showTab(MainContract.TAB_COLLECTION, null)
                    true
                }
                R.id.nav_pet -> {
                    showTab(MainContract.TAB_PET, null)
                    true
                }
                else -> false
            }
        }

        supportFragmentManager.addOnBackStackChangedListener {
            refreshChrome()
        }

        if (savedInstanceState == null) {
            handleEntryIntent(intent)
        } else {
            refreshChrome()
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (supportFragmentManager.backStackEntryCount > 0) {
                    supportFragmentManager.popBackStack()
                } else if (binding.bottomNav.selectedItemId != R.id.nav_home) {
                    showTab(MainContract.TAB_HOME, null)
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                    isEnabled = true
                }
            }
        })
    }

    // Sync waiting card changes when the app opens and when the internet comes back while it is open.
    override fun onStart() {
        super.onStart()
        AppOnlineTriggers.start(this)
    }

    override fun onStop() {
        super.onStop()
        AppOnlineTriggers.stop(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleEntryIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        stepSensorManager?.startListening()
        shakeSensorManager?.startListening()
    }

    override fun onPause() {
        stepSensorManager?.stopListening()
        shakeSensorManager?.stopListening()
        super.onPause()
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }

    fun openScreen(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .addToBackStack(null)
            .commit()
    }

    fun replaceScreen(fragment: Fragment) {
        supportFragmentManager.popBackStack()
        openScreen(fragment)
    }

    fun showLoginGate() {
        supportFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, LoginFragment())
            .commit()
        binding.bottomNav.visibility = View.GONE
        binding.btnAddCard.visibility = View.GONE
        supportActionBar?.setDisplayHomeAsUpEnabled(false)
        supportActionBar?.title = getString(R.string.login_title)
        updateBottomPadding()
    }

    fun refreshChrome() {
        if (supportFragmentManager.backStackEntryCount > 0) {
            binding.bottomNav.visibility = View.GONE
            binding.btnAddCard.visibility = View.GONE
            supportActionBar?.setDisplayHomeAsUpEnabled(true)
        } else {
            val currentFrag = supportFragmentManager.findFragmentById(R.id.fragmentContainer)
            if (currentFrag is LoginFragment) {
                binding.bottomNav.visibility = View.GONE
                binding.btnAddCard.visibility = View.GONE
                supportActionBar?.setDisplayHomeAsUpEnabled(false)
                supportActionBar?.title = getString(R.string.login_title)
            } else {
                binding.bottomNav.visibility = View.VISIBLE
                supportActionBar?.setDisplayHomeAsUpEnabled(false)
                val itemId = when (currentFrag) {
                    is CollectionFragment -> R.id.nav_collection
                    is PetFragment -> R.id.nav_pet
                    else -> R.id.nav_home
                }
                updateChrome(itemId)
            }
        }
        updateBottomPadding()
    }

    fun showTab(tab: String, query: String?) {
        supportFragmentManager.popBackStackImmediate(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)

        val (fragment, itemId) = when (tab) {
            MainContract.TAB_COLLECTION -> Pair(CollectionFragment.newInstance(query), R.id.nav_collection)
            MainContract.TAB_PET -> Pair(PetFragment(), R.id.nav_pet)
            else -> Pair(HomeFragment(), R.id.nav_home)
        }

        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()

        if (binding.bottomNav.selectedItemId != itemId) {
            binding.bottomNav.menu.findItem(itemId)?.isChecked = true
        }

        binding.bottomNav.visibility = View.VISIBLE
        supportActionBar?.setDisplayHomeAsUpEnabled(false)
        updateChrome(itemId)
        updateBottomPadding()
    }

    fun handleEntryIntent(intent: Intent) {
        val action = intent.action
        val type = intent.type
        val screen = intent.getStringExtra(MainContract.EXTRA_SCREEN)

        if (action == Intent.ACTION_SEND && type?.startsWith("image/") == true) {
            val sharedUri = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(Intent.EXTRA_STREAM)
            }
            if (sharedUri != null) {
                showTab(MainContract.TAB_HOME, null)
                openScreen(AddCardFragment.newInstance(sharedUri))
            } else {
                Log.e(TAG, "Shared image URI is null")
                Toast.makeText(this, R.string.scanner_result_missing, Toast.LENGTH_SHORT).show()
                showTab(MainContract.TAB_HOME, null)
            }
            return
        }

        if (screen == MainContract.SCREEN_PENDING_REVIEW) {
            val pendingId = intent.getStringExtra(MainContract.EXTRA_PENDING_ID)
            showTab(MainContract.TAB_HOME, null)
            if (!pendingId.isNullOrBlank()) openPendingReview(pendingId)
            return
        }

        if (screen == MainContract.SCREEN_ADD_CARD) {
            showTab(MainContract.TAB_HOME, null)
            openScreen(AddCardFragment.newInstance(null))
            return
        }

        if (screen == MainContract.SCREEN_CARD_DETAIL) {
            val cardId = intent.getStringExtra(CardDetailContract.EXTRA_CARD_ID)
            if (!cardId.isNullOrBlank()) {
                showTab(MainContract.TAB_HOME, null)
                openScreen(CardDetailFragment.newInstance(cardId))
                return
            }
        }

        if (action == Intent.ACTION_MAIN) {
            val currentUser = Firebase.auth.currentUser
            if (!(currentUser != null && !currentUser.isAnonymous)) {
                showLoginGate()
                return
            }
        }

        val tab = intent.getStringExtra(MainContract.EXTRA_TAB) ?: MainContract.TAB_HOME
        val query = intent.getStringExtra(MainContract.EXTRA_QUERY)
        showTab(tab, query)
    }

    private fun openPendingReview(pendingId: String) {
        lifecycleScope.launch {
            val scan = try {
                PendingScanRepository(this@MainActivity).get(pendingId)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e(TAG, "Failed to get pending scan $pendingId", e)
                null
            }
            val rawJson = scan?.rawJson
            if (scan == null || scan.status != PendingScanStatus.DONE || rawJson == null) {
                Toast.makeText(this@MainActivity, R.string.pending_scan_not_ready, Toast.LENGTH_SHORT).show()
                return@launch
            }
            openScreen(
                ReviewFragment.newInstance(
                    Uri.fromFile(File(scan.imagePath)),
                    scan.category,
                    rawJson,
                    pendingId
                )
            )
        }
    }

    private fun handleTranslationCompleted(pendingId: String) {
        lifecycleScope.launch {
            try {
                val initialUserId = Firebase.auth.currentUser?.uid ?: return@launch
                val repository = PendingScanRepository(applicationContext)
                val scan = repository.get(pendingId) ?: return@launch
                if (scan.status != PendingScanStatus.DONE || scan.ownerUid != initialUserId) {
                    return@launch
                }

                // Recheck current Firebase UID immediately before dispatch
                val currentUserId = Firebase.auth.currentUser?.uid ?: return@launch
                if (currentUserId != initialUserId) {
                    return@launch
                }

                val intent = MainContract.createIntent(this@MainActivity).apply {
                    action = Intent.ACTION_VIEW
                    data = NotificationHelper.createPendingReviewUri(currentUserId, pendingId)
                    putExtra(MainContract.EXTRA_SCREEN, MainContract.SCREEN_PENDING_REVIEW)
                    putExtra(MainContract.EXTRA_PENDING_ID, pendingId)
                }
                val pendingIntent = PendingIntent.getActivity(
                    this@MainActivity,
                    pendingId.hashCode(),
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                NotificationHelper(applicationContext).showTranslationCompletedNotification(
                    currentUserId,
                    pendingId,
                    pendingIntent
                )
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e(TAG, "Failed to handle translation completed event for $pendingId", e)
            }
        }
    }

    private fun checkAndRequestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val permissionGranted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

            if (permissionGranted) {
                return
            }

            val prefs = getSharedPreferences("card_dogam_notifications", Context.MODE_PRIVATE)
            val requestedBefore = prefs.getBoolean("key_permission_requested", false)
            if (!requestedBefore) {
                prefs.edit { putBoolean("key_permission_requested", true) }
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun updateChrome(itemId: Int) {
        when (itemId) {
            R.id.nav_collection -> {
                supportActionBar?.title = getString(R.string.collection_pokemon_title)
                binding.btnAddCard.visibility = View.VISIBLE
            }
            R.id.nav_pet -> {
                supportActionBar?.title = getString(R.string.nav_pet)
                binding.btnAddCard.visibility = View.GONE
            }
            else -> {
                supportActionBar?.title = getString(R.string.home_title)
                binding.btnAddCard.visibility = View.VISIBLE
            }
        }
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_account -> {
                val currentFrag = supportFragmentManager.findFragmentById(R.id.fragmentContainer)
                if (currentFrag is LoginFragment) {
                    true
                } else {
                    openScreen(LoginFragment())
                    true
                }
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    companion object {
        private const val TAG = "MainActivity"
    }
}
