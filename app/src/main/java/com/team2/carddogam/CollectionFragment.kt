package com.team2.carddogam

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.GridLayoutManager
import com.team2.carddogam.data.CardRepository
import com.team2.carddogam.data.CardSync
import com.team2.carddogam.data.SavedCard
import com.team2.carddogam.databinding.FragmentCollectionBinding
import com.team2.carddogam.widget.FavoriteCardsWidget
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class CollectionFragment : Fragment() {

    private var _binding: FragmentCollectionBinding? = null

    private lateinit var cardRepository: CardRepository
    private lateinit var cardAdapter: CardAdapter

    private var gameId: String = "pokemon"
    private var allCards: List<SavedCard> = emptyList()
    private var initialQuery: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        initialQuery = arguments?.getString(ARG_QUERY)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val binding = FragmentCollectionBinding.inflate(inflater, container, false)
        _binding = binding
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = _binding ?: return
        cardRepository = CardRepository(requireContext())

        setupRecyclerView()
        setupCategoryChips()

        if (savedInstanceState == null) {
            initialQuery?.let { query ->
                binding.editGameSearch.setText(query)
            }
        }

        binding.editGameSearch.doAfterTextChanged {
            filterCards()
        }

        // Reload when the sync downloaded cards (e.g. cards saved before Room, on first open).
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                CardSync.downloaded.collect { loadCards() }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        loadCards()
    }

    private fun setupRecyclerView() {
        val binding = _binding ?: return
        cardAdapter = CardAdapter(
            onCardClick = { card ->
                (activity as? MainActivity)?.openScreen(CardDetailFragment.newInstance(card.id))
            },
            onCardLongClick = { card ->
                toggleFavorite(card)
            }
        )
        binding.rvCards.layoutManager = GridLayoutManager(requireContext(), resources.getInteger(R.integer.card_grid_columns))
        binding.rvCards.adapter = cardAdapter
    }

    private fun setupCategoryChips() {
        val binding = _binding ?: return
        binding.chipGroupCategory.setOnCheckedStateChangeListener { _, _ ->
            filterCards()
        }
    }

    private fun loadCards() {
        val binding = _binding ?: return
        binding.progressBar.visibility = View.VISIBLE
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                allCards = cardRepository.getCards(gameId)
                filterCards()
                Log.d(TAG, "Loaded ${allCards.size} cards from repository")
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e(TAG, "Failed to load cards", e)
            } finally {
                _binding?.progressBar?.visibility = View.GONE
            }
        }
    }

    private fun filterCards() {
        val binding = _binding ?: return
        val filtered = when (binding.chipGroupCategory.checkedChipId) {
            R.id.chipFavorites -> allCards.filter { it.favorite }
            R.id.chipPokemon -> allCards.filter { it.category == "Pokemon" || it.cardKind == "Pokemon" }
            R.id.chipTrainer -> allCards.filter { it.category == "Trainer" || it.cardKind in TRAINER_KINDS }
            R.id.chipEnergy -> allCards.filter { it.category == "Energy" || it.cardKind == "Basic Energy" || it.cardKind == "Special Energy" }
            else -> allCards
        }

        val query = binding.editGameSearch.text?.toString().orEmpty()
        val shown = filtered.filter { CardSearch.matches(it, query) }

        cardAdapter.submitList(shown)
        val ctx = context ?: return
        binding.tvCardCount.text = ctx.resources.getQuantityString(
            R.plurals.card_count,
            shown.size,
            shown.size
        )
        binding.tvEmpty.visibility = if (shown.isEmpty()) View.VISIBLE else View.GONE
        binding.tvCardHint.visibility = if (shown.isEmpty()) View.GONE else View.VISIBLE
        binding.tvEmpty.text = ctx.getString(
            when {
                allCards.isEmpty() -> R.string.empty_card_list
                binding.chipGroupCategory.checkedChipId == R.id.chipFavorites && query.isBlank() -> R.string.favorites_empty
                else -> R.string.search_no_results
            }
        )
    }

    private fun toggleFavorite(card: SavedCard) {
        val newFavorite = !card.favorite
        viewLifecycleOwner.lifecycleScope.launch {
            val ctx = context ?: return@launch
            try {
                cardRepository.setFavorite(card.id, newFavorite)
                allCards = allCards.map { if (it.id == card.id) it.copy(favorite = newFavorite) else it }
                filterCards()
                FavoriteCardsWidget.refreshAll(ctx)
                val message = if (newFavorite) R.string.favorite_added else R.string.favorite_removed
                Toast.makeText(ctx, message, Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e(TAG, "Failed to change favourite", e)
                Toast.makeText(ctx, R.string.favorite_failed, Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val TAG = "CollectionFragment"
        private const val ARG_QUERY = "arg_query"
        private val TRAINER_KINDS = setOf("Item", "Supporter", "Stadium", "Pokemon Tool")

        fun newInstance(query: String?): CollectionFragment {
            return CollectionFragment().apply {
                arguments = Bundle().apply {
                    putString(ARG_QUERY, query)
                }
            }
        }
    }
}
