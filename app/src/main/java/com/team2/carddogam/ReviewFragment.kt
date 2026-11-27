package com.team2.carddogam

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.team2.carddogam.data.PendingScanRepository
import android.os.Bundle
import android.text.InputType
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import java.io.File
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.team2.carddogam.data.CardRepository
import com.team2.carddogam.databinding.FragmentReviewBinding
import com.team2.carddogam.databinding.DialogEditFieldBinding
import com.team2.carddogam.databinding.ItemReviewFieldBinding
import com.team2.carddogam.databinding.ItemReviewHeaderBinding
import com.team2.carddogam.dictionary.PokemonNameDictionary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class ReviewFragment : Fragment() {

    private var _binding: FragmentReviewBinding? = null
    private val viewModel: ReviewViewModel by viewModels()

    private val cardInfo: CardInfo?
        get() = viewModel.cardInfo

    private var savedCardIdArg: String? = null
    private var imageUriArg: Uri? = null
    private var categoryArg: String = "NoCategory"
    private var rawJsonArg: String? = null
    private var pendingIdArg: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        savedCardIdArg = arguments?.getString(ReviewContract.EXTRA_CARD_ID)?.takeIf { it.isNotBlank() }
        categoryArg = arguments?.getString(ReviewContract.EXTRA_CATEGORY) ?: "NoCategory"
        rawJsonArg = arguments?.getString(ReviewContract.EXTRA_RAW_JSON)
        pendingIdArg = arguments?.getString(ReviewContract.EXTRA_PENDING_ID)
        imageUriArg = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            arguments?.getParcelable(ReviewContract.EXTRA_IMAGE_URI, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            arguments?.getParcelable(ReviewContract.EXTRA_IMAGE_URI)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val binding = FragmentReviewBinding.inflate(inflater, container, false)
        _binding = binding
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = _binding ?: return

        val savedCardId = savedCardIdArg
        if (savedCardId != null) {
            setupSavedCard(savedCardId)
            return
        }

        val imageUri = imageUriArg
        val rawJson = rawJsonArg

        if (imageUri == null || rawJson == null) {
            Log.e(TAG, "Missing required review extras (imageUri or rawJson)")
            val ctx = context
            if (ctx != null) {
                Toast.makeText(ctx, R.string.review_data_missing, Toast.LENGTH_SHORT).show()
            }
            parentFragmentManager.popBackStack()
            return
        }

        if (viewModel.cardInfo == null) {
            val parsedInfo = CardInfoParser.parse(rawJson)
            if (parsedInfo == null) {
                Log.e(TAG, "Failed to parse CardInfo from raw JSON")
                val ctx = context
                if (ctx != null) {
                    Toast.makeText(ctx, R.string.review_data_missing, Toast.LENGTH_SHORT).show()
                }
                parentFragmentManager.popBackStack()
                return
            }
            viewModel.cardInfo = parsedInfo
        }

        val info = viewModel.cardInfo ?: return
        populateUI(imageUri, categoryArg, info)
    }

    override fun onResume() {
        super.onResume()
        if (savedCardIdArg != null) {
            (activity as? AppCompatActivity)?.supportActionBar?.title = getString(R.string.review_edit_card_title)
        } else {
            (activity as? AppCompatActivity)?.supportActionBar?.title = getString(R.string.review_card_title)
        }
    }

    private fun setupSavedCard(cardId: String) {
        val binding = _binding ?: return
        binding.txtEditHint.setText(R.string.review_edit_saved_hint)
        binding.btnSave.setText(R.string.btn_save_changes)
        binding.btnSave.isEnabled = false
        val ctx = context ?: return
        viewModel.loadSavedCard(ctx, cardId)
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.savedLoadState.collect { state ->
                    val bind = _binding ?: return@collect
                    when (state) {
                        is ReviewViewModel.SavedLoadState.Loaded -> {
                            val info = viewModel.cardInfo ?: return@collect
                            val path = viewModel.savedImagePath ?: return@collect
                            val cat = viewModel.savedCategory ?: "NoCategory"
                            populateUI(Uri.fromFile(File(path)), cat, info)
                            setupUpdateButton(cardId)
                        }
                        is ReviewViewModel.SavedLoadState.NotFound -> {
                            val c = context ?: return@collect
                            Toast.makeText(c, R.string.card_detail_not_found, Toast.LENGTH_SHORT).show()
                            parentFragmentManager.popBackStack()
                        }
                        is ReviewViewModel.SavedLoadState.Error -> {
                            val c = context ?: return@collect
                            Toast.makeText(c, R.string.card_detail_load_failed, Toast.LENGTH_SHORT).show()
                            parentFragmentManager.popBackStack()
                        }
                        else -> {}
                    }
                }
            }
        }
    }

    private fun setupUpdateButton(cardId: String) {
        val binding = _binding ?: return
        binding.btnSave.isEnabled = true
        binding.btnSave.setOnClickListener {
            val info = viewModel.cardInfo ?: return@setOnClickListener
            binding.btnSave.isEnabled = false
            val ctx = context ?: return@setOnClickListener
            viewLifecycleOwner.lifecycleScope.launch {
                try {
                    CardRepository(ctx).updateCard(cardId, info)
                    val c = context ?: return@launch
                    Toast.makeText(c, R.string.review_card_updated, Toast.LENGTH_SHORT).show()
                    parentFragmentManager.popBackStack()
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    Log.e(TAG, "Failed to update card $cardId", e)
                    val c = context ?: return@launch
                    Toast.makeText(c, R.string.status_saving_failed, Toast.LENGTH_SHORT).show()
                    val b = _binding ?: return@launch
                    b.btnSave.isEnabled = true
                }
            }
        }
    }

    private suspend fun removePendingScan(context: Context) {
        val id = pendingIdArg ?: return
        try {
            PendingScanRepository(context).remove(id)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "Failed to remove pending scan", e)
        }
    }

    private fun populateUI(uri: Uri, cat: String, info: CardInfo) {
        val binding = _binding ?: return
        binding.imageViewCard.setImageURI(uri)

        val missing = getString(R.string.value_missing)
        val nameKo = info.nameKo ?: missing
        val nameEn = info.nameEn ?: missing
        binding.txtName.text = getString(R.string.card_name_format, nameKo, nameEn)

        updateDexInfo(info)

        binding.txtCategory.text = getString(R.string.label_category, categoryLabel(cat))

        renderFields(info)

        val ctx = context ?: return
        val repository = CardRepository(ctx)
        binding.btnSave.setOnClickListener {
            val infoToSave = cardInfo ?: return@setOnClickListener
            binding.btnSave.isEnabled = false
            viewLifecycleOwner.lifecycleScope.launch {
                try {
                    repository.saveCard(infoToSave, uri, cat)
                    removePendingScan(ctx)
                    context?.let { SoundEffects.play(it, R.raw.sound_card_saved) }
                    (activity as? MainActivity)?.showTab(MainContract.TAB_COLLECTION, null)
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    Log.e(TAG, "Failed to save card", e)
                    val c = context ?: return@launch
                    Toast.makeText(c, R.string.status_saving_failed, Toast.LENGTH_SHORT).show()
                    val b = _binding ?: return@launch
                    b.btnSave.isEnabled = true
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
        val binding = _binding ?: return
        binding.txtDexInfo.visibility = View.GONE
        val isPokemon = info.cardKind.equals("Pokemon", ignoreCase = true)
        if (isPokemon && !info.nameEn.isNullOrBlank()) {
            val nameEn = info.nameEn
            viewLifecycleOwner.lifecycleScope.launch {
                val entry = PokemonNameDictionary.lookup(nameEn)
                viewModel.setDexNumber(entry?.dexNumber)
                val bind = _binding ?: return@launch
                val ctx = context ?: return@launch
                if (entry != null) {
                    val line1 = ctx.getString(R.string.dex_info_format, entry.dexNumber, entry.nameKo)
                    val cardNameKo = info.nameKo
                    if (!cardNameKo.isNullOrBlank()) {
                        val cleanedCardName = cardNameKo.replace(Regex("\\s+"), "")
                        val cleanedOfficialName = entry.nameKo.replace(Regex("\\s+"), "")
                        if (!cleanedCardName.contains(cleanedOfficialName, ignoreCase = true)) {
                            val line2 = ctx.getString(R.string.dex_name_mismatch, cardNameKo)
                            bind.txtDexInfo.text = "$line1\n$line2"
                        } else {
                            bind.txtDexInfo.text = line1
                        }
                    } else {
                        bind.txtDexInfo.text = line1
                    }
                    bind.txtDexInfo.visibility = View.VISIBLE
                }
            }
        } else {
            viewModel.setDexNumber(null)
        }
    }

    private fun renderFields(info: CardInfo) {
        val binding = _binding ?: return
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
        val binding = _binding ?: return
        val ctx = context ?: return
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

        MaterialAlertDialogBuilder(ctx)
            .setTitle(field.label)
            .setView(dialogBinding.root)
            .setPositiveButton(R.string.btn_apply) { _, _ ->
                val bind = _binding ?: return@setPositiveButton
                val newText = dialogBinding.editFieldValue.text?.toString().orEmpty()
                viewModel.applyEdit(field.key, newText)
                val updatedInfo = cardInfo ?: return@setPositiveButton
                val nameKo = updatedInfo.nameKo ?: getString(R.string.value_missing)
                val nameEn = updatedInfo.nameEn ?: getString(R.string.value_missing)
                bind.txtName.text = getString(R.string.card_name_format, nameKo, nameEn)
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

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val TAG = "ReviewFragment"

        fun newInstance(imageUri: Uri, category: String, rawJson: String, pendingId: String? = null): ReviewFragment {
            return ReviewFragment().apply {
                arguments = Bundle().apply {
                    putParcelable(ReviewContract.EXTRA_IMAGE_URI, imageUri)
                    putString(ReviewContract.EXTRA_CATEGORY, category)
                    putString(ReviewContract.EXTRA_RAW_JSON, rawJson)
                    if (pendingId != null) {
                        putString(ReviewContract.EXTRA_PENDING_ID, pendingId)
                    }
                }
            }
        }

        fun newInstanceForSaved(cardId: String): ReviewFragment {
            return ReviewFragment().apply {
                arguments = Bundle().apply {
                    putString(ReviewContract.EXTRA_CARD_ID, cardId)
                }
            }
        }
    }
}
