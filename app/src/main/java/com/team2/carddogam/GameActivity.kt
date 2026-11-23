package com.team2.carddogam

import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.team2.carddogam.data.CardRepository
import com.team2.carddogam.data.SavedCard
import com.team2.carddogam.databinding.ActivityGameBinding
import com.team2.carddogam.widget.FavoriteCardsWidget
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class GameActivity : AppCompatActivity() {

    private lateinit var binding: ActivityGameBinding
    private lateinit var repository: CardRepository
    private lateinit var cardAdapter: CardAdapter

    private var gameId: String = "pokemon"
    private var allCards: List<SavedCard> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGameBinding.inflate(layoutInflater)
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

        gameId = intent.getStringExtra(GameContract.EXTRA_GAME_ID) ?: "pokemon"
        repository = CardRepository(this)

        setupToolbar()
        setupRecyclerView()
        setupCategoryChips()

        if (savedInstanceState == null) {
            intent.getStringExtra(GameContract.EXTRA_QUERY)?.let { query ->
                binding.editGameSearch.setText(query)
            }
        }
        binding.editGameSearch.doAfterTextChanged {
            filterCards()
        }
    }

    override fun onResume() {
        super.onResume()
        loadCards()
    }

    private fun setupToolbar() {
        binding.toolbar.setNavigationOnClickListener {
            finish()
        }
    }

    private fun setupRecyclerView() {
        cardAdapter = CardAdapter(
            onCardClick = { card ->
                startActivity(CardDetailContract.createIntent(this, card.id))
            },
            onCardLongClick = { card ->
                toggleFavorite(card)
            }
        )
        binding.rvCards.layoutManager = GridLayoutManager(this, 3)
        binding.rvCards.adapter = cardAdapter
    }

    private fun setupCategoryChips() {
        binding.chipGroupCategory.setOnCheckedStateChangeListener { _, _ ->
            filterCards()
        }
    }

    private fun loadCards() {
        binding.progressBar.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                allCards = repository.getCards(gameId)
                filterCards()
                Log.d(TAG, "Loaded ${allCards.size} cards from repository")
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e(TAG, "Failed to load cards", e)
            } finally {
                binding.progressBar.visibility = View.GONE
            }
        }
    }

    private fun filterCards() {
        val filtered = when (binding.chipGroupCategory.checkedChipId) {
            R.id.chipFavorites -> allCards.filter { it.favorite }
            R.id.chipPokemon -> allCards.filter { it.category == "Pokemon" || it.cardKind == "Pokemon" }
            R.id.chipTrainer -> allCards.filter { it.category == "Trainer" }
            R.id.chipNoCategory -> allCards.filter {
                it.category == "NoCategory" || it.category == "Uncategorized" || it.category.isBlank()
            }
            else -> allCards
        }

        val query = binding.editGameSearch.text?.toString().orEmpty()
        val shown = filtered.filter { CardSearch.matches(it, query) }

        cardAdapter.submitList(shown)
        binding.tvCardCount.text = resources.getQuantityString(
            R.plurals.card_count,
            shown.size,
            shown.size
        )
        binding.tvEmpty.visibility = if (shown.isEmpty()) View.VISIBLE else View.GONE
        binding.tvCardHint.visibility = if (shown.isEmpty()) View.GONE else View.VISIBLE
        binding.tvEmpty.text = getString(
            when {
                allCards.isEmpty() -> R.string.empty_card_list
                binding.chipGroupCategory.checkedChipId == R.id.chipFavorites && query.isBlank() -> R.string.favorites_empty
                else -> R.string.search_no_results
            }
        )
    }

    private fun toggleFavorite(card: SavedCard) {
        val newFavorite = !card.favorite
        lifecycleScope.launch {
            try {
                repository.setFavorite(card.id, newFavorite)
                allCards = allCards.map { if (it.id == card.id) it.copy(favorite = newFavorite) else it }
                filterCards()
                FavoriteCardsWidget.refreshAll(this@GameActivity)
                val message = if (newFavorite) R.string.favorite_added else R.string.favorite_removed
                Toast.makeText(this@GameActivity, message, Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e(TAG, "Failed to change favourite", e)
                Toast.makeText(this@GameActivity, R.string.favorite_failed, Toast.LENGTH_SHORT).show()
            }
        }
    }

    companion object {
        private const val TAG = "GameActivity"
    }
}
