package com.team2.carddogam

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import android.content.res.ColorStateList
import androidx.annotation.ColorRes
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.team2.carddogam.data.SavedCardDetail
import com.team2.carddogam.databinding.FragmentCardDetailBinding
import com.team2.carddogam.databinding.ItemCardDetailBoxBinding
import com.team2.carddogam.databinding.ItemCardDetailHeaderBinding
import com.team2.carddogam.databinding.ItemCardDetailLongRowBinding
import com.team2.carddogam.databinding.ItemCardDetailRowBinding
import com.team2.carddogam.databinding.ItemCardDetailTextBinding
import com.team2.carddogam.widget.FavoriteCardsWidget
import com.team2.carddogam.pet.PetCore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

class CardDetailFragment : Fragment() {

    private var _binding: FragmentCardDetailBinding? = null
    private val viewModel: CardDetailViewModel by viewModels()
    private var cardId: String = ""
    private var tiltController: CardTiltController? = null
    private var voiceNote: VoiceNoteController? = null
    private var currentBox: ViewGroup? = null

    private enum class DetailChip(@StringRes val text: Int, @ColorRes val background: Int, @ColorRes val textColor: Int) {
        ATTACK(R.string.card_detail_chip_attack, R.color.pale_green_container, R.color.forest_green),
        ABILITY(R.string.card_detail_chip_ability, R.color.chip_ability_background, R.color.chip_ability_text),
        RULE(R.string.card_detail_chip_rule, R.color.surface_variant, R.color.text_secondary)
    }

    private val requestMicrophone =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                startRecording()
            } else {
                val ctx = context ?: return@registerForActivityResult
                Toast.makeText(ctx, R.string.card_detail_voice_permission_denied, Toast.LENGTH_SHORT).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        cardId = arguments?.getString(CardDetailContract.EXTRA_CARD_ID) ?: run {
            Log.e(TAG, "EXTRA_CARD_ID missing from arguments")
            val ctx = context
            if (ctx != null) {
                Toast.makeText(ctx, R.string.card_detail_not_found, Toast.LENGTH_SHORT).show()
            }
            parentFragmentManager.popBackStack()
            ""
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val binding = FragmentCardDetailBinding.inflate(inflater, container, false)
        _binding = binding
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = _binding ?: return

        val tilt = CardTiltController(view.context, binding.imageCard)
        tiltController = tilt
        // Only promise the tilt when it can actually happen.
        binding.txtTiltHint.visibility = if (tilt.isAvailable) View.VISIBLE else View.GONE

        if (cardId.isNotEmpty()) {
            voiceNote = VoiceNoteController(view.context, cardId) { renderVoiceNote() }
        }
        renderVoiceNote()
        binding.btnRecordVoice.setOnClickListener { onRecordClicked() }
        binding.btnPlayVoice.setOnClickListener { onPlayClicked() }

        binding.btnEdit.setOnClickListener {
            (activity as? MainActivity)?.openScreen(ReviewFragment.newInstanceForSaved(cardId))
        }
        binding.btnDelete.setOnClickListener {
            showDeleteDialog()
        }
        binding.btnRetry.setOnClickListener {
            val ctx = context ?: return@setOnClickListener
            viewModel.load(ctx, cardId)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.uiState.collect { state -> render(state) } }
                launch { viewModel.deleteState.collect { state -> renderDeleteState(state) } }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        (activity as? AppCompatActivity)?.supportActionBar?.title = getString(R.string.card_detail_title)
        tiltController?.start()
        val ctx = context ?: return
        if (cardId.isNotEmpty()) {
            viewModel.load(ctx, cardId)
        }
    }

    private fun render(state: CardDetailViewModel.UiState) {
        val binding = _binding ?: return
        binding.progressBar.visibility =
            if (state is CardDetailViewModel.UiState.Loading) View.VISIBLE else View.GONE
        binding.layoutError.visibility =
            if (state is CardDetailViewModel.UiState.Error) View.VISIBLE else View.GONE
        binding.layoutContent.visibility =
            if (state is CardDetailViewModel.UiState.Loaded) View.VISIBLE else View.GONE

        when (state) {
            is CardDetailViewModel.UiState.Loaded -> showCard(state.card)
            CardDetailViewModel.UiState.NotFound -> {
                val ctx = context ?: return
                Toast.makeText(ctx, R.string.card_detail_not_found, Toast.LENGTH_SHORT).show()
                parentFragmentManager.popBackStack()
            }
            CardDetailViewModel.UiState.Loading, CardDetailViewModel.UiState.Error -> Unit
        }
    }

    private fun showDeleteDialog() {
        val ctx = context ?: return
        MaterialAlertDialogBuilder(ctx)
            .setTitle(R.string.card_detail_delete_title)
            .setMessage(R.string.card_detail_delete_message)
            .setNegativeButton(R.string.btn_cancel, null)
            .setPositiveButton(R.string.card_detail_delete) { _, _ ->
                viewModel.delete(ctx)
            }
            .show()
    }

    private fun renderDeleteState(state: CardDetailViewModel.DeleteState) {
        val binding = _binding ?: return
        val isDeleting = state == CardDetailViewModel.DeleteState.Deleting
        binding.btnDelete.isEnabled = !isDeleting
        binding.btnEdit.isEnabled = !isDeleting

        when (state) {
            CardDetailViewModel.DeleteState.Deleted -> {
                val ctx = context ?: return
                Toast.makeText(ctx, R.string.card_detail_deleted, Toast.LENGTH_SHORT).show()
                FavoriteCardsWidget.refreshAll(ctx)
                (activity as? MainActivity)?.showTab(MainContract.TAB_COLLECTION, null)
            }
            CardDetailViewModel.DeleteState.Failed -> {
                val ctx = context ?: return
                Toast.makeText(ctx, R.string.card_detail_delete_failed, Toast.LENGTH_SHORT).show()
                viewModel.onDeleteFailedShown()
            }
            CardDetailViewModel.DeleteState.Idle, CardDetailViewModel.DeleteState.Deleting -> Unit
        }
    }

    private fun showCard(card: SavedCardDetail) {
        val binding = _binding ?: return
        val info = card.cardInfo

        val dex = card.cardInfo.dexNumber
        if (dex != null && dex > 0) {
            binding.btnSetAsPet.visibility = View.VISIBLE
            binding.btnSetAsPet.setOnClickListener {
                val ctx = context ?: return@setOnClickListener
                val current = PetCore.state.value
                if (current?.pokemonId == dex) {
                    Toast.makeText(ctx, R.string.card_detail_already_pet, Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                if (current != null) {
                    MaterialAlertDialogBuilder(ctx)
                        .setTitle(R.string.card_detail_replace_pet_title)
                        .setMessage(R.string.card_detail_replace_pet_message)
                        .setNegativeButton(R.string.btn_cancel, null)
                        .setPositiveButton(R.string.card_detail_set_as_pet) { _, _ ->
                            setAsPet(dex)
                        }
                        .show()
                } else {
                    setAsPet(dex)
                }
            }
        } else {
            binding.btnSetAsPet.visibility = View.GONE
        }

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
        currentBox = null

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
        addLongRow(R.string.field_effect, info.effectEn)
        addLongRow(R.string.field_notes, info.notes)

        info.abilities.forEachIndexed { index, ability ->
            addHeader(ability.nameEn ?: ability.nameKo ?: getString(R.string.review_header_ability, index + 1), DetailChip.ABILITY)
            addText(ability.effectEn)
        }

        info.attacks.forEachIndexed { index, attack ->
            val name = attack.nameEn ?: attack.nameKo ?: getString(R.string.review_header_attack, index + 1)
            addHeader(name, DetailChip.ATTACK, attack.damage)
            addText(attack.cost.joinToString(getString(R.string.card_detail_cost_separator)), secondary = true)
            addText(attack.effectEn)
        }

        info.rules.forEachIndexed { index, rule ->
            addHeader(rule.label ?: getString(R.string.review_header_rule, index + 1), DetailChip.RULE)
            addText(rule.effectEn)
        }
    }

    private fun joinValues(first: String?, second: String?): String? {
        val parts = listOfNotNull(first, second).filter { it.isNotBlank() }
        return if (parts.isEmpty()) null else parts.joinToString(getString(R.string.card_detail_value_separator))
    }

    private fun addHeader(text: String, chip: DetailChip? = null, damage: String? = null) {
        val binding = _binding ?: return
        val ctx = context ?: return
        val box = ItemCardDetailBoxBinding.inflate(layoutInflater, binding.layoutDetails, true)
        currentBox = box.layoutBox
        val header = ItemCardDetailHeaderBinding.inflate(layoutInflater, box.layoutBox, true)
        header.txtHeader.text = text
        if (chip != null) {
            header.txtChip.setText(chip.text)
            header.txtChip.setTextColor(ContextCompat.getColor(ctx, chip.textColor))
            header.txtChip.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(ctx, chip.background))
            header.txtChip.visibility = View.VISIBLE
        }
        if (!damage.isNullOrBlank()) {
            header.txtDamage.text = damage
            header.txtDamage.visibility = View.VISIBLE
        }
    }

    private fun addText(value: String?, secondary: Boolean = false) {
        val binding = _binding ?: return
        if (value.isNullOrBlank()) return
        val textBinding = ItemCardDetailTextBinding.inflate(layoutInflater, currentBox ?: binding.layoutDetails, true)
        textBinding.txtText.text = value
        if (secondary) {
            val ctx = context ?: return
            textBinding.txtText.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary))
        }
    }

    private fun addLongRow(@StringRes labelRes: Int, value: String?) {
        val binding = _binding ?: return
        if (value.isNullOrBlank()) return
        val row = ItemCardDetailLongRowBinding.inflate(layoutInflater, currentBox ?: binding.layoutDetails, true)
        row.txtLabel.setText(labelRes)
        row.txtValue.text = value
    }

    private fun addRow(@StringRes labelRes: Int, value: String?) {
        val binding = _binding ?: return
        if (value.isNullOrBlank()) return
        val row = ItemCardDetailRowBinding.inflate(layoutInflater, currentBox ?: binding.layoutDetails, true)
        row.txtLabel.setText(labelRes)
        row.txtValue.text = value
    }

    override fun onPause() {
        super.onPause()
        tiltController?.stop()
        // Leaving the screen saves a recording in progress and stops playback.
        voiceNote?.stopAll()
    }

    private fun onRecordClicked() {
        val controller = voiceNote ?: return
        val ctx = context ?: return
        if (controller.mode == VoiceNoteController.Mode.RECORDING) {
            val saved = controller.stopRecording()
            SoundEffects.play(ctx, R.raw.sound_record_stop)
            val message = if (saved) R.string.card_detail_voice_saved else R.string.card_detail_voice_too_short
            Toast.makeText(ctx, message, Toast.LENGTH_SHORT).show()
            return
        }
        val hasMicrophone = ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (hasMicrophone) {
            startRecording()
        } else {
            requestMicrophone.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    // Plays the start sound first and waits for it to end, so it is not recorded.
    private fun startRecording() {
        val ctx = context ?: return
        val binding = _binding ?: return
        binding.btnRecordVoice.isEnabled = false
        SoundEffects.play(ctx, R.raw.sound_record_start)
        viewLifecycleOwner.lifecycleScope.launch {
            delay(START_SOUND_MS)
            val controller = voiceNote ?: return@launch
            if (!controller.startRecording()) {
                val c = context ?: return@launch
                Toast.makeText(c, R.string.card_detail_voice_failed, Toast.LENGTH_SHORT).show()
            }
            renderVoiceNote()
        }
    }

    private fun onPlayClicked() {
        val controller = voiceNote ?: return
        if (controller.mode == VoiceNoteController.Mode.PLAYING) {
            controller.stopPlaying()
            return
        }
        if (!controller.play()) {
            val ctx = context ?: return
            Toast.makeText(ctx, R.string.card_detail_voice_play_failed, Toast.LENGTH_SHORT).show()
        }
    }

    private fun renderVoiceNote() {
        val binding = _binding ?: return
        val controller = voiceNote
        val mode = controller?.mode ?: VoiceNoteController.Mode.IDLE
        val hasNote = controller?.hasNote ?: false

        binding.txtVoiceStatus.setText(
            when {
                mode == VoiceNoteController.Mode.RECORDING -> R.string.card_detail_voice_recording
                mode == VoiceNoteController.Mode.PLAYING -> R.string.card_detail_voice_playing
                hasNote -> R.string.card_detail_voice_has_note
                else -> R.string.card_detail_voice_empty
            }
        )
        binding.btnRecordVoice.setText(
            when {
                mode == VoiceNoteController.Mode.RECORDING -> R.string.card_detail_voice_stop
                hasNote -> R.string.card_detail_voice_record_again
                else -> R.string.card_detail_voice_record
            }
        )
        binding.btnRecordVoice.isEnabled = controller != null
        binding.btnPlayVoice.setText(
            if (mode == VoiceNoteController.Mode.PLAYING) R.string.card_detail_voice_stop else R.string.card_detail_voice_play
        )
        // The outlined button looks the same when disabled, so the button that can't be used is hidden.
        binding.btnRecordVoice.visibility =
            if (mode == VoiceNoteController.Mode.PLAYING) View.GONE else View.VISIBLE
        binding.btnPlayVoice.visibility =
            if (hasNote && mode != VoiceNoteController.Mode.RECORDING) View.VISIBLE else View.GONE
    }

    private fun setAsPet(dex: Int) {
        PetCore.selectPet(dex)
        val ctx = context ?: return
        Toast.makeText(ctx, R.string.card_detail_pet_set, Toast.LENGTH_SHORT).show()
        (activity as? MainActivity)?.showTab(MainContract.TAB_PET, null)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        tiltController?.stop()
        tiltController = null
        voiceNote?.stopAll()
        voiceNote = null
        currentBox = null
        _binding = null
    }

    companion object {
        private const val TAG = "CardDetailFragment"

        // A little longer than sound_record_start.wav.
        private const val START_SOUND_MS = 150L

        fun newInstance(cardId: String): CardDetailFragment {
            return CardDetailFragment().apply {
                arguments = Bundle().apply {
                    putString(CardDetailContract.EXTRA_CARD_ID, cardId)
                }
            }
        }
    }
}
