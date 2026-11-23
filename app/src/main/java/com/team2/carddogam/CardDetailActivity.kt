package com.team2.carddogam

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.TaskStackBuilder
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.team2.carddogam.data.SavedCardDetail
import com.team2.carddogam.databinding.ActivityCardDetailBinding
import com.team2.carddogam.databinding.ItemCardDetailHeaderBinding
import com.team2.carddogam.databinding.ItemCardDetailRowBinding
import com.team2.carddogam.widget.FavoriteCardsWidget
import kotlinx.coroutines.launch
import java.io.File

// Read-only screen that shows the English information of a saved card.
class CardDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCardDetailBinding
    private val viewModel: CardDetailViewModel by viewModels()
    private var cardId: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCardDetailBinding.inflate(layoutInflater)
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

        binding.toolbar.setNavigationOnClickListener { finish() }

        cardId = intent.getStringExtra(CardDetailContract.EXTRA_CARD_ID) ?: run {
            Log.e(TAG, "EXTRA_CARD_ID missing from intent")
            Toast.makeText(this, R.string.card_detail_not_found, Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        binding.btnEdit.setOnClickListener {
            startActivity(ReviewContract.createIntentForSaved(this, cardId))
        }
        binding.btnDelete.setOnClickListener {
            showDeleteDialog()
        }
        binding.btnRetry.setOnClickListener {
            viewModel.load(this, cardId)
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.uiState.collect { state -> render(state) } }
                launch { viewModel.deleteState.collect { state -> renderDeleteState(state) } }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (cardId.isNotEmpty()) {
            viewModel.load(this, cardId)
        }
    }

    private fun render(state: CardDetailViewModel.UiState) {
        binding.progressBar.visibility =
            if (state is CardDetailViewModel.UiState.Loading) View.VISIBLE else View.GONE
        binding.layoutError.visibility =
            if (state is CardDetailViewModel.UiState.Error) View.VISIBLE else View.GONE
        binding.layoutContent.visibility =
            if (state is CardDetailViewModel.UiState.Loaded) View.VISIBLE else View.GONE

        when (state) {
            is CardDetailViewModel.UiState.Loaded -> showCard(state.card)
            CardDetailViewModel.UiState.NotFound -> {
                Toast.makeText(this, R.string.card_detail_not_found, Toast.LENGTH_SHORT).show()
                finish()
            }
            CardDetailViewModel.UiState.Loading, CardDetailViewModel.UiState.Error -> Unit
        }
    }

    private fun showDeleteDialog() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.card_detail_delete_title)
            .setMessage(R.string.card_detail_delete_message)
            .setNegativeButton(R.string.btn_cancel, null)
            .setPositiveButton(R.string.card_detail_delete) { _, _ ->
                viewModel.delete(this)
            }
            .show()
    }

    private fun renderDeleteState(state: CardDetailViewModel.DeleteState) {
        val isDeleting = state == CardDetailViewModel.DeleteState.Deleting
        binding.btnDelete.isEnabled = !isDeleting
        binding.btnEdit.isEnabled = !isDeleting

        when (state) {
            CardDetailViewModel.DeleteState.Deleted -> {
                Toast.makeText(this, R.string.card_detail_deleted, Toast.LENGTH_SHORT).show()
                FavoriteCardsWidget.refreshAll(this)
                // Go to Game (with Home behind it), also when this screen was opened from the widget.
                TaskStackBuilder.create(this)
                    .addNextIntent(Intent(this, MainActivity::class.java))
                    .addNextIntent(GameContract.createIntent(this, "pokemon"))
                    .startActivities()
                finish()
            }
            CardDetailViewModel.DeleteState.Failed -> {
                Toast.makeText(this, R.string.card_detail_delete_failed, Toast.LENGTH_SHORT).show()
                viewModel.onDeleteFailedShown()
            }
            CardDetailViewModel.DeleteState.Idle, CardDetailViewModel.DeleteState.Deleting -> Unit
        }
    }

    private fun showCard(card: SavedCardDetail) {
        val info = card.cardInfo

        binding.imageCard.setImageURI(null)
        val imageFile = File(card.imagePath)
        if (imageFile.exists()) {
            binding.imageCard.setImageURI(Uri.fromFile(imageFile))
        }

        binding.txtNameEn.text = info.nameEn ?: info.nameKo ?: getString(R.string.value_missing)
        binding.txtNameKo.text = info.nameKo.orEmpty()
        binding.txtNameKo.visibility = if (info.nameKo.isNullOrBlank()) View.GONE else View.VISIBLE

        val container = binding.layoutDetails
        container.removeAllViews()

        // Basic information (empty values are skipped).
        addHeader(getString(R.string.card_detail_section_info))
        addRow(R.string.field_card_kind, info.cardKind)
        addRow(R.string.field_stage, info.stage)
        addRow(R.string.field_hp, info.hp?.toString())
        addRow(R.string.field_pokemon_type, info.pokemonType)
        addRow(R.string.card_detail_weakness, joinValues(info.weaknessType, info.weaknessValue))
        addRow(R.string.card_detail_resistance, joinValues(info.resistanceType, info.resistanceValue))
        addRow(R.string.field_retreat, info.retreat?.toString())
        addRow(R.string.field_prize, info.prize?.toString())
        addRow(R.string.field_special, info.special.joinToString(getString(R.string.card_detail_list_separator)))
        addRow(R.string.field_energy_type, info.energyType)
        addRow(R.string.field_effect, info.effectEn)
        addRow(R.string.field_notes, info.notes)

        info.abilities.forEachIndexed { index, ability ->
            addHeader(ability.nameEn ?: ability.nameKo ?: getString(R.string.review_header_ability, index + 1))
            addRow(R.string.field_effect, ability.effectEn)
        }

        info.attacks.forEachIndexed { index, attack ->
            val name = attack.nameEn ?: attack.nameKo ?: getString(R.string.review_header_attack, index + 1)
            val title = if (attack.damage.isNotBlank()) {
                getString(R.string.card_detail_attack_format, name, attack.damage)
            } else {
                name
            }
            addHeader(title)
            addRow(R.string.field_attack_cost, attack.cost.joinToString(getString(R.string.card_detail_list_separator)))
            addRow(R.string.field_effect, attack.effectEn)
        }

        info.rules.forEachIndexed { index, rule ->
            addHeader(rule.label ?: getString(R.string.review_header_rule, index + 1))
            addRow(R.string.field_effect, rule.effectEn)
        }
    }

    // "Fighting" + "×2" -> "Fighting ×2". Returns null when both are empty.
    private fun joinValues(first: String?, second: String?): String? {
        val parts = listOfNotNull(first, second).filter { it.isNotBlank() }
        return if (parts.isEmpty()) null else parts.joinToString(getString(R.string.card_detail_value_separator))
    }

    private fun addHeader(text: String) {
        val header = ItemCardDetailHeaderBinding.inflate(layoutInflater, binding.layoutDetails, true)
        header.txtHeader.text = text
    }

    private fun addRow(@StringRes labelRes: Int, value: String?) {
        if (value.isNullOrBlank()) return
        val row = ItemCardDetailRowBinding.inflate(layoutInflater, binding.layoutDetails, true)
        row.txtLabel.setText(labelRes)
        row.txtValue.text = value
    }

    companion object {
        private const val TAG = "CardDetailActivity"
    }
}
