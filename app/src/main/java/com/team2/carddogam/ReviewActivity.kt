package com.team2.carddogam

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.util.Log
import android.view.View
import android.widget.Toast
import java.io.File
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.team2.carddogam.data.CardRepository
import com.team2.carddogam.databinding.ActivityReviewBinding
import com.team2.carddogam.databinding.DialogEditFieldBinding
import com.team2.carddogam.databinding.ItemReviewFieldBinding
import com.team2.carddogam.databinding.ItemReviewHeaderBinding
import com.team2.carddogam.dictionary.PokemonNameDictionary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class ReviewActivity : AppCompatActivity() {

    private lateinit var binding: ActivityReviewBinding
    private val viewModel: ReviewViewModel by viewModels()

    private val cardInfo: CardInfo?
        get() = viewModel.cardInfo

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityReviewBinding.inflate(layoutInflater)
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

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener { finish() }

        val savedCardId = intent.getStringExtra(ReviewContract.EXTRA_CARD_ID)?.takeIf { it.isNotBlank() }
        if (savedCardId != null) {
            setupSavedCard(savedCardId)
            return
        }

        val imageUri: Uri? = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(ReviewContract.EXTRA_IMAGE_URI, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(ReviewContract.EXTRA_IMAGE_URI)
        }
        val category = intent.getStringExtra(ReviewContract.EXTRA_CATEGORY) ?: run {
            Log.e(TAG, "EXTRA_CATEGORY missing from intent, defaulting to NoCategory")
            "NoCategory"
        }
        val rawJson = intent.getStringExtra(ReviewContract.EXTRA_RAW_JSON)

        if (imageUri == null || rawJson == null) {
            Log.e(TAG, "Missing required review extras (imageUri or rawJson)")
            Toast.makeText(this, R.string.review_data_missing, Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        if (viewModel.cardInfo == null) {
            val parsedInfo = CardInfoParser.parse(rawJson)
            if (parsedInfo == null) {
                Log.e(TAG, "Failed to parse CardInfo from raw JSON")
                Toast.makeText(this, R.string.review_data_missing, Toast.LENGTH_SHORT).show()
                finish()
                return
            }
            viewModel.cardInfo = parsedInfo
        }

        val info = viewModel.cardInfo ?: return
        populateUI(imageUri, category, info)
    }

    private fun setupSavedCard(cardId: String) {
        supportActionBar?.setTitle(R.string.review_edit_card_title)
        binding.txtEditHint.setText(R.string.review_edit_saved_hint)
        binding.btnSave.setText(R.string.btn_save_changes)
        binding.btnSave.isEnabled = false
        viewModel.loadSavedCard(this, cardId)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.savedLoadState.collect { state ->
                    when (state) {
                        is ReviewViewModel.SavedLoadState.Loaded -> {
                            val info = viewModel.cardInfo ?: return@collect
                            val path = viewModel.savedImagePath ?: return@collect
                            val cat = viewModel.savedCategory ?: "NoCategory"
                            populateUI(Uri.fromFile(File(path)), cat, info)
                            setupUpdateButton(cardId)
                        }
                        is ReviewViewModel.SavedLoadState.NotFound -> {
                            Toast.makeText(this@ReviewActivity, R.string.card_detail_not_found, Toast.LENGTH_SHORT).show()
                            finish()
                        }
                        is ReviewViewModel.SavedLoadState.Error -> {
                            Toast.makeText(this@ReviewActivity, R.string.card_detail_load_failed, Toast.LENGTH_SHORT).show()
                            finish()
                        }
                        else -> {}
                    }
                }
            }
        }
    }

    private fun setupUpdateButton(cardId: String) {
        // Replaces the new-card Save listener from populateUI; that block stays unchanged.
        binding.btnSave.isEnabled = true
        binding.btnSave.setOnClickListener {
            val info = viewModel.cardInfo ?: return@setOnClickListener
            binding.btnSave.isEnabled = false
            lifecycleScope.launch {
                try {
                    CardRepository(this@ReviewActivity).updateCard(cardId, info)
                    Toast.makeText(this@ReviewActivity, R.string.review_card_updated, Toast.LENGTH_SHORT).show()
                    finish()
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    Log.e(TAG, "Failed to update card $cardId", e)
                    Toast.makeText(this@ReviewActivity, R.string.status_saving_failed, Toast.LENGTH_SHORT).show()
                    binding.btnSave.isEnabled = true
                }
            }
        }
    }

    private fun populateUI(uri: Uri, cat: String, info: CardInfo) {
        binding.imageViewCard.setImageURI(uri)

        val missing = getString(R.string.value_missing)
        val nameKo = info.nameKo ?: missing
        val nameEn = info.nameEn ?: missing
        binding.txtName.text = getString(R.string.card_name_format, nameKo, nameEn)

        updateDexInfo(info)

        binding.txtCategory.text = getString(R.string.label_category, categoryLabel(cat))

        renderFields(info)

        val repository = CardRepository(this)
        binding.btnSave.setOnClickListener {
            val infoToSave = cardInfo ?: return@setOnClickListener
            binding.btnSave.isEnabled = false
            lifecycleScope.launch {
                try {
                    repository.saveCard(infoToSave, uri, cat)
                    val mainIntent = Intent(this@ReviewActivity, MainActivity::class.java)
                    val gameIntent = GameContract.createIntent(this@ReviewActivity, "pokemon")
                    androidx.core.app.TaskStackBuilder.create(this@ReviewActivity)
                        .addNextIntent(mainIntent)
                        .addNextIntent(gameIntent)
                        .startActivities()
                    finish()
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    Log.e(TAG, "Failed to save card", e)
                    Toast.makeText(this@ReviewActivity, R.string.status_saving_failed, Toast.LENGTH_SHORT).show()
                    binding.btnSave.isEnabled = true
                }
            }
        }
    }

    private fun categoryLabel(category: String): String = getString(
        when (category) {
            "Pokemon" -> R.string.chip_pokemon
            "Trainer" -> R.string.chip_trainer
            else -> R.string.chip_no_category
        }
    )

    private fun updateDexInfo(info: CardInfo) {
        binding.txtDexInfo.visibility = View.GONE
        val isPokemon = info.cardKind.equals("Pokemon", ignoreCase = true)
        if (isPokemon && !info.nameEn.isNullOrBlank()) {
            val nameEn = info.nameEn
            lifecycleScope.launch {
                val entry = PokemonNameDictionary.lookup(nameEn)
                viewModel.setDexNumber(entry?.dexNumber)
                if (entry != null) {
                    val line1 = getString(R.string.dex_info_format, entry.dexNumber, entry.nameKo)
                    val cardNameKo = info.nameKo
                    if (!cardNameKo.isNullOrBlank()) {
                        val cleanedCardName = cardNameKo.replace(Regex("\\s+"), "")
                        val cleanedOfficialName = entry.nameKo.replace(Regex("\\s+"), "")
                        if (!cleanedCardName.contains(cleanedOfficialName, ignoreCase = true)) {
                            val line2 = getString(R.string.dex_name_mismatch, cardNameKo)
                            binding.txtDexInfo.text = "$line1\n$line2"
                        } else {
                            binding.txtDexInfo.text = line1
                        }
                    } else {
                        binding.txtDexInfo.text = line1
                    }
                    binding.txtDexInfo.visibility = View.VISIBLE
                }
            }
        } else {
            viewModel.setDexNumber(null)
        }
    }

    private fun renderFields(info: CardInfo) {
        binding.fieldContainer.removeAllViews()
        val items = buildFields(info)
        for (item in items) {
            when (item) {
                is ReviewItem.Header -> {
                    val headerBinding = ItemReviewHeaderBinding.inflate(layoutInflater, binding.fieldContainer, true)
                    headerBinding.root.text = item.title
                }
                is ReviewItem.Field -> {
                    val fieldBinding = ItemReviewFieldBinding.inflate(layoutInflater, binding.fieldContainer, true)
                    fieldBinding.txtFieldLabel.text = item.label
                    fieldBinding.txtFieldValue.text = item.value?.takeIf { it.isNotBlank() } ?: getString(R.string.value_missing)

                    if (item.key == "cardKind") {
                        fieldBinding.root.isClickable = false
                    } else {
                        fieldBinding.root.isClickable = true
                        fieldBinding.root.setOnClickListener {
                            showEditDialog(item)
                        }
                    }

                    if (viewModel.editedKeys.contains(item.key)) {
                        fieldBinding.txtFieldEdited.visibility = View.VISIBLE
                    } else {
                        fieldBinding.txtFieldEdited.visibility = View.GONE
                    }
                }
            }
        }
    }

    private fun showEditDialog(field: ReviewItem.Field) {
        val dialogBinding = DialogEditFieldBinding.inflate(layoutInflater)
        dialogBinding.editFieldValue.setText(field.value ?: "")

        val isNumber = CardInfoEditor.isNumberField(field.key)
        val isMultiLine = field.key.endsWith("effectEn") || field.key == "notes"

        if (isNumber) {
            dialogBinding.editFieldValue.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_SIGNED
        } else if (isMultiLine) {
            dialogBinding.editFieldValue.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            dialogBinding.editFieldValue.setLines(3)
        } else {
            dialogBinding.editFieldValue.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        }

        MaterialAlertDialogBuilder(this)
            .setTitle(field.label)
            .setView(dialogBinding.root)
            .setPositiveButton(R.string.btn_apply) { _, _ ->
                val newText = dialogBinding.editFieldValue.text?.toString().orEmpty()
                viewModel.applyEdit(field.key, newText)
                val updatedInfo = cardInfo ?: return@setPositiveButton
                val nameKo = updatedInfo.nameKo ?: getString(R.string.value_missing)
                val nameEn = updatedInfo.nameEn ?: getString(R.string.value_missing)
                binding.txtName.text = getString(R.string.card_name_format, nameKo, nameEn)
                renderFields(updatedInfo)
                if (field.key == "nameEn" || field.key == "nameKo") {
                    updateDexInfo(updatedInfo)
                }
            }
            .setNegativeButton(R.string.btn_cancel, null)
            .show()
    }

    private fun buildFields(info: CardInfo): List<ReviewItem> {
        val list = mutableListOf<ReviewItem>()

        // Card Header
        list.add(ReviewItem.Header(getString(R.string.review_header_card)))
        list.add(ReviewItem.Field("nameKo", getString(R.string.field_name_ko), info.nameKo))
        list.add(ReviewItem.Field("nameEn", getString(R.string.field_name_en), info.nameEn))
        list.add(ReviewItem.Field("cardKind", getString(R.string.field_card_kind), info.cardKind))
        list.add(ReviewItem.Field("stage", getString(R.string.field_stage), info.stage))

        val isPokemon = info.cardKind.equals("Pokemon", ignoreCase = true)
        if (isPokemon) {
            list.add(ReviewItem.Header(getString(R.string.review_header_pokemon)))
            list.add(ReviewItem.Field("hp", getString(R.string.field_hp), info.hp?.toString()))
            list.add(ReviewItem.Field("pokemonType", getString(R.string.field_pokemon_type), info.pokemonType))
            list.add(ReviewItem.Field("weaknessType", getString(R.string.field_weakness_type), info.weaknessType))
            list.add(ReviewItem.Field("weaknessValue", getString(R.string.field_weakness_value), info.weaknessValue))
            list.add(ReviewItem.Field("resistanceType", getString(R.string.field_resistance_type), info.resistanceType))
            list.add(ReviewItem.Field("resistanceValue", getString(R.string.field_resistance_value), info.resistanceValue))
            list.add(ReviewItem.Field("retreat", getString(R.string.field_retreat), info.retreat?.toString()))
            list.add(ReviewItem.Field("prize", getString(R.string.field_prize), info.prize?.toString()))
            list.add(ReviewItem.Field("special", getString(R.string.field_special), if (info.special.isNotEmpty()) info.special.joinToString(", ") else null))

            for (i in info.rules.indices) {
                list.add(ReviewItem.Header(getString(R.string.review_header_rule, i + 1)))
                list.add(ReviewItem.Field("rule.$i.label", getString(R.string.field_rule_label), info.rules[i].label))
                list.add(ReviewItem.Field("rule.$i.effectEn", getString(R.string.field_effect), info.rules[i].effectEn))
            }

            for (i in info.abilities.indices) {
                list.add(ReviewItem.Header(getString(R.string.review_header_ability, i + 1)))
                list.add(ReviewItem.Field("ability.$i.nameKo", getString(R.string.field_name_ko), info.abilities[i].nameKo))
                list.add(ReviewItem.Field("ability.$i.nameEn", getString(R.string.field_name_en), info.abilities[i].nameEn))
                list.add(ReviewItem.Field("ability.$i.effectEn", getString(R.string.field_effect), info.abilities[i].effectEn))
            }

            for (i in info.attacks.indices) {
                list.add(ReviewItem.Header(getString(R.string.review_header_attack, i + 1)))
                list.add(ReviewItem.Field("attack.$i.cost", getString(R.string.field_attack_cost), if (info.attacks[i].cost.isNotEmpty()) info.attacks[i].cost.joinToString(", ") else null))
                list.add(ReviewItem.Field("attack.$i.nameKo", getString(R.string.field_name_ko), info.attacks[i].nameKo))
                list.add(ReviewItem.Field("attack.$i.nameEn", getString(R.string.field_name_en), info.attacks[i].nameEn))
                list.add(ReviewItem.Field("attack.$i.damage", getString(R.string.field_attack_damage), info.attacks[i].damage))
                list.add(ReviewItem.Field("attack.$i.effectEn", getString(R.string.field_effect), info.attacks[i].effectEn))
            }
        } else {
            list.add(ReviewItem.Header(getString(R.string.review_header_trainer_energy)))
            list.add(ReviewItem.Field("effectEn", getString(R.string.field_effect), info.effectEn))
            list.add(ReviewItem.Field("energyType", getString(R.string.field_energy_type), info.energyType))
        }

        list.add(ReviewItem.Header(getString(R.string.review_header_notes)))
        list.add(ReviewItem.Field("notes", getString(R.string.field_notes), info.notes))

        return list
    }

    companion object {
        private const val TAG = "ReviewActivity"
    }
}
