package com.team2.carddogam.pet

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

object PetCore : PetController {
    private val _state = MutableStateFlow<PetState?>(null)
    override val state: StateFlow<PetState?> = _state

    private val _levelUps = MutableSharedFlow<Int>()
    override val levelUps: SharedFlow<Int> = _levelUps

    override fun selectPet(pokemonId: Int) {
        // Pet Core PR (Nov 26)
    }

    override fun onStepsAdded(deltaSteps: Int) {
        // Pet Core PR (Nov 26)
    }

    override fun onShake() {
        // Pet Core PR (Nov 26)
    }

    override fun onFeed() {
        // Pet Core PR (Nov 26)
    }

    override fun refresh() {
        // Pet Core PR (Nov 26)
    }
}
