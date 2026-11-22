package com.team2.carddogam

import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.team2.carddogam.data.CardRepository
import com.team2.carddogam.data.SavedCard
import com.team2.carddogam.databinding.ActivityGameBinding
import com.team2.carddogam.widget.FavoriteCardsWidget
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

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

        binding.btnAddDummyCard.setOnClickListener {
            addDummyCard()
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
                startActivity(ReviewContract.createIntentForSaved(this, card.id))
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
            R.id.chipPokemon -> allCards.filter { it.category == "Pokemon" || it.cardKind == "Pokemon" }
            R.id.chipTrainer -> allCards.filter { it.category == "Trainer" }
            R.id.chipNoCategory -> allCards.filter {
                it.category == "NoCategory" || it.category == "Uncategorized" || it.category.isBlank()
            }
            else -> allCards
        }

        cardAdapter.submitList(filtered)
        binding.tvCardCount.text = resources.getQuantityString(
            R.plurals.card_count,
            filtered.size,
            filtered.size
        )
        binding.tvEmpty.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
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

    private fun addDummyCard() {
        binding.progressBar.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                val imageUri = withContext(Dispatchers.IO) {
                    createDummyImageUri()
                }
                val dummyCardInfo = createDummyCardInfo()

                val cardId = repository.saveCard(
                    cardInfo = dummyCardInfo,
                    imageUri = imageUri,
                    category = "Pokemon"
                )
                Log.d(TAG, "Saved dummy card with ID: $cardId")
                loadCards()
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e(TAG, "Error saving dummy card", e)
                binding.progressBar.visibility = View.GONE
            }
        }
    }

    private fun createDummyImageUri(): Uri {
        val bitmap = Bitmap.createBitmap(300, 400, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.YELLOW)
        }
        val file = File(cacheDir, "dummy_pikachu_${System.currentTimeMillis()}.jpg")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
        }
        return Uri.fromFile(file)
    }

    private fun createDummyCardInfo(): CardInfo {
        return CardInfo(
            cardKind = "Pokemon",
            aceSpec = false,
            nameKo = "피카츄 ex",
            nameEn = "Pikachu ex",
            notes = "Dummy test card",
            stage = "Basic",
            hp = 200,
            pokemonType = "Lightning",
            weaknessType = "Fighting",
            weaknessValue = "×2",
            resistanceType = null,
            resistanceValue = null,
            retreat = 1,
            prize = 2,
            special = listOf("Pokémon ex"),
            rules = listOf(
                RuleBox(
                    label = "Pokémon ex rule",
                    effectEn = "When your Pokémon ex is Knocked Out, your opponent takes 2 Prize cards."
                )
            ),
            abilities = emptyList(),
            attacks = listOf(
                Attack(
                    cost = listOf("Lightning", "Colorless"),
                    nameKo = "백만볼트",
                    nameEn = "Thunderbolt",
                    damage = "120",
                    effectEn = "Discard all Energy from this Pokémon."
                )
            ),
            effectEn = null,
            energyType = null
        )
    }

    companion object {
        private const val TAG = "GameActivity"
    }
}
