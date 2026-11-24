package com.team2.carddogam

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.team2.carddogam.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            insets
        }
        setSupportActionBar(binding.toolbar)

        binding.btnAddCard.setOnClickListener {
            startActivity(Intent(this, AddCardActivity::class.java))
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

        if (savedInstanceState == null) {
            val tab = intent.getStringExtra(MainContract.EXTRA_TAB) ?: MainContract.TAB_HOME
            val query = intent.getStringExtra(MainContract.EXTRA_QUERY)
            showTab(tab, query)
        } else {
            val itemId = when (supportFragmentManager.findFragmentById(R.id.fragmentContainer)) {
                is CollectionFragment -> R.id.nav_collection
                is PetFragment -> R.id.nav_pet
                else -> R.id.nav_home
            }
            updateChrome(itemId)
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (binding.bottomNav.selectedItemId != R.id.nav_home) {
                    showTab(MainContract.TAB_HOME, null)
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                    isEnabled = true
                }
            }
        })
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val tab = intent.getStringExtra(MainContract.EXTRA_TAB) ?: MainContract.TAB_HOME
        val query = intent.getStringExtra(MainContract.EXTRA_QUERY)
        showTab(tab, query)
    }

    fun showTab(tab: String, query: String?) {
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

        updateChrome(itemId)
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
                startActivity(LoginContract.createIntent(this))
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    companion object {
        private const val TAG = "MainActivity"
    }
}
