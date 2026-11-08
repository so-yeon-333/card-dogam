package com.team2.carddogam

import android.content.Context
import android.content.Intent

object GameContract {
    const val EXTRA_GAME_ID = "com.team2.carddogam.EXTRA_GAME_ID"

    fun createIntent(context: Context, gameId: String = "pokemon"): Intent {
        return Intent(context, GameActivity::class.java).apply {
            putExtra(EXTRA_GAME_ID, gameId)
        }
    }
}
