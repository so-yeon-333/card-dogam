package com.team2.carddogam

import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.team2.carddogam.data.CardRepository
import com.team2.carddogam.databinding.ActivityGameBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class GameActivity : AppCompatActivity() {

    private lateinit var binding: ActivityGameBinding
    private lateinit var repository: CardRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGameBinding.inflate(layoutInflater)
        setContentView(binding.root)

        repository = CardRepository(this)

        binding.btnAddDummyCard.setOnClickListener {
            addDummyCard()
        }
    }

    private fun addDummyCard() {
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

                val cards = repository.getCards("pokemon")
                Log.d(TAG, "Retrieved cards count: ${cards.size}")
                cards.forEach { card ->
                    Log.d(TAG, "Card in DB: $card")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error saving/retrieving dummy card", e)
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
