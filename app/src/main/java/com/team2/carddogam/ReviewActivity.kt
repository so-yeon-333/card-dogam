package com.team2.carddogam

import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.team2.carddogam.databinding.ActivityReviewBinding

class ReviewActivity : AppCompatActivity() {

    private lateinit var binding: ActivityReviewBinding
    private var imageUri: Uri? = null
    private var category: String? = null
    private var rawJson: String? = null
    private var cardInfo: CardInfo? = null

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

        imageUri = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(ReviewContract.EXTRA_IMAGE_URI, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(ReviewContract.EXTRA_IMAGE_URI)
        }
        category = intent.getStringExtra(ReviewContract.EXTRA_CATEGORY)
        rawJson = intent.getStringExtra(ReviewContract.EXTRA_RAW_JSON)

        if (imageUri == null || rawJson == null) {
            Log.e(TAG, "Missing required review extras (imageUri or rawJson)")
            Toast.makeText(this, R.string.review_data_missing, Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        cardInfo = CardInfoParser.parse(rawJson!!)
        if (cardInfo == null) {
            Log.e(TAG, "Failed to parse CardInfo from raw JSON")
            Toast.makeText(this, R.string.review_data_missing, Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        populateUI(imageUri!!, category ?: "NoCategory", cardInfo!!)
    }

    private fun populateUI(uri: Uri, cat: String, info: CardInfo) {
        binding.imageViewCard.setImageURI(uri)

        val nameKo = info.nameKo ?: "—"
        val nameEn = info.nameEn ?: "—"
        binding.txtName.text = "$nameKo ($nameEn)"

        binding.txtCategory.text = getString(R.string.label_category, cat)

        val kind = info.cardKind ?: "—"
        val stage = info.stage
        if (stage != null) {
            binding.txtCardKindStage.text = getString(R.string.label_card_kind, kind) + " • " + getString(R.string.label_stage, stage)
        } else {
            binding.txtCardKindStage.text = getString(R.string.label_card_kind, kind)
        }

        val isPokemon = info.cardKind.equals("Pokemon", ignoreCase = true)
        if (isPokemon) {
            binding.sectionPokemon.visibility = View.VISIBLE
            binding.sectionTrainerEnergy.visibility = View.GONE

            val hp = info.hp?.let { getString(R.string.label_hp, it) } ?: "HP: —"
            val type = info.pokemonType ?: "—"
            binding.txtHpType.text = "$hp • " + getString(R.string.label_pokemon_type, type)

            val weaknessType = info.weaknessType ?: "—"
            val weaknessVal = info.weaknessValue ?: ""
            val resistanceType = info.resistanceType ?: "—"
            val resistanceVal = info.resistanceValue ?: ""
            binding.txtWeaknessResistance.text = "Weakness: $weaknessType $weaknessVal • Resistance: $resistanceType $resistanceVal"

            val retreat = info.retreat?.let { getString(R.string.label_retreat, it) } ?: "Retreat: —"
            val prize = info.prize?.let { getString(R.string.label_prize, it) } ?: "Prize: —"
            binding.txtRetreatPrize.text = "$retreat • $prize"

            if (info.special.isNotEmpty()) {
                binding.txtSpecial.visibility = View.VISIBLE
                binding.txtSpecial.text = getString(R.string.label_special, info.special.joinToString(", "))
            } else {
                binding.txtSpecial.visibility = View.GONE
            }

            val rulesText = formatRules(info.rules)
            if (rulesText != null) {
                binding.txtRules.visibility = View.VISIBLE
                binding.txtRules.text = rulesText
            } else {
                binding.txtRules.visibility = View.GONE
            }

            val abilitiesText = formatAbilities(info.abilities)
            if (abilitiesText != null) {
                binding.txtAbilities.visibility = View.VISIBLE
                binding.txtAbilities.text = abilitiesText
            } else {
                binding.txtAbilities.visibility = View.GONE
            }

            val attacksText = formatAttacks(info.attacks)
            if (attacksText != null) {
                binding.txtAttacks.visibility = View.VISIBLE
                binding.txtAttacks.text = attacksText
            } else {
                binding.txtAttacks.visibility = View.GONE
            }

        } else {
            binding.sectionPokemon.visibility = View.GONE
            binding.sectionTrainerEnergy.visibility = View.VISIBLE

            val effect = info.effectEn ?: "—"
            binding.txtEffectEn.text = getString(R.string.label_effect, effect)

            val energyType = info.energyType ?: "—"
            binding.txtEnergyType.text = getString(R.string.label_energy_type, energyType)
        }

        val notes = info.notes
        if (!notes.isNullOrBlank()) {
            binding.txtNotes.visibility = View.VISIBLE
            binding.txtNotes.text = getString(R.string.label_notes, notes)
        } else {
            binding.txtNotes.visibility = View.GONE
        }

        binding.btnSave.setOnClickListener {
            Log.d(TAG, "Save clicked: $cardInfo")
            Toast.makeText(this, R.string.toast_saving_not_connected, Toast.LENGTH_SHORT).show()
        }
    }

    private fun formatRules(rules: List<RuleBox>): String? {
        if (rules.isEmpty()) return null
        return rules.joinToString("\n\n") { rule ->
            val label = rule.label ?: ""
            val effect = rule.effectEn ?: ""
            if (label.isNotBlank()) "[$label] $effect" else effect
        }.takeIf { it.isNotBlank() }
    }

    private fun formatAbilities(abilities: List<Ability>): String? {
        if (abilities.isEmpty()) return null
        return abilities.joinToString("\n\n") { ability ->
            val ko = ability.nameKo ?: ""
            val en = ability.nameEn ?: ""
            val effect = ability.effectEn ?: ""
            buildString {
                append("Ability: $ko ($en)")
                if (effect.isNotBlank()) append("\n$effect")
            }
        }.takeIf { it.isNotBlank() }
    }

    private fun formatAttacks(attacks: List<Attack>): String? {
        if (attacks.isEmpty()) return null
        return attacks.joinToString("\n\n") { attack ->
            val cost = if (attack.cost.isNotEmpty()) "[Cost: ${attack.cost.joinToString(", ")}]" else ""
            val ko = attack.nameKo ?: ""
            val en = attack.nameEn ?: ""
            val dmg = if (attack.damage.isNotBlank()) " — ${attack.damage} dmg" else ""
            val effect = attack.effectEn ?: ""
            buildString {
                append("$cost $ko ($en)$dmg".trim())
                if (effect.isNotBlank()) append("\n$effect")
            }
        }.takeIf { it.isNotBlank() }
    }

    companion object {
        private const val TAG = "ReviewActivity"
    }
}
