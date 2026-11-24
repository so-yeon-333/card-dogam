package com.team2.carddogam

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.team2.carddogam.data.CardRepository
import com.team2.carddogam.databinding.FragmentHomeBinding
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null

    private lateinit var cardRepository: CardRepository

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val binding = FragmentHomeBinding.inflate(inflater, container, false)
        _binding = binding
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = _binding ?: return
        cardRepository = CardRepository(requireContext())

        binding.cardPokemonCollection.setOnClickListener {
            (activity as? MainActivity)?.showTab(MainContract.TAB_COLLECTION, null)
        }

        binding.editSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                val query = binding.editSearch.text?.toString()?.trim()
                (activity as? MainActivity)?.showTab(MainContract.TAB_COLLECTION, query)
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

    private fun loadCardCount() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val count = cardRepository.getCardCount("pokemon").toInt()
                val ctx = context ?: return@launch
                val binding = _binding ?: return@launch
                binding.collectionPokemonCount.text =
                    ctx.resources.getQuantityString(R.plurals.card_count, count, count)
                binding.collectionPokemonCount.visibility = if (count > 0) View.VISIBLE else View.GONE
                binding.txtEmptyCollection.visibility = if (count > 0) View.GONE else View.VISIBLE
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e(TAG, "Failed to load card count", e)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val TAG = "HomeFragment"
    }
}
