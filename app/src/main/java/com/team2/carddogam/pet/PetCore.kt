package com.team2.carddogam.pet

import android.content.Context
import android.util.Log
import androidx.core.content.edit
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.team2.carddogam.dictionary.PokemonNameDictionary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

object PetCore : PetController {
    private val _state = MutableStateFlow<PetState?>(null)
    override val state: StateFlow<PetState?> = _state

    private val _levelUps = MutableSharedFlow<Int>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    override val levelUps: SharedFlow<Int> = _levelUps

    private var appContext: Context? = null
    private var loadedUid: String? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    private const val ARTWORK_URL_BASE = "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/other/official-artwork/"
    private fun artworkUrlFor(id: Int): String = "$ARTWORK_URL_BASE$id.png"

    private const val KEY_POKEMON_ID = "pokemon_id"
    private const val KEY_NAME = "name"
    private const val KEY_XP = "xp"
    private const val KEY_HAPPINESS = "happiness"
    private const val KEY_FULLNESS = "fullness"
    private const val KEY_TOTAL_STEPS = "total_steps"
    private const val KEY_LEFTOVER_STEPS = "leftover_steps"
    private const val KEY_LAST_UPDATED = "last_updated"

    private fun ensureUser() {
        val ctx = appContext ?: return
        val uid = Firebase.auth.currentUser?.uid
        if (uid == loadedUid) return
        loadedUid = uid
        _state.value = if (uid == null) null else loadPet(uid, ctx)
    }

    private fun loadPet(uid: String, context: Context): PetState? {
        val prefs = context.getSharedPreferences("pet_$uid", Context.MODE_PRIVATE)
        val pokemonId = prefs.getInt(KEY_POKEMON_ID, 0)
        if (pokemonId <= 0) return null

        val name = prefs.getString(KEY_NAME, null)
        val xp = prefs.getInt(KEY_XP, 0)
        val happiness = prefs.getFloat(KEY_HAPPINESS, PetBalance.MAX_STAT)
        val fullness = prefs.getFloat(KEY_FULLNESS, PetBalance.MAX_STAT)
        val totalSteps = prefs.getInt(KEY_TOTAL_STEPS, 0)
        val leftoverSteps = prefs.getInt(KEY_LEFTOVER_STEPS, 0)
        val lastUpdatedAtMillis = prefs.getLong(KEY_LAST_UPDATED, System.currentTimeMillis())

        return PetState(
            pokemonId = pokemonId,
            name = name,
            artworkUrl = artworkUrlFor(pokemonId),
            xp = xp,
            happiness = happiness,
            fullness = fullness,
            totalSteps = totalSteps,
            leftoverSteps = leftoverSteps,
            lastUpdatedAtMillis = lastUpdatedAtMillis
        )
    }

    private fun savePet(state: PetState?) {
        val ctx = appContext ?: return
        val uid = loadedUid ?: return
        val prefs = ctx.getSharedPreferences("pet_$uid", Context.MODE_PRIVATE)
        prefs.edit {
            if (state == null) {
                clear()
            } else {
                putInt(KEY_POKEMON_ID, state.pokemonId)
                putString(KEY_NAME, state.name)
                putInt(KEY_XP, state.xp)
                putFloat(KEY_HAPPINESS, state.happiness)
                putFloat(KEY_FULLNESS, state.fullness)
                putInt(KEY_TOTAL_STEPS, state.totalSteps)
                putInt(KEY_LEFTOVER_STEPS, state.leftoverSteps)
                putLong(KEY_LAST_UPDATED, state.lastUpdatedAtMillis)
            }
        }
    }

    private fun setState(new: PetState) {
        _state.value = new
        savePet(new)
    }

    override fun selectPet(pokemonId: Int) {
        ensureUser()
        if (pokemonId <= 0) {
            Log.w(TAG, "Invalid pokemonId: $pokemonId")
            return
        }
        val current = _state.value
        if (current?.pokemonId == pokemonId) {
            return
        }
        val newPet = PetState.newPet(pokemonId, System.currentTimeMillis()).copy(artworkUrl = artworkUrlFor(pokemonId))
        setState(newPet)
        fetchName(pokemonId)
    }

    override fun onStepsAdded(deltaSteps: Int) {
        ensureUser()
        val old = _state.value?.let { PetRules.applyDecay(it, System.currentTimeMillis()) } ?: return
        val new = PetRules.addSteps(old, deltaSteps)
        setState(new)
        if (new.level > old.level) {
            _levelUps.tryEmit(new.level)
        }
    }

    override fun onShake() {
        ensureUser()
        val old = _state.value?.let { PetRules.applyDecay(it, System.currentTimeMillis()) } ?: return
        setState(PetRules.addHappiness(old, PetBalance.SHAKE_HAPPINESS))
    }

    override fun onFeed() {
        ensureUser()
        val old = _state.value?.let { PetRules.applyDecay(it, System.currentTimeMillis()) } ?: return
        setState(PetRules.addFullness(old, PetBalance.FEED_FULLNESS))
    }

    override fun refresh() {
        ensureUser()
        val old = _state.value?.let { PetRules.applyDecay(it, System.currentTimeMillis()) } ?: return
        setState(old)
        if (old.name == null) {
            fetchName(old.pokemonId)
        }
    }

    private fun fetchName(pokemonId: Int) {
        val uid = loadedUid
        scope.launch {
            try {
                val name = PokemonNameDictionary.englishNameForDex(pokemonId) ?: return@launch
                val cur = _state.value ?: return@launch
                if (loadedUid != uid || cur.pokemonId != pokemonId) return@launch
                setState(cur.copy(name = name))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to fetch pet name for dex $pokemonId", e)
            }
        }
    }

    private const val TAG = "PetCore"
}
