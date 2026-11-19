package com.team2.carddogam

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.team2.carddogam.data.CardRepository
import com.team2.carddogam.databinding.ActivityReviewBinding
import com.team2.carddogam.dictionary.PokemonNameDictionary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class ReviewActivity : AppCompatActivity() {

    private lateinit var binding: ActivityReviewBinding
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

        val parsedInfo = CardInfoParser.parse(rawJson)
        if (parsedInfo == null) {
            Log.e(TAG, "Failed to parse CardInfo from raw JSON")
            Toast.makeText(this, R.string.review_data_missing, Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        cardInfo = parsedInfo
        populateUI(imageUri, category, parsedInfo)
    }

    private fun populateUI(uri: Uri, cat: String, info: CardInfo) {
        binding.imageViewCard.setImageURI(uri)

        val missing = getString(R.string.value_missing)
        val nameKo = info.nameKo ?: missing
        val nameEn = info.nameEn ?: missing
        binding.txtName.text = getString(R.string.card_name_format, nameKo, nameEn)

        binding.txtDexInfo.visibility = View.GONE
        val isPokemon = info.cardKind.equals("Pokemon", ignoreCase = true)
        if (isPokemon && !info.nameEn.isNullOrBlank()) {
            val nameEn = info.nameEn
            lifecycleScope.launch {
                val entry = PokemonNameDictionary.lookup(nameEn)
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
        }

        binding.txtCategory.text = getString(R.string.label_category, cat)

        val kind = info.cardKind ?: missing
        val stage = info.stage
        if (stage != null) {
            val dot = getString(R.string.separator_dot)
            binding.txtCardKindStage.text = getString(R.string.label_card_kind, kind) + dot + getString(R.string.label_stage, stage)
        } else {
            binding.txtCardKindStage.text = getString(R.string.label_card_kind, kind)
        }

        if (isPokemon) {
            binding.sectionPokemon.visibility = View.VISIBLE
            binding.sectionTrainerEnergy.visibility = View.GONE

            val hp = info.hp?.let { getString(R.string.label_hp, it) } ?: getString(R.string.label_hp_missing)
            val type = info.pokemonType ?: missing
            val dot = getString(R.string.separator_dot)
            binding.txtHpType.text = hp + dot + getString(R.string.label_pokemon_type, type)

            val weaknessType = info.weaknessType ?: missing
            val weaknessVal = info.weaknessValue ?: ""
            val resistanceType = info.resistanceType ?: missing
            val resistanceVal = info.resistanceValue ?: ""
            val weaknessText = getString(R.string.label_weakness, weaknessType, weaknessVal).trim()
            val resistanceText = getString(R.string.label_resistance, resistanceType, resistanceVal).trim()
            binding.txtWeaknessResistance.text = weaknessText + dot + resistanceText

            val retreat = info.retreat?.let { getString(R.string.label_retreat, it) } ?: getString(R.string.label_retreat_missing)
            val prize = info.prize?.let { getString(R.string.label_prize, it) } ?: getString(R.string.label_prize_missing)
            binding.txtRetreatPrize.text = retreat + dot + prize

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

            val effect = info.effectEn ?: missing
            binding.txtEffectEn.text = getString(R.string.label_effect, effect)

            val energyType = info.energyType ?: missing
            binding.txtEnergyType.text = getString(R.string.label_energy_type, energyType)
        }

        val notes = info.notes
        if (!notes.isNullOrBlank()) {
            binding.txtNotes.visibility = View.VISIBLE
            binding.txtNotes.text = getString(R.string.label_notes, notes)
        } else {
            binding.txtNotes.visibility = View.GONE
        }

        val repository = CardRepository(this)
        binding.btnSave.setOnClickListener {
            val info = cardInfo ?: return@setOnClickListener
            binding.btnSave.isEnabled = false
            lifecycleScope.launch {
                try {
                    repository.saveCard(info, uri, cat)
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

    private fun formatRules(rules: List<RuleBox>): String? {
        if (rules.isEmpty()) return null
        val heading = getString(R.string.label_rules)
        val body = rules.joinToString("\n\n") { rule ->
            val label = rule.label ?: ""
            val effect = rule.effectEn ?: ""
            if (label.isNotBlank()) "[$label] $effect" else effect
        }
        return "$heading\n$body".trim()
    }

    private fun formatAbilities(abilities: List<Ability>): String? {
        if (abilities.isEmpty()) return null
        val heading = getString(R.string.label_abilities)
        val body = abilities.joinToString("\n\n") { ability ->
            val ko = ability.nameKo ?: ""
            val en = ability.nameEn ?: ""
            val effect = ability.effectEn ?: ""
            buildString {
                append(getString(R.string.format_ability, ko, en))
                if (effect.isNotBlank()) append("\n$effect")
            }
        }
        return "$heading\n$body".trim()
    }

    private fun formatAttacks(attacks: List<Attack>): String? {
        if (attacks.isEmpty()) return null
        val heading = getString(R.string.label_attacks)
        val body = attacks.joinToString("\n\n") { attack ->
            val cost = if (attack.cost.isNotEmpty()) getString(R.string.format_cost, attack.cost.joinToString(", ")) else ""
            val ko = attack.nameKo ?: ""
            val en = attack.nameEn ?: ""
            val nameFormatted = getString(R.string.card_name_format, ko, en)
            val dmg = if (attack.damage.isNotBlank()) getString(R.string.format_damage, attack.damage) else ""
            val effect = attack.effectEn ?: ""
            buildString {
                val headerPart = listOf(cost, "$nameFormatted$dmg".trim()).filter { it.isNotBlank() }.joinToString(" ")
                append(headerPart)
                if (effect.isNotBlank()) append("\n$effect")
            }
        }
        return "$heading\n$body".trim()
    }

    companion object {
        private const val TAG = "ReviewActivity"
    }
}
