package com.team2.carddogam.pet

import android.util.Log
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

object PetCore : PetController {
    private val _state = MutableStateFlow<PetState?>(null)
    override val state: StateFlow<PetState?> = _state

    private val _levelUps = MutableSharedFlow<Int>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    override val levelUps: SharedFlow<Int> = _levelUps

    override fun selectPet(pokemonId: Int) {
        if (pokemonId <= 0) {
            Log.w(TAG, "Invalid pokemonId: $pokemonId")
            return
        }
        val current = _state.value
        if (current?.pokemonId == pokemonId) {
            return
        }
        _state.value = PetState.newPet(pokemonId, System.currentTimeMillis())
    }

    override fun onStepsAdded(deltaSteps: Int) {
        val old = _state.value ?: return
        val new = PetRules.addSteps(old, deltaSteps)
        _state.value = new
        if (new.level > old.level) {
            _levelUps.tryEmit(new.level)
        }
    }

    override fun onShake() {
        val old = _state.value ?: return
        _state.value = PetRules.addHappiness(old, PetBalance.SHAKE_HAPPINESS)
    }

    override fun onFeed() {
        val old = _state.value ?: return
        _state.value = PetRules.addFullness(old, PetBalance.FEED_FULLNESS)
    }

    override fun refresh() {
        // Pet Core PR (Nov 26)
    }

    private const val TAG = "PetCore"
}
