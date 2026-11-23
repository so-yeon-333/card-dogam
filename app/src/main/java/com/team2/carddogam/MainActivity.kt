package com.team2.carddogam

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.Menu
import android.view.MenuItem
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.team2.carddogam.data.CardRepository
import com.team2.carddogam.databinding.ActivityMainBinding
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        setSupportActionBar(binding.toolbar)


        binding.btnAddCard.setOnClickListener {
            startActivity(Intent(this, AddCardActivity::class.java))
        }
        binding.cardPokemonCollection.setOnClickListener {
            startActivity(GameContract.createIntent(this, "pokemon"))
        }
        binding.editSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH) {
                startActivity(GameContract.createIntent(this, "pokemon", binding.editSearch.text?.toString()?.trim()))
                true
            } else {
                false
            }
        }
    }

    override fun onResume() {
        super.onResume()
        loadCardCount()
    }

    // Shows the real number of saved cards, or the empty message when there are none.
    private fun loadCardCount() {
        lifecycleScope.launch {
            try {
                val count = CardRepository(this@MainActivity).getCardCount("pokemon").toInt()
                binding.collectionPokemonCount.text =
                    resources.getQuantityString(R.plurals.card_count, count, count)
                binding.collectionPokemonCount.visibility = if (count > 0) View.VISIBLE else View.GONE
                binding.txtEmptyCollection.visibility = if (count > 0) View.GONE else View.VISIBLE
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e(TAG, "Failed to load card count", e)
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
