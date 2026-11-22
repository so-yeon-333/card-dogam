package com.team2.carddogam

import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.team2.carddogam.data.SavedCard
import com.team2.carddogam.databinding.ItemSavedCardBinding
import java.io.File

class CardAdapter(
    private val onCardClick: (SavedCard) -> Unit,
    private val onCardLongClick: (SavedCard) -> Unit
) : RecyclerView.Adapter<CardAdapter.CardViewHolder>() {

    private var cards: List<SavedCard> = emptyList()

    fun submitList(newCards: List<SavedCard>) {
        cards = newCards
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CardViewHolder {
        val binding = ItemSavedCardBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return CardViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CardViewHolder, position: Int) {
        val card = cards[position]
        holder.bind(card)
        holder.itemView.setOnClickListener { onCardClick(card) }
        holder.itemView.setOnLongClickListener {
            onCardLongClick(card)
            true
        }
    }

    override fun getItemCount(): Int = cards.size

    class CardViewHolder(
        private val binding: ItemSavedCardBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(card: SavedCard) {
            val displayName = card.nameEn?.takeIf { it.isNotBlank() } ?: card.nameKo ?: ""
            binding.tvCardName.text = displayName
            binding.ivFavorite.visibility = if (card.favorite) View.VISIBLE else View.GONE

            binding.ivCardImage.setImageURI(null)
            if (card.imagePath.isNotBlank()) {
                val file = File(card.imagePath)
                if (file.exists()) {
                    binding.ivCardImage.setImageURI(Uri.fromFile(file))
                }
            }
        }
    }
}
